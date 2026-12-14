package com.example.data.repository

import android.net.Uri
import com.example.data.local.dao.LocalMediaDao
import com.example.data.local.entity.LocalMediaEntity
import com.example.data.local.media.SafeMediaStorage
import com.example.domain.repository.MediaRepository
import com.example.domain.repository.MediaSaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalMediaRepository(
    private val localMediaDao: LocalMediaDao,
    private val safeMediaStorage: SafeMediaStorage
) : MediaRepository {

    override suspend fun savePetPhotoFromUri(petId: String, uri: Uri): MediaSaveResult {
        val result = safeMediaStorage.processAndSaveFromUri(petId, uri)
        if (result is MediaSaveResult.Success) {
            localMediaDao.insertMedia(LocalMediaEntity.fromDomain(result.media))
        }
        return result
    }

    override suspend fun deleteMediaById(mediaId: String) {
        withContext(Dispatchers.IO) {
            val existing = localMediaDao.getMediaById(mediaId)
            if (existing != null) {
                safeMediaStorage.deleteFileSafely(existing.localFilePath)
                localMediaDao.deleteById(mediaId)
            }
        }
    }

    override suspend fun deleteMediaForPet(petId: String) {
        withContext(Dispatchers.IO) {
            val items = localMediaDao.getMediaForPet(petId)
            items.forEach { safeMediaStorage.deleteFileSafely(it.localFilePath) }
            localMediaDao.deleteByPetId(petId)
        }
    }

    override suspend fun deleteAllMedia() {
        withContext(Dispatchers.IO) {
            safeMediaStorage.deleteAllMediaFiles()
            localMediaDao.deleteAllMedia()
        }
    }
}
