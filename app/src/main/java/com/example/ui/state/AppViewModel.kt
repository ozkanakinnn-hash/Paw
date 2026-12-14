package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatPreference
import com.example.domain.model.OnboardingState
import com.example.domain.model.PetProfile
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimeFormatPreference
import com.example.domain.model.WeightUnit
import com.example.domain.repository.PetRepository
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppLaunchDestination {
    data object Loading : AppLaunchDestination
    data object Onboarding : AppLaunchDestination
    data object Main : AppLaunchDestination
}

data class PawLifeUiState(
    val isLoaded: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val onboardingState: OnboardingState = OnboardingState(),
    val pets: List<PetProfile> = emptyList(),
    val activePet: PetProfile? = null
) {
    val launchDestination: AppLaunchDestination
        get() = when {
            !isLoaded -> AppLaunchDestination.Loading
            !onboardingState.completed -> AppLaunchDestination.Onboarding
            else -> AppLaunchDestination.Main
        }
}

class AppViewModel(
    private val petRepository: PetRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<PawLifeUiState> = combine(
        settingsRepository.observeSettings(),
        settingsRepository.observeOnboardingState(),
        petRepository.observeAllPets()
    ) { settings, onboarding, pets ->
        val activePet = pets.firstOrNull { it.id == settings.activePetId } ?: pets.firstOrNull()
        PawLifeUiState(
            isLoaded = true,
            settings = settings,
            onboardingState = onboarding,
            pets = pets,
            activePet = activePet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PawLifeUiState(isLoaded = false)
    )

    fun setActivePet(petId: String) {
        viewModelScope.launch {
            settingsRepository.setActivePetId(petId)
        }
    }

    fun setOnboardingStep(step: Int) {
        viewModelScope.launch {
            settingsRepository.setOnboardingStep(step)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.completeOnboarding()
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.updateLanguage(language)
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateThemeMode(themeMode)
        }
    }

    fun updateWeightUnit(weightUnit: WeightUnit) {
        viewModelScope.launch {
            settingsRepository.updateWeightUnit(weightUnit)
        }
    }

    fun updateDateFormat(dateFormat: DateFormatPreference) {
        viewModelScope.launch {
            settingsRepository.updateDateFormat(dateFormat)
        }
    }

    fun updateTimeFormat(timeFormat: TimeFormatPreference) {
        viewModelScope.launch {
            settingsRepository.updateTimeFormat(timeFormat)
        }
    }

    fun deletePet(petId: String) {
        viewModelScope.launch {
            val currentPets = uiState.value.pets
            val remaining = currentPets.filterNot { it.id == petId }
            petRepository.deletePet(petId)
            if (uiState.value.settings.activePetId == petId) {
                settingsRepository.setActivePetId(remaining.firstOrNull()?.id)
            }
        }
    }

    fun deleteAllLocalData(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            petRepository.deleteAllPets()
            settingsRepository.resetAllData()
            onComplete()
        }
    }

    class Factory(
        private val petRepository: PetRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(petRepository, settingsRepository) as T
        }
    }
}
