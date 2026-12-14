package com.example.core.i18n

import com.example.core.i18n.translations.DeStrings
import com.example.core.i18n.translations.EnStrings
import com.example.core.i18n.translations.EsStrings
import com.example.core.i18n.translations.FrStrings
import com.example.core.i18n.translations.ItStrings
import com.example.core.i18n.translations.JaStrings
import com.example.core.i18n.translations.KoStrings
import com.example.core.i18n.translations.NlStrings
import com.example.core.i18n.translations.PtBrStrings
import com.example.core.i18n.translations.TrStrings
import com.example.domain.model.AppLanguage
import java.util.Locale

object LocalizationRegistry {

    fun stringsFor(language: AppLanguage, systemLocale: Locale = Locale.getDefault()): AppStrings {
        return when (language.resolveEffective(systemLocale)) {
            AppLanguage.EN, AppLanguage.SYSTEM -> EnStrings
            AppLanguage.TR -> TrStrings
            AppLanguage.DE -> DeStrings
            AppLanguage.FR -> FrStrings
            AppLanguage.ES -> EsStrings
            AppLanguage.IT -> ItStrings
            AppLanguage.PT_BR -> PtBrStrings
            AppLanguage.JA -> JaStrings
            AppLanguage.KO -> KoStrings
            AppLanguage.NL -> NlStrings
        }
    }

    fun localeFor(language: AppLanguage, systemLocale: Locale = Locale.getDefault()): Locale {
        return when (language.resolveEffective(systemLocale)) {
            AppLanguage.EN, AppLanguage.SYSTEM -> Locale.ENGLISH
            AppLanguage.TR -> Locale("tr", "TR")
            AppLanguage.DE -> Locale.GERMAN
            AppLanguage.FR -> Locale.FRENCH
            AppLanguage.ES -> Locale("es", "ES")
            AppLanguage.IT -> Locale.ITALIAN
            AppLanguage.PT_BR -> Locale("pt", "BR")
            AppLanguage.JA -> Locale.JAPANESE
            AppLanguage.KO -> Locale.KOREAN
            AppLanguage.NL -> Locale("nl", "NL")
        }
    }

    val supportedLanguages: List<AppLanguage> = listOf(
        AppLanguage.SYSTEM,
        AppLanguage.EN,
        AppLanguage.TR,
        AppLanguage.DE,
        AppLanguage.FR,
        AppLanguage.ES,
        AppLanguage.IT,
        AppLanguage.PT_BR,
        AppLanguage.JA,
        AppLanguage.KO,
        AppLanguage.NL
    )
}
