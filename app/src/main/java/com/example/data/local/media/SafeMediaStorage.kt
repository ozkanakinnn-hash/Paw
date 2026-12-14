package com.example.data.local.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.core.security.AppLogger
import com.example.domain.model.LocalMedia
import com.example.domain.repository.MediaErrorReason
import com.example.domain.repository.MediaSaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Handles secure validation, downscaling, EXIF-stripping re-compression,
 * and deletion of pet profile media in app-private storage.
 */
class SafeMediaStorage(private val context: Context) {

    companion object {
        private const val MEDIA_DIR_NAME = "pet_media"
        private const val MAX_INPUT_BYTES = 15L * 1024L * 1024L // 15 MB
        private const val MAX_OUTPUT_DIMENSION = 1024
        private const val JPEG_QUALITY = 86
        private val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    }

    private fun mediaRootDir(): File {
        val dir = File(context.filesDir, MEDIA_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    suspend fun processAndSaveFromUri(petId: String, uri: Uri): MediaSaveResult =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri)?.lowercase()
                if (mimeType != null && mimeType !in ALLOWED_MIME_TYPES) {
                    return@withContext MediaSaveResult.Error(MediaErrorReason.UNSUPPORTED_TYPE)
                }

                val rawBytes = resolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(chunk)
                        if (read == -1) break
                        total += read
                        if (total > MAX_INPUT_BYTES) {
                            return@withContext MediaSaveResult.Error(MediaErrorReason.FILE_TOO_LARGE)
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: return@withContext MediaSaveResult.Error(MediaErrorReason.READ_FAILED)

                if (rawBytes.isEmpty() || !hasValidImageSignature(rawBytes)) {
                    return@withContext MediaSaveResult.Error(MediaErrorReason.CORRUPT_IMAGE)
                }

                val boundsOptions = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)
                if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                    return@withContext MediaSaveResult.Error(MediaErrorReason.CORRUPT_IMAGE)
                }

                val sampleSize = calculateInSampleSize(
                    boundsOptions.outWidth,
                    boundsOptions.outHeight,
                    MAX_OUTPUT_DIMENSION,
                    MAX_OUTPUT_DIMENSION
                )
                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                    ?: return@withContext MediaSaveResult.Error(MediaErrorReason.CORRUPT_IMAGE)

                val scaled = scaleDownIfNeeded(decoded, MAX_OUTPUT_DIMENSION)
                if (scaled !== decoded) {
                    decoded.recycle()
                }

                val mediaId = UUID.randomUUID().toString()
                val outFile = File(mediaRootDir(), "$mediaId.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
                }
                val outW = scaled.width
                val outH = scaled.height
                scaled.recycle()

                MediaSaveResult.Success(
                    LocalMedia(
                        id = mediaId,
                        petId = petId,
                        localFilePath = outFile.absolutePath,
                        mimeType = "image/jpeg",
                        fileSizeBytes = outFile.length(),
                        widthPx = outW,
                        heightPx = outH,
                        createdAtEpochMillis = System.currentTimeMillis()
                    )
                )
            } catch (e: SecurityException) {
                AppLogger.e("MediaStorage", "Permission error while reading selected photo", e)
                MediaSaveResult.Error(MediaErrorReason.READ_FAILED)
            } catch (e: OutOfMemoryError) {
                AppLogger.e("MediaStorage", "Memory limit reached decoding photo", e)
                MediaSaveResult.Error(MediaErrorReason.FILE_TOO_LARGE)
            } catch (e: Exception) {
                AppLogger.e("MediaStorage", "Unexpected failure saving pet photo", e)
                MediaSaveResult.Error(MediaErrorReason.READ_FAILED)
            }
        }

    fun deleteFileSafely(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            val rootCanonical = mediaRootDir().canonicalPath
            val targetCanonical = file.canonicalPath
            if (targetCanonical.startsWith(rootCanonical + File.separator) && file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            AppLogger.w("MediaStorage", "Failed to delete local media file")
        }
    }

    fun deleteAllMediaFiles() {
        try {
            val root = mediaRootDir()
            root.listFiles()?.forEach { it.delete() }
        } catch (e: Exception) {
            AppLogger.w("MediaStorage", "Failed to clean media directory")
        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val targetW: Int
        val targetH: Int
        if (width >= height) {
            targetW = maxDim
            targetH = (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            targetH = maxDim
            targetW = (maxDim * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun hasValidImageSignature(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        // JPEG: FF D8 FF
        val isJpeg = (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        val isPng = (bytes[0].toInt() and 0xFF) == 0x89 &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        // WEBP: RIFF....WEBP
        val isWebp = bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        return isJpeg || isPng || isWebp
    }
}
