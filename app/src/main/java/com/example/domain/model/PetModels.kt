package com.example.domain.model

enum class PetSpecies(val storageKey: String) {
    DOG("dog"),
    CAT("cat"),
    BIRD("bird"),
    RABBIT("rabbit"),
    HAMSTER("hamster"),
    FISH("fish"),
    TURTLE("turtle"),
    OTHER("other");

    companion object {
        fun fromKey(key: String?): PetSpecies =
            entries.firstOrNull { it.storageKey == key } ?: OTHER
    }
}

enum class PetSex(val storageKey: String) {
    UNKNOWN("unknown"),
    MALE("male"),
    FEMALE("female");

    companion object {
        fun fromKey(key: String?): PetSex =
            entries.firstOrNull { it.storageKey == key } ?: UNKNOWN
    }
}

enum class NeuteredStatus(val storageKey: String) {
    UNKNOWN("unknown"),
    YES("yes"),
    NO("no"),
    NOT_APPLICABLE("not_applicable");

    companion object {
        fun fromKey(key: String?): NeuteredStatus =
            entries.firstOrNull { it.storageKey == key } ?: UNKNOWN
    }
}

enum class LifeStage {
    BABY,
    YOUNG,
    ADULT,
    SENIOR,
    UNKNOWN
}

/**
 * Species-aware capability descriptor so future phases (nutrition, vaccines, habits)
 * and Phase 1 profile fields adapt cleanly to each animal species.
 */
data class SpeciesCapabilities(
    val supportsBreed: Boolean,
    val supportsSex: Boolean,
    val supportsWeight: Boolean,
    val supportsNeuteredStatus: Boolean,
    val supportsMicrochip: Boolean,
    val babyMaxMonths: Int,
    val youngMaxMonths: Int,
    val seniorMinMonths: Int
)

fun PetSpecies.capabilities(): SpeciesCapabilities = when (this) {
    PetSpecies.DOG -> SpeciesCapabilities(
        supportsBreed = true,
        supportsSex = true,
        supportsWeight = true,
        supportsNeuteredStatus = true,
        supportsMicrochip = true,
        babyMaxMonths = 6,
        youngMaxMonths = 18,
        seniorMinMonths = 84 // 7 years
    )
    PetSpecies.CAT -> SpeciesCapabilities(
        supportsBreed = true,
        supportsSex = true,
        supportsWeight = true,
        supportsNeuteredStatus = true,
        supportsMicrochip = true,
        babyMaxMonths = 6,
        youngMaxMonths = 18,
        seniorMinMonths = 120 // 10 years
    )
    PetSpecies.RABBIT -> SpeciesCapabilities(
        supportsBreed = true,
        supportsSex = true,
        supportsWeight = true,
        supportsNeuteredStatus = true,
        supportsMicrochip = true,
        babyMaxMonths = 4,
        youngMaxMonths = 12,
        seniorMinMonths = 60 // 5 years
    )
    PetSpecies.BIRD -> SpeciesCapabilities(
        supportsBreed = true,
        supportsSex = true,
        supportsWeight = true,
        supportsNeuteredStatus = false,
        supportsMicrochip = true, // leg band / micro-tag optional
        babyMaxMonths = 4,
        youngMaxMonths = 12,
        seniorMinMonths = 84
    )
    PetSpecies.HAMSTER -> SpeciesCapabilities(
        supportsBreed = true,
        supportsSex = true,
        supportsWeight = true,
        supportsNeuteredStatus = false,
        supportsMicrochip = false,
        babyMaxMonths = 2,
        youngMaxMonths = 6,
        seniorMinMonths = 18
    )
    PetSpecies.FISH -> SpeciesCapabilities(
        supportsBreed = true,
        supportsSex = false,
        supportsWeight = false,
        supportsNeuteredStatus = false,
        supportsMicrochip = false,
        babyMaxMonths = 3,
        youngMaxMonths = 12,
        seniorMinMonths = 48
    )
    PetSpecies.TURTLE -> SpeciesCapabilities(
        supportsBreed = true,
        supportsSex = true,
        supportsWeight = true,
        supportsNeuteredStatus = false,
        supportsMicrochip = true,
        babyMaxMonths = 12,
        youngMaxMonths = 48,
        seniorMinMonths = 240
    )
    PetSpecies.OTHER -> SpeciesCapabilities(
        supportsBreed = true,
        supportsSex = true,
        supportsWeight = true,
        supportsNeuteredStatus = true,
        supportsMicrochip = true,
        babyMaxMonths = 6,
        youngMaxMonths = 18,
        seniorMinMonths = 84
    )
}

data class PetAge(
    val years: Int,
    val months: Int,
    val days: Int,
    val isEstimated: Boolean
) {
    val totalMonths: Int get() = (years * 12) + months
}

data class PetProfile(
    val id: String,
    val name: String,
    val photoMediaId: String? = null,
    val photoPath: String? = null,
    val species: PetSpecies,
    val breed: String? = null,
    val sex: PetSex = PetSex.UNKNOWN,
    val birthDateEpochMillis: Long? = null,
    val estimatedAgeMonths: Int? = null,
    val adoptionDateEpochMillis: Long? = null,
    val weightKg: Double? = null,
    val preferredWeightUnit: WeightUnit = WeightUnit.KG,
    val neuteredStatus: NeuteredStatus = NeuteredStatus.UNKNOWN,
    val microchipNumber: String? = null,
    val allergies: String? = null,
    val chronicConditions: String? = null,
    val veterinarianName: String? = null,
    val veterinarianContact: String? = null,
    val specialNotes: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
