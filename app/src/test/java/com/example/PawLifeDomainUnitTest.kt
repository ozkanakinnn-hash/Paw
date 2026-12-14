package com.example

import com.example.core.i18n.LocalizationRegistry
import com.example.core.validation.InputValidator
import com.example.core.validation.PetFormInput
import com.example.core.validation.ValidationError
import com.example.domain.model.AppLanguage
import com.example.domain.model.DateFormatPreference
import com.example.domain.model.LifeStage
import com.example.domain.model.PetSpecies
import com.example.domain.model.TimeFormatPreference
import com.example.domain.model.WeightUnit
import com.example.domain.model.capabilities
import com.example.domain.util.PetMetricsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class PawLifeDomainUnitTest {

    @Test
    fun `validator rejects blank and oversized pet names`() {
        val blankResult = InputValidator.validatePetForm(
            PetFormInput(
                name = "   ",
                breed = "",
                weightText = "",
                weightUnit = WeightUnit.KG,
                birthDateEpochMillis = null,
                estimatedAgeMonthsText = "",
                adoptionDateEpochMillis = null,
                microchipNumber = "",
                allergies = "",
                chronicConditions = "",
                veterinarianName = "",
                veterinarianContact = "",
                specialNotes = ""
            )
        )
        assertFalse(blankResult.isValid)
        assertEquals(ValidationError.NameRequired, blankResult.nameError)

        val longName = "A".repeat(51)
        val longResult = InputValidator.validatePetForm(
            PetFormInput(
                name = longName,
                breed = "",
                weightText = "",
                weightUnit = WeightUnit.KG,
                birthDateEpochMillis = null,
                estimatedAgeMonthsText = "",
                adoptionDateEpochMillis = null,
                microchipNumber = "",
                allergies = "",
                chronicConditions = "",
                veterinarianName = "",
                veterinarianContact = "",
                specialNotes = ""
            )
        )
        assertFalse(longResult.isValid)
        assertEquals(ValidationError.NameTooLong, longResult.nameError)
    }

    @Test
    fun `validator checks weight bounds, lb conversion, and date ordering`() {
        val now = 1_700_000_000_000L
        val future = now + 86_400_000L
        val birth = now - (365L * 24 * 60 * 60 * 1000)
        val beforeBirth = birth - 86_400_000L

        val invalidRes = InputValidator.validatePetForm(
            PetFormInput(
                name = "  Milo  ",
                breed = "Golden",
                weightText = "-5",
                weightUnit = WeightUnit.KG,
                birthDateEpochMillis = future,
                estimatedAgeMonthsText = "abc",
                adoptionDateEpochMillis = beforeBirth,
                microchipNumber = "",
                allergies = "",
                chronicConditions = "",
                veterinarianName = "",
                veterinarianContact = "",
                specialNotes = ""
            ),
            nowEpochMillis = now
        )
        assertFalse(invalidRes.isValid)
        assertEquals(ValidationError.WeightOutOfRange, invalidRes.weightError)
        assertEquals(ValidationError.BirthDateInFuture, invalidRes.birthDateError)
        assertEquals(ValidationError.AdoptionBeforeBirth, invalidRes.adoptionDateError)

        val validLb = InputValidator.validatePetForm(
            PetFormInput(
                name = "  Luna ",
                breed = "  Siamese ",
                weightText = "22.0462",
                weightUnit = WeightUnit.LB,
                birthDateEpochMillis = birth,
                estimatedAgeMonthsText = "",
                adoptionDateEpochMillis = now,
                microchipNumber = "123456",
                allergies = "",
                chronicConditions = "",
                veterinarianName = "Dr. Ada",
                veterinarianContact = "+905550000000",
                specialNotes = ""
            ),
            nowEpochMillis = now
        )
        assertTrue(validLb.isValid)
        val validated = validLb.validated!!
        assertEquals("Luna", validated.trimmedName)
        assertEquals("Siamese", validated.breed)
        assertNotNull(validated.weightKg)
        assertEquals(10.0, validated.weightKg!!, 0.05)
        assertNull(validated.allergies)
    }

    @Test
    fun `age and life stage calculations work deterministically`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 14, 12, 0, 0)
        }
        val birthCal = Calendar.getInstance().apply {
            set(2024, Calendar.JUNE, 14, 12, 0, 0)
        }

        val age = PetMetricsCalculator.calculateAge(
            birthDateEpochMillis = birthCal.timeInMillis,
            estimatedAgeMonths = null,
            nowEpochMillis = nowCal.timeInMillis
        )!!
        assertEquals(2, age.years)
        assertEquals(6, age.months)
        assertFalse(age.isEstimated)
        assertEquals(LifeStage.ADULT, PetMetricsCalculator.resolveLifeStage(PetSpecies.DOG, age))

        val seniorHamsterAge = PetMetricsCalculator.calculateAge(null, 24)!!
        assertTrue(seniorHamsterAge.isEstimated)
        assertEquals(LifeStage.SENIOR, PetMetricsCalculator.resolveLifeStage(PetSpecies.HAMSTER, seniorHamsterAge))
    }

    @Test
    fun `all 10 languages resolve properly and unsupported locales fall back to English`() {
        assertEquals(AppLanguage.TR, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("tr-TR")))
        assertEquals(AppLanguage.PT_BR, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("pt-BR")))
        assertEquals(AppLanguage.DE, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("de-DE")))
        assertEquals(AppLanguage.JA, AppLanguage.SYSTEM.resolveEffective(Locale.JAPANESE))
        assertEquals(AppLanguage.EN, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("ru-RU")))

        val allRealLanguages = AppLanguage.entries.filter { it != AppLanguage.SYSTEM }
        assertEquals(10, allRealLanguages.size)

        allRealLanguages.forEach { lang ->
            val s = LocalizationRegistry.stringsFor(lang)
            assertTrue("Tagline blank for $lang", s.tagline.isNotBlank())
            assertTrue("Onboarding title 1 blank for $lang", s.onboardingTitle1.isNotBlank())
            assertTrue("Save label blank for $lang", s.save.isNotBlank())
            assertTrue("Settings title blank for $lang", s.settingsTitle.isNotBlank())
            PetSpecies.entries.forEach { sp ->
                assertTrue("Species $sp blank for $lang", s.speciesLabel(sp).isNotBlank())
            }
        }
    }

    @Test
    fun `species capabilities hide irrelevant fields for fish and hamster`() {
        val fishCaps = PetSpecies.FISH.capabilities()
        assertFalse(fishCaps.supportsWeight)
        assertFalse(fishCaps.supportsNeuteredStatus)
        assertFalse(fishCaps.supportsMicrochip)
        assertFalse(fishCaps.supportsSex)

        val hamsterCaps = PetSpecies.HAMSTER.capabilities()
        assertFalse(hamsterCaps.supportsNeuteredStatus)
        assertFalse(hamsterCaps.supportsMicrochip)
        assertTrue(hamsterCaps.supportsWeight)

        val dogCaps = PetSpecies.DOG.capabilities()
        assertTrue(dogCaps.supportsWeight)
        assertTrue(dogCaps.supportsNeuteredStatus)
        assertTrue(dogCaps.supportsMicrochip)
    }

    @Test
    fun `date and time formatting respect user preferences`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 5, 14, 30, 0)
        }
        val dmy = PetMetricsCalculator.formatDate(cal.timeInMillis, DateFormatPreference.DMY_DOT, Locale.ENGLISH)
        val mdy = PetMetricsCalculator.formatDate(cal.timeInMillis, DateFormatPreference.MDY_SLASH, Locale.ENGLISH)
        val ymd = PetMetricsCalculator.formatDate(cal.timeInMillis, DateFormatPreference.YMD_DASH, Locale.ENGLISH)
        assertEquals("05.03.2026", dmy)
        assertEquals("03/05/2026", mdy)
        assertEquals("2026-03-05", ymd)

        val t24 = PetMetricsCalculator.formatTime(cal.timeInMillis, TimeFormatPreference.HOUR_24, Locale.ENGLISH)
        assertEquals("14:30", t24)
    }
}
