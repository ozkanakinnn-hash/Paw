package com.example.data.repository

import com.example.data.local.dao.PetDao
import com.example.data.local.entity.PetProfileEntity
import com.example.domain.model.PetProfile
import com.example.domain.repository.MediaRepository
import com.example.domain.repository.PetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocalPetRepository(
    private val petDao: PetDao,
    private val mediaRepository: MediaRepository,
    private val onChanged: () -> Unit = {}
) : PetRepository {

    override fun observeAllPets(): Flow<List<PetProfile>> =
        petDao.observeAllPets().map { list -> list.map { it.toDomain() } }

    override fun observePetById(petId: String): Flow<PetProfile?> =
        petDao.observePetById(petId).map { it?.toDomain() }

    override suspend fun getPetById(petId: String): PetProfile? =
        petDao.getPetById(petId)?.toDomain()

    override suspend fun upsertPet(pet: PetProfile) {
        petDao.upsertPet(PetProfileEntity.fromDomain(pet))
    }

    override suspend fun deletePet(petId: String) {
        mediaRepository.deleteMediaForPet(petId)
        petDao.deletePetById(petId)
        onChanged()
    }

    override suspend fun deleteAllPets() {
        mediaRepository.deleteAllMedia()
        petDao.deleteAllPets()
        onChanged()
    }
}
