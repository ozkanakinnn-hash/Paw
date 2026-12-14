package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.PetProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PetDao {
    @Query("SELECT * FROM pet_profiles ORDER BY createdAtEpochMillis ASC")
    fun observeAllPets(): Flow<List<PetProfileEntity>>

    @Query("SELECT * FROM pet_profiles WHERE id = :petId LIMIT 1")
    fun observePetById(petId: String): Flow<PetProfileEntity?>

    @Query("SELECT * FROM pet_profiles WHERE id = :petId LIMIT 1")
    suspend fun getPetById(petId: String): PetProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPet(entity: PetProfileEntity)

    @Query("DELETE FROM pet_profiles WHERE id = :petId")
    suspend fun deletePetById(petId: String)

    @Query("DELETE FROM pet_profiles")
    suspend fun deleteAllPets()
}
