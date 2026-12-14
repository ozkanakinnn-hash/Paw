package com.example.data.repository

import com.example.data.local.dao.AppSettingsDao
import com.example.data.local.dao.OnboardingStateDao
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.OnboardingStateEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatPreference
import com.example.domain.model.OnboardingState
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimeFormatPreference
import com.example.domain.model.WeightUnit
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocalSettingsRepository(
    private val settingsDao: AppSettingsDao,
    private val onboardingDao: OnboardingStateDao
) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> =
        settingsDao.observeSettings().map { (it ?: AppSettingsEntity.defaultEntity()).toDomain() }

    override fun observeOnboardingState(): Flow<OnboardingState> =
        onboardingDao.observeOnboardingState().map { (it ?: OnboardingStateEntity.defaultEntity()).toDomain() }

    override suspend fun getSettings(): AppSettings =
        (settingsDao.getSettings() ?: AppSettingsEntity.defaultEntity()).toDomain()

    override suspend fun getOnboardingState(): OnboardingState =
        (onboardingDao.getOnboardingState() ?: OnboardingStateEntity.defaultEntity()).toDomain()

    private suspend fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        val current = settingsDao.getSettings() ?: AppSettingsEntity.defaultEntity()
        val updated = transform(current).copy(updatedAtEpochMillis = System.currentTimeMillis())
        settingsDao.upsertSettings(updated)
    }

    override suspend fun updateLanguage(language: AppLanguage) {
        updateSettings { it.copy(languageCode = language.code) }
    }

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        updateSettings { it.copy(themeMode = themeMode.storageKey) }
    }

    override suspend fun updateWeightUnit(weightUnit: WeightUnit) {
        updateSettings { it.copy(weightUnit = weightUnit.storageKey) }
    }

    override suspend fun updateDateFormat(dateFormat: DateFormatPreference) {
        updateSettings { it.copy(dateFormat = dateFormat.storageKey) }
    }

    override suspend fun updateTimeFormat(timeFormat: TimeFormatPreference) {
        updateSettings { it.copy(timeFormat = timeFormat.storageKey) }
    }

    override suspend fun setActivePetId(petId: String?) {
        updateSettings { it.copy(activePetId = petId) }
    }

    override suspend fun setOnboardingStep(step: Int) {
        val current = onboardingDao.getOnboardingState() ?: OnboardingStateEntity.defaultEntity()
        onboardingDao.upsertOnboardingState(current.copy(lastViewedStep = step.coerceAtLeast(0)))
    }

    override suspend fun completeOnboarding() {
        val current = onboardingDao.getOnboardingState() ?: OnboardingStateEntity.defaultEntity()
        onboardingDao.upsertOnboardingState(
            current.copy(
                completed = true,
                completedAtEpochMillis = current.completedAtEpochMillis ?: System.currentTimeMillis()
            )
        )
    }

    override suspend fun resetAllData() {
        settingsDao.deleteAllSettings()
        onboardingDao.deleteOnboardingState()
        settingsDao.upsertSettings(AppSettingsEntity.defaultEntity())
        onboardingDao.upsertOnboardingState(OnboardingStateEntity.defaultEntity())
    }
}
