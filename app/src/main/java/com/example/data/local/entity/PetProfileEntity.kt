package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.NeuteredStatus
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSex
import com.example.domain.model.PetSpecies
import com.example.domain.model.WeightUnit

@Entity(tableName = "pet_profiles")
data class PetProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val photoMediaId: String?,
    val photoPath: String?,
    val species: String,
    val breed: String?,
    val sex: String,
    val birthDateEpochMillis: Long?,
    val estimatedAgeMonths: Int?,
    val adoptionDateEpochMillis: Long?,
    val weightKg: Double?,
    val preferredWeightUnit: String,
    val neuteredStatus: String,
    val microchipNumber: String?,
    val allergies: String?,
    val chronicConditions: String?,
    val veterinarianName: String?,
    val veterinarianContact: String?,
    val specialNotes: String?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
) {
    fun toDomain(): PetProfile = PetProfile(
        id = id,
        name = name,
        photoMediaId = photoMediaId,
        photoPath = photoPath,
        species = PetSpecies.fromKey(species),
        breed = breed,
        sex = PetSex.fromKey(sex),
        birthDateEpochMillis = birthDateEpochMillis,
        estimatedAgeMonths = estimatedAgeMonths,
        adoptionDateEpochMillis = adoptionDateEpochMillis,
        weightKg = weightKg,
        preferredWeightUnit = WeightUnit.fromKey(preferredWeightUnit),
        neuteredStatus = NeuteredStatus.fromKey(neuteredStatus),
        microchipNumber = microchipNumber,
        allergies = allergies,
        chronicConditions = chronicConditions,
        veterinarianName = veterinarianName,
        veterinarianContact = veterinarianContact,
        specialNotes = specialNotes,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis
    )

    companion object {
        fun fromDomain(domain: PetProfile): PetProfileEntity = PetProfileEntity(
            id = domain.id,
            name = domain.name,
            photoMediaId = domain.photoMediaId,
            photoPath = domain.photoPath,
            species = domain.species.storageKey,
            breed = domain.breed,
            sex = domain.sex.storageKey,
            birthDateEpochMillis = domain.birthDateEpochMillis,
            estimatedAgeMonths = domain.estimatedAgeMonths,
            adoptionDateEpochMillis = domain.adoptionDateEpochMillis,
            weightKg = domain.weightKg,
            preferredWeightUnit = domain.preferredWeightUnit.storageKey,
            neuteredStatus = domain.neuteredStatus.storageKey,
            microchipNumber = domain.microchipNumber,
            allergies = domain.allergies,
            chronicConditions = domain.chronicConditions,
            veterinarianName = domain.veterinarianName,
            veterinarianContact = domain.veterinarianContact,
            specialNotes = domain.specialNotes,
            createdAtEpochMillis = domain.createdAtEpochMillis,
            updatedAtEpochMillis = domain.updatedAtEpochMillis
        )
    }
}
