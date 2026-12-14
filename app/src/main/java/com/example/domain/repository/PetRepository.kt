package com.example.domain.repository

import com.example.domain.model.PetProfile
import kotlinx.coroutines.flow.Flow

interface PetRepository {
    fun observeAllPets(): Flow<List<PetProfile>>
    fun observePetById(petId: String): Flow<PetProfile?>
    suspend fun getPetById(petId: String): PetProfile?
    suspend fun upsertPet(pet: PetProfile)
    suspend fun deletePet(petId: String)
    suspend fun deleteAllPets()
}
