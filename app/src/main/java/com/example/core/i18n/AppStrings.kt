package com.example.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.model.LifeStage
import com.example.domain.model.NeuteredStatus
import com.example.domain.model.PetAge
import com.example.domain.model.PetSex
import com.example.domain.model.PetSpecies
import java.util.Locale

data class AppStrings(
    // Brand & Common
    val tagline: String,
    val loading: String,
    val save: String,
    val cancel: String,
    val delete: String,
    val edit: String,
    val add: String,
    val close: String,
    val back: String,
    val next: String,
    val skip: String,
    val done: String,
    val confirm: String,
    val notSet: String,
    val optional: String,
    val requiredFieldHint: String,

    // Onboarding
    val onboardingTitle1: String,
    val onboardingBody1: String,
    val onboardingTitle2: String,
    val onboardingBody2: String,
    val onboardingTitle3: String,
    val onboardingBody3: String,
    val onboardingTitle4: String,
    val onboardingBody4: String,
    val onboardingCreatePetCta: String,
    val onboardingContinueAppCta: String,
    val onboardingLanguageLabel: String,
    val onboardingStepIndicator: (Int, Int) -> String,

    // Greetings
    val greetingMorning: String,
    val greetingAfternoon: String,
    val greetingEvening: String,
    val greetingNight: String,

    // Bottom Navigation
    val navToday: String,
    val navHealth: String,
    val navCalendar: String,
    val navInsights: String,
    val navProfile: String,

    // Today Screen
    val activePetLabel: String,
    val switchPet: String,
    val addPet: String,
    val editProfile: String,
    val viewDetails: String,
    val quickActionsTitle: String,
    val dailyCareTitle: String,
    val dailyCareEmptyTitle: String,
    val dailyCareEmptyBody: String,
    val upcomingEventsTitle: String,
    val upcomingEventsEmptyTitle: String,
    val upcomingEventsEmptyBody: String,
    val noPetHomeTitle: String,
    val noPetHomeBody: String,
    val createFirstPet: String,
    val selectActivePetTitle: String,

    // Phase 2 Placeholder Tabs
    val phase2Badge: String,
    val healthEmptyTitle: String,
    val healthEmptyBody: String,
    val calendarEmptyTitle: String,
    val calendarEmptyBody: String,
    val insightsEmptyTitle: String,
    val insightsEmptyBody: String,

    // Profile & Pet List & Pet Detail
    val profileTitle: String,
    val myPetsTitle: String,
    val petsCountLabel: (Int) -> String,
    val activeBadge: String,
    val setAsActive: String,
    val noPetsProfileTitle: String,
    val noPetsProfileBody: String,
    val petDetailsTitle: String,
    val deletePetTitle: String,
    val deletePetMessage: (String) -> String,
    val sectionIdentity: String,
    val sectionPhysicalCare: String,
    val sectionMedicalNotes: String,
    val sectionVeterinarian: String,

    // Pet Fields
    val fieldName: String,
    val fieldSpecies: String,
    val fieldBreed: String,
    val fieldSex: String,
    val fieldBirthDate: String,
    val fieldEstimatedAgeMonths: String,
    val fieldAdoptionDate: String,
    val fieldWeight: String,
    val fieldNeutered: String,
    val fieldMicrochip: String,
    val fieldAllergies: String,
    val fieldChronicConditions: String,
    val fieldVetName: String,
    val fieldVetContact: String,
    val fieldSpecialNotes: String,
    val fieldAge: String,
    val fieldLifeStage: String,
    val fieldCreatedAt: String,
    val fieldUpdatedAt: String,

    // Pet Editor & Photo Picker
    val createPetTitle: String,
    val editPetTitle: String,
    val addPhoto: String,
    val changePhoto: String,
    val removePhoto: String,
    val clearDate: String,
    val pickDate: String,
    val ageInputHint: String,
    val birthDateOrEstimatedNote: String,
    val savePetSuccess: String,
    val deletePetSuccess: String,

    // Species
    val speciesDog: String,
    val speciesCat: String,
    val speciesBird: String,
    val speciesRabbit: String,
    val speciesHamster: String,
    val speciesFish: String,
    val speciesTurtle: String,
    val speciesOther: String,

    // Sex & Neutered & Life Stages
    val sexUnknown: String,
    val sexMale: String,
    val sexFemale: String,
    val neuteredUnknown: String,
    val neuteredYes: String,
    val neuteredNo: String,
    val neuteredNotApplicable: String,
    val lifeStageBaby: String,
    val lifeStageYoung: String,
    val lifeStageAdult: String,
    val lifeStageSenior: String,
    val lifeStageUnknown: String,

    // Age formatting
    val ageYearUnit: (Int) -> String,
    val ageMonthUnit: (Int) -> String,
    val ageDayUnit: (Int) -> String,
    val ageLessThanOneMonth: String,
    val ageEstimatedPrefix: String,

    // Validation & Media Errors
    val errNameRequired: String,
    val errNameTooLong: String,
    val errWeightInvalid: String,
    val errWeightRange: String,
    val errEstimatedAgeInvalid: String,
    val errBirthDateFuture: String,
    val errAdoptionDateFuture: String,
    val errAdoptionBeforeBirth: String,
    val errMediaUnsupported: String,
    val errMediaTooLarge: String,
    val errMediaCorrupt: String,
    val errMediaReadFailed: String,

    // Settings
    val settingsTitle: String,
    val settingsSectionGeneral: String,
    val settingsSectionUnitsFormat: String,
    val settingsSectionData: String,
    val settingsSectionAbout: String,
    val settingLanguage: String,
    val settingLanguageSystem: String,
    val settingTheme: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val settingWeightUnit: String,
    val unitKilograms: String,
    val unitPounds: String,
    val settingDateFormat: String,
    val settingTimeFormat: String,
    val time24Hour: String,
    val time12Hour: String,
    val settingAboutTitle: String,
    val settingAboutBody: String,
    val settingVersionLabel: String,
    val settingDeleteAllData: String,
    val settingDeleteAllDataSubtitle: String,
    val deleteAllConfirmTitle: String,
    val deleteAllConfirmMessage: String,
    val deleteAllConfirmButton: String,
    val dataClearedMessage: String
) {
    fun speciesLabel(species: PetSpecies): String = when (species) {
        PetSpecies.DOG -> speciesDog
        PetSpecies.CAT -> speciesCat
        PetSpecies.BIRD -> speciesBird
        PetSpecies.RABBIT -> speciesRabbit
        PetSpecies.HAMSTER -> speciesHamster
        PetSpecies.FISH -> speciesFish
        PetSpecies.TURTLE -> speciesTurtle
        PetSpecies.OTHER -> speciesOther
    }

    fun sexLabel(sex: PetSex): String = when (sex) {
        PetSex.UNKNOWN -> sexUnknown
        PetSex.MALE -> sexMale
        PetSex.FEMALE -> sexFemale
    }

    fun neuteredLabel(status: NeuteredStatus): String = when (status) {
        NeuteredStatus.UNKNOWN -> neuteredUnknown
        NeuteredStatus.YES -> neuteredYes
        NeuteredStatus.NO -> neuteredNo
        NeuteredStatus.NOT_APPLICABLE -> neuteredNotApplicable
    }

    fun lifeStageLabel(stage: LifeStage): String = when (stage) {
        LifeStage.BABY -> lifeStageBaby
        LifeStage.YOUNG -> lifeStageYoung
        LifeStage.ADULT -> lifeStageAdult
        LifeStage.SENIOR -> lifeStageSenior
        LifeStage.UNKNOWN -> lifeStageUnknown
    }

    fun formatAge(age: PetAge?): String {
        if (age == null) return notSet
        val core = when {
            age.years > 0 && age.months > 0 -> "${ageYearUnit(age.years)} ${ageMonthUnit(age.months)}"
            age.years > 0 -> ageYearUnit(age.years)
            age.months > 0 -> ageMonthUnit(age.months)
            age.days > 0 -> ageDayUnit(age.days)
            else -> ageLessThanOneMonth
        }
        return if (age.isEstimated) "$ageEstimatedPrefix $core" else core
    }
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> {
    error("AppStrings not provided in CompositionLocal")
}

val LocalEffectiveLocale = staticCompositionLocalOf<Locale> {
    Locale.ENGLISH
}
