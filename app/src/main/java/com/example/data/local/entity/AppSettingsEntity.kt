package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatPreference
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimeFormatPreference
import com.example.domain.model.WeightUnit

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val languageCode: String,
    val themeMode: String,
    val weightUnit: String,
    val dateFormat: String,
    val timeFormat: String,
    val activePetId: String?,
    val updatedAtEpochMillis: Long
) {
    fun toDomain(): AppSettings = AppSettings(
        language = AppLanguage.fromCode(languageCode),
        themeMode = ThemeMode.fromKey(themeMode),
        weightUnit = WeightUnit.fromKey(weightUnit),
        dateFormat = DateFormatPreference.fromKey(dateFormat),
        timeFormat = TimeFormatPreference.fromKey(timeFormat),
        activePetId = activePetId,
        updatedAtEpochMillis = updatedAtEpochMillis
    )

    companion object {
        const val SINGLETON_ID = 1

        fun defaultEntity(): AppSettingsEntity = AppSettingsEntity(
            id = SINGLETON_ID,
            languageCode = AppLanguage.SYSTEM.code,
            themeMode = ThemeMode.SYSTEM.storageKey,
            weightUnit = WeightUnit.KG.storageKey,
            dateFormat = DateFormatPreference.DMY_DOT.storageKey,
            timeFormat = TimeFormatPreference.HOUR_24.storageKey,
            activePetId = null,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
    }
}
