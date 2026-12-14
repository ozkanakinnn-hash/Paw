package com.example.ui.screens.peteditor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.validation.InputValidator
import com.example.core.validation.PetFormInput
import com.example.core.validation.ValidationError
import com.example.domain.model.NeuteredStatus
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSex
import com.example.domain.model.PetSpecies
import com.example.domain.model.WeightUnit
import com.example.domain.model.capabilities
import com.example.domain.repository.MediaErrorReason
import com.example.domain.repository.MediaRepository
import com.example.domain.repository.MediaSaveResult
import com.example.domain.repository.PetRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.util.PetMetricsCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PetEditorUiState(
    val isInitialized: Boolean = false,
    val isEditing: Boolean = false,
    val petId: String = UUID.randomUUID().toString(),
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val name: String = "",
    val species: PetSpecies = PetSpecies.DOG,
    val breed: String = "",
    val sex: PetSex = PetSex.UNKNOWN,
    val birthDateEpochMillis: Long? = null,
    val estimatedAgeMonthsText: String = "",
    val adoptionDateEpochMillis: Long? = null,
    val weightText: String = "",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val neuteredStatus: NeuteredStatus = NeuteredStatus.UNKNOWN,
    val microchipNumber: String = "",
    val allergies: String = "",
    val chronicConditions: String = "",
    val veterinarianName: String = "",
    val veterinarianContact: String = "",
    val specialNotes: String = "",
    val photoMediaId: String? = null,
    val photoPath: String? = null,
    val originalPhotoMediaId: String? = null,
    val unsavedUploadedMediaIds: List<String> = emptyList(),
    val nameError: ValidationError? = null,
    val weightError: ValidationError? = null,
    val estimatedAgeError: ValidationError? = null,
    val birthDateError: ValidationError? = null,
    val adoptionDateError: ValidationError? = null,
    val mediaError: MediaErrorReason? = null,
    val isSaving: Boolean = false,
    val isProcessingPhoto: Boolean = false
)

class PetEditorViewModel(
    private val editingPetId: String?,
    private val petRepository: PetRepository,
    private val settingsRepository: SettingsRepository,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PetEditorUiState())
    val uiState: StateFlow<PetEditorUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            if (editingPetId != null) {
                val existing = petRepository.getPetById(editingPetId)
                if (existing != null) {
                    _uiState.value = PetEditorUiState(
                        isInitialized = true,
                        isEditing = true,
                        petId = existing.id,
                        createdAtEpochMillis = existing.createdAtEpochMillis,
                        name = existing.name,
                        species = existing.species,
                        breed = existing.breed.orEmpty(),
                        sex = existing.sex,
                        birthDateEpochMillis = existing.birthDateEpochMillis,
                        estimatedAgeMonthsText = existing.estimatedAgeMonths?.toString().orEmpty(),
                        adoptionDateEpochMillis = existing.adoptionDateEpochMillis,
                        weightText = PetMetricsCalculator.formatWeightForInput(
                            existing.weightKg,
                            settings.weightUnit
                        ),
                        weightUnit = settings.weightUnit,
                        neuteredStatus = existing.neuteredStatus,
                        microchipNumber = existing.microchipNumber.orEmpty(),
                        allergies = existing.allergies.orEmpty(),
                        chronicConditions = existing.chronicConditions.orEmpty(),
                        veterinarianName = existing.veterinarianName.orEmpty(),
                        veterinarianContact = existing.veterinarianContact.orEmpty(),
                        specialNotes = existing.specialNotes.orEmpty(),
                        photoMediaId = existing.photoMediaId,
                        photoPath = existing.photoPath,
                        originalPhotoMediaId = existing.photoMediaId
                    )
                    return@launch
                }
            }
            _uiState.value = PetEditorUiState(
                isInitialized = true,
                isEditing = false,
                weightUnit = settings.weightUnit
            )
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onSpeciesChanged(species: PetSpecies) {
        _uiState.update { it.copy(species = species) }
    }

    fun onBreedChanged(value: String) {
        _uiState.update { it.copy(breed = value) }
    }

    fun onSexChanged(sex: PetSex) {
        _uiState.update { it.copy(sex = sex) }
    }

    fun onBirthDateChanged(epochMillis: Long?) {
        _uiState.update {
            it.copy(
                birthDateEpochMillis = epochMillis,
                birthDateError = null,
                adoptionDateError = null
            )
        }
    }

    fun onEstimatedAgeChanged(value: String) {
        _uiState.update { it.copy(estimatedAgeMonthsText = value, estimatedAgeError = null) }
    }

    fun onAdoptionDateChanged(epochMillis: Long?) {
        _uiState.update { it.copy(adoptionDateEpochMillis = epochMillis, adoptionDateError = null) }
    }

    fun onWeightChanged(value: String) {
        _uiState.update { it.copy(weightText = value, weightError = null) }
    }

    fun onNeuteredStatusChanged(status: NeuteredStatus) {
        _uiState.update { it.copy(neuteredStatus = status) }
    }

    fun onMicrochipChanged(value: String) {
        _uiState.update { it.copy(microchipNumber = value) }
    }

    fun onAllergiesChanged(value: String) {
        _uiState.update { it.copy(allergies = value) }
    }

    fun onChronicConditionsChanged(value: String) {
        _uiState.update { it.copy(chronicConditions = value) }
    }

    fun onVetNameChanged(value: String) {
        _uiState.update { it.copy(veterinarianName = value) }
    }

    fun onVetContactChanged(value: String) {
        _uiState.update { it.copy(veterinarianContact = value) }
    }

    fun onSpecialNotesChanged(value: String) {
        _uiState.update { it.copy(specialNotes = value) }
    }

    fun onPhotoPicked(uri: Uri) {
        val petId = _uiState.value.petId
        _uiState.update { it.copy(isProcessingPhoto = true, mediaError = null) }
        viewModelScope.launch {
            when (val result = mediaRepository.savePetPhotoFromUri(petId, uri)) {
                is MediaSaveResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            photoMediaId = result.media.id,
                            photoPath = result.media.localFilePath,
                            unsavedUploadedMediaIds = current.unsavedUploadedMediaIds + result.media.id,
                            isProcessingPhoto = false,
                            mediaError = null
                        )
                    }
                }
                is MediaSaveResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isProcessingPhoto = false,
                            mediaError = result.reason
                        )
                    }
                }
            }
        }
    }

    fun onRemovePhoto() {
        _uiState.update {
            it.copy(
                photoMediaId = null,
                photoPath = null,
                mediaError = null
            )
        }
    }

    fun onCancel(onDone: () -> Unit) {
        val state = _uiState.value
        viewModelScope.launch {
            // Clean up any newly picked unsaved images from disk
            state.unsavedUploadedMediaIds.forEach { mediaId ->
                mediaRepository.deleteMediaById(mediaId)
            }
            onDone()
        }
    }

    fun savePet(onSuccess: (String) -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return

        val caps = state.species.capabilities()
        val validation = InputValidator.validatePetForm(
            PetFormInput(
                name = state.name,
                breed = if (caps.supportsBreed) state.breed else "",
                weightText = if (caps.supportsWeight) state.weightText else "",
                weightUnit = state.weightUnit,
                birthDateEpochMillis = state.birthDateEpochMillis,
                estimatedAgeMonthsText = state.estimatedAgeMonthsText,
                adoptionDateEpochMillis = state.adoptionDateEpochMillis,
                microchipNumber = if (caps.supportsMicrochip) state.microchipNumber else "",
                allergies = state.allergies,
                chronicConditions = state.chronicConditions,
                veterinarianName = state.veterinarianName,
                veterinarianContact = state.veterinarianContact,
                specialNotes = state.specialNotes
            )
        )

        if (!validation.isValid || validation.validated == null) {
            _uiState.update {
                it.copy(
                    nameError = validation.nameError,
                    weightError = validation.weightError,
                    estimatedAgeError = validation.estimatedAgeError,
                    birthDateError = validation.birthDateError,
                    adoptionDateError = validation.adoptionDateError
                )
            }
            return
        }

        val clean = validation.validated
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val pet = PetProfile(
                id = state.petId,
                name = clean.trimmedName,
                photoMediaId = state.photoMediaId,
                photoPath = state.photoPath,
                species = state.species,
                breed = clean.breed,
                sex = if (caps.supportsSex) state.sex else PetSex.UNKNOWN,
                birthDateEpochMillis = clean.birthDateEpochMillis,
                estimatedAgeMonths = clean.estimatedAgeMonths,
                adoptionDateEpochMillis = clean.adoptionDateEpochMillis,
                weightKg = clean.weightKg,
                preferredWeightUnit = state.weightUnit,
                neuteredStatus = if (caps.supportsNeuteredStatus) state.neuteredStatus else NeuteredStatus.NOT_APPLICABLE,
                microchipNumber = clean.microchipNumber,
                allergies = clean.allergies,
                chronicConditions = clean.chronicConditions,
                veterinarianName = clean.veterinarianName,
                veterinarianContact = clean.veterinarianContact,
                specialNotes = clean.specialNotes,
                createdAtEpochMillis = state.createdAtEpochMillis,
                updatedAtEpochMillis = now
            )

            petRepository.upsertPet(pet)

            // Clean up replaced or removed previous photo and intermediate temp photos
            val currentMediaId = state.photoMediaId
            state.unsavedUploadedMediaIds
                .filter { it != currentMediaId }
                .forEach { mediaRepository.deleteMediaById(it) }
            if (state.originalPhotoMediaId != null && state.originalPhotoMediaId != currentMediaId) {
                mediaRepository.deleteMediaById(state.originalPhotoMediaId)
            }

            if (!state.isEditing) {
                settingsRepository.setActivePetId(pet.id)
            }

            _uiState.update { it.copy(isSaving = false) }
            onSuccess(pet.id)
        }
    }

    class Factory(
        private val editingPetId: String?,
        private val petRepository: PetRepository,
        private val settingsRepository: SettingsRepository,
        private val mediaRepository: MediaRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PetEditorViewModel(
                editingPetId = editingPetId,
                petRepository = petRepository,
                settingsRepository = settingsRepository,
                mediaRepository = mediaRepository
            ) as T
        }
    }
}
