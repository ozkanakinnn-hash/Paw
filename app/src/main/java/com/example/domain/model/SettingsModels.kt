package com.example.domain.model

import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeLabel: String
) {
    SYSTEM("system", "System"),
    EN("en", "English"),
    TR("tr", "Türkçe"),
    DE("de", "Deutsch"),
    FR("fr", "Français"),
    ES("es", "Español"),
    IT("it", "Italiano"),
    PT_BR("pt-BR", "Português (Brasil)"),
    JA("ja", "日本語"),
    KO("ko", "한국어"),
    NL("nl", "Nederlands");

    fun resolveEffective(systemLocale: Locale = Locale.getDefault()): AppLanguage {
        if (this != SYSTEM) return this
        val lang = systemLocale.language.lowercase(Locale.ROOT)
        val country = systemLocale.country.uppercase(Locale.ROOT)
        return when {
            lang == "pt" -> PT_BR
            lang == "tr" -> TR
            lang == "de" -> DE
            lang == "fr" -> FR
            lang == "es" -> ES
            lang == "it" -> IT
            lang == "ja" -> JA
            lang == "ko" -> KO
            lang == "nl" -> NL
            lang == "en" -> EN
            else -> EN
        }
    }

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

enum class ThemeMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

enum class WeightUnit(val storageKey: String) {
    KG("kg"),
    LB("lb");

    companion object {
        fun fromKey(key: String?): WeightUnit =
            entries.firstOrNull { it.storageKey == key } ?: KG
    }
}

enum class DateFormatPreference(val storageKey: String, val patternExample: String) {
    DMY_DOT("dmy_dot", "31.12.2026"),
    MDY_SLASH("mdy_slash", "12/31/2026"),
    YMD_DASH("ymd_dash", "2026-12-31"),
    LOCALE_MEDIUM("locale_medium", "Dec 31, 2026");

    companion object {
        fun fromKey(key: String?): DateFormatPreference =
            entries.firstOrNull { it.storageKey == key } ?: DMY_DOT
    }
}

enum class TimeFormatPreference(val storageKey: String) {
    HOUR_24("24h"),
    HOUR_12("12h");

    companion object {
        fun fromKey(key: String?): TimeFormatPreference =
            entries.firstOrNull { it.storageKey == key } ?: HOUR_24
    }
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val dateFormat: DateFormatPreference = DateFormatPreference.DMY_DOT,
    val timeFormat: TimeFormatPreference = TimeFormatPreference.HOUR_24,
    val activePetId: String? = null,
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

data class OnboardingState(
    val completed: Boolean = false,
    val lastViewedStep: Int = 0,
    val completedAtEpochMillis: Long? = null
)

data class LocalMedia(
    val id: String,
    val petId: String,
    val localFilePath: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val createdAtEpochMillis: Long
)
