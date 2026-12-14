package com.example.domain.repository

import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatPreference
import com.example.domain.model.OnboardingState
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimeFormatPreference
import com.example.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    fun observeOnboardingState(): Flow<OnboardingState>
    suspend fun getSettings(): AppSettings
    suspend fun getOnboardingState(): OnboardingState
    suspend fun updateLanguage(language: AppLanguage)
    suspend fun updateThemeMode(themeMode: ThemeMode)
    suspend fun updateWeightUnit(weightUnit: WeightUnit)
    suspend fun updateDateFormat(dateFormat: DateFormatPreference)
    suspend fun updateTimeFormat(timeFormat: TimeFormatPreference)
    suspend fun setActivePetId(petId: String?)
    suspend fun setOnboardingStep(step: Int)
    suspend fun completeOnboarding()
    suspend fun resetAllData()
}
