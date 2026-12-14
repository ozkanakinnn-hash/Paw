package com.example.domain.repository

import android.net.Uri
import com.example.domain.model.LocalMedia

sealed interface MediaSaveResult {
    data class Success(val media: LocalMedia) : MediaSaveResult
    data class Error(val reason: MediaErrorReason) : MediaSaveResult
}

enum class MediaErrorReason {
    UNSUPPORTED_TYPE,
    FILE_TOO_LARGE,
    CORRUPT_IMAGE,
    READ_FAILED
}

interface MediaRepository {
    suspend fun savePetPhotoFromUri(petId: String, uri: Uri): MediaSaveResult
    suspend fun deleteMediaById(mediaId: String)
    suspend fun deleteMediaForPet(petId: String)
    suspend fun deleteAllMedia()
}
