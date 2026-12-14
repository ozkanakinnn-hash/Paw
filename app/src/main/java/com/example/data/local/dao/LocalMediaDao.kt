package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.LocalMediaEntity

@Dao
interface LocalMediaDao {
    @Query("SELECT * FROM local_media WHERE id = :mediaId LIMIT 1")
    suspend fun getMediaById(mediaId: String): LocalMediaEntity?

    @Query("SELECT * FROM local_media WHERE petId = :petId")
    suspend fun getMediaForPet(petId: String): List<LocalMediaEntity>

    @Query("SELECT * FROM local_media")
    suspend fun getAllMedia(): List<LocalMediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedia(entity: LocalMediaEntity)

    @Query("DELETE FROM local_media WHERE id = :mediaId")
    suspend fun deleteById(mediaId: String)

    @Query("DELETE FROM local_media WHERE petId = :petId")
    suspend fun deleteByPetId(petId: String)

    @Query("DELETE FROM local_media")
    suspend fun deleteAllMedia()
}
