package com.example.core.validation

import com.example.domain.model.WeightUnit
import com.example.domain.util.PetMetricsCalculator

sealed interface ValidationError {
    data object NameRequired : ValidationError
    data object NameTooLong : ValidationError
    data object WeightInvalidNumber : ValidationError
    data object WeightOutOfRange : ValidationError
    data object EstimatedAgeInvalid : ValidationError
    data object BirthDateInFuture : ValidationError
    data object AdoptionDateInFuture : ValidationError
    data object AdoptionBeforeBirth : ValidationError
    data object FieldTooLong : ValidationError
}

data class PetFormInput(
    val name: String,
    val breed: String,
    val weightText: String,
    val weightUnit: WeightUnit,
    val birthDateEpochMillis: Long?,
    val estimatedAgeMonthsText: String,
    val adoptionDateEpochMillis: Long?,
    val microchipNumber: String,
    val allergies: String,
    val chronicConditions: String,
    val veterinarianName: String,
    val veterinarianContact: String,
    val specialNotes: String
)

data class ValidatedPetForm(
    val trimmedName: String,
    val breed: String?,
    val weightKg: Double?,
    val birthDateEpochMillis: Long?,
    val estimatedAgeMonths: Int?,
    val adoptionDateEpochMillis: Long?,
    val microchipNumber: String?,
    val allergies: String?,
    val chronicConditions: String?,
    val veterinarianName: String?,
    val veterinarianContact: String?,
    val specialNotes: String?
)

data class PetValidationResult(
    val isValid: Boolean,
    val nameError: ValidationError? = null,
    val weightError: ValidationError? = null,
    val estimatedAgeError: ValidationError? = null,
    val birthDateError: ValidationError? = null,
    val adoptionDateError: ValidationError? = null,
    val validated: ValidatedPetForm? = null
)

object InputValidator {
    const val MAX_NAME_LENGTH = 50
    const val MAX_SHORT_FIELD_LENGTH = 80
    const val MAX_NOTES_LENGTH = 600
    const val MAX_WEIGHT_KG = 500.0
    const val MAX_ESTIMATED_AGE_MONTHS = 1200 // 100 years (e.g., turtles)

    fun validatePetForm(
        input: PetFormInput,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): PetValidationResult {
        val trimmedName = input.name.trim()
        val nameError = when {
            trimmedName.isEmpty() -> ValidationError.NameRequired
            trimmedName.length > MAX_NAME_LENGTH -> ValidationError.NameTooLong
            else -> null
        }

        val trimmedWeight = input.weightText.trim().replace(',', '.')
        var weightKg: Double? = null
        var weightError: ValidationError? = null
        if (trimmedWeight.isNotEmpty()) {
            val parsed = trimmedWeight.toDoubleOrNull()
            if (parsed == null || parsed.isNaN() || parsed.isInfinite()) {
                weightError = ValidationError.WeightInvalidNumber
            } else {
                val asKg = when (input.weightUnit) {
                    WeightUnit.KG -> parsed
                    WeightUnit.LB -> PetMetricsCalculator.lbToKg(parsed)
                }
                if (asKg <= 0.0 || asKg > MAX_WEIGHT_KG) {
                    weightError = ValidationError.WeightOutOfRange
                } else {
                    weightKg = asKg
                }
            }
        }

        val trimmedAge = input.estimatedAgeMonthsText.trim()
        var estimatedMonths: Int? = null
        var estimatedAgeError: ValidationError? = null
        if (input.birthDateEpochMillis == null && trimmedAge.isNotEmpty()) {
            val parsedMonths = trimmedAge.toIntOrNull()
            if (parsedMonths == null || parsedMonths < 0 || parsedMonths > MAX_ESTIMATED_AGE_MONTHS) {
                estimatedAgeError = ValidationError.EstimatedAgeInvalid
            } else {
                estimatedMonths = parsedMonths
            }
        }

        val birthError = if (input.birthDateEpochMillis != null && input.birthDateEpochMillis > nowEpochMillis) {
            ValidationError.BirthDateInFuture
        } else null

        val adoptionError = when {
            input.adoptionDateEpochMillis != null && input.adoptionDateEpochMillis > nowEpochMillis ->
                ValidationError.AdoptionDateInFuture
            input.adoptionDateEpochMillis != null &&
                input.birthDateEpochMillis != null &&
                input.adoptionDateEpochMillis < input.birthDateEpochMillis ->
                ValidationError.AdoptionBeforeBirth
            else -> null
        }

        val hasErrors = listOf(nameError, weightError, estimatedAgeError, birthError, adoptionError).any { it != null }
        val validated = if (!hasErrors) {
            ValidatedPetForm(
                trimmedName = trimmedName,
                breed = input.breed.trim().take(MAX_SHORT_FIELD_LENGTH).ifEmpty { null },
                weightKg = weightKg,
                birthDateEpochMillis = input.birthDateEpochMillis,
                estimatedAgeMonths = if (input.birthDateEpochMillis != null) null else estimatedMonths,
                adoptionDateEpochMillis = input.adoptionDateEpochMillis,
                microchipNumber = input.microchipNumber.trim().take(MAX_SHORT_FIELD_LENGTH).ifEmpty { null },
                allergies = input.allergies.trim().take(MAX_NOTES_LENGTH).ifEmpty { null },
                chronicConditions = input.chronicConditions.trim().take(MAX_NOTES_LENGTH).ifEmpty { null },
                veterinarianName = input.veterinarianName.trim().take(MAX_SHORT_FIELD_LENGTH).ifEmpty { null },
                veterinarianContact = input.veterinarianContact.trim().take(MAX_SHORT_FIELD_LENGTH).ifEmpty { null },
                specialNotes = input.specialNotes.trim().take(MAX_NOTES_LENGTH).ifEmpty { null }
            )
        } else null

        return PetValidationResult(
            isValid = !hasErrors,
            nameError = nameError,
            weightError = weightError,
            estimatedAgeError = estimatedAgeError,
            birthDateError = birthError,
            adoptionDateError = adoptionError,
            validated = validated
        )
    }
}
