package com.example.domain.util

import com.example.domain.model.DateFormatPreference
import com.example.domain.model.LifeStage
import com.example.domain.model.PetAge
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSpecies
import com.example.domain.model.TimeFormatPreference
import com.example.domain.model.WeightUnit
import com.example.domain.model.capabilities
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object PetMetricsCalculator {

    private const val KG_TO_LB = 2.20462262185

    fun kgToLb(kg: Double): Double = kg * KG_TO_LB

    fun lbToKg(lb: Double): Double = lb / KG_TO_LB

    fun formatWeight(weightKg: Double?, unit: WeightUnit): String? {
        if (weightKg == null || weightKg <= 0.0) return null
        val displayVal = when (unit) {
            WeightUnit.KG -> weightKg
            WeightUnit.LB -> kgToLb(weightKg)
        }
        val rounded = (displayVal * 10.0).roundToInt() / 10.0
        val numberStr = if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
        val unitLabel = if (unit == WeightUnit.KG) "kg" else "lb"
        return "$numberStr $unitLabel"
    }

    fun formatWeightForInput(weightKg: Double?, unit: WeightUnit): String {
        if (weightKg == null || weightKg <= 0.0) return ""
        val displayVal = if (unit == WeightUnit.KG) weightKg else kgToLb(weightKg)
        val rounded = (displayVal * 100.0).roundToInt() / 100.0
        return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
    }

    fun calculateAge(
        birthDateEpochMillis: Long?,
        estimatedAgeMonths: Int?,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): PetAge? {
        if (birthDateEpochMillis != null && birthDateEpochMillis <= nowEpochMillis) {
            val birth = Calendar.getInstance().apply { timeInMillis = birthDateEpochMillis }
            val now = Calendar.getInstance().apply { timeInMillis = nowEpochMillis }

            var years = now.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
            var months = now.get(Calendar.MONTH) - birth.get(Calendar.MONTH)
            var days = now.get(Calendar.DAY_OF_MONTH) - birth.get(Calendar.DAY_OF_MONTH)

            if (days < 0) {
                months -= 1
                val prevMonth = (now.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
            }
            if (months < 0) {
                years -= 1
                months += 12
            }
            if (years < 0) years = 0
            return PetAge(years = years, months = months, days = days, isEstimated = false)
        }

        if (estimatedAgeMonths != null && estimatedAgeMonths >= 0) {
            return PetAge(
                years = estimatedAgeMonths / 12,
                months = estimatedAgeMonths % 12,
                days = 0,
                isEstimated = true
            )
        }
        return null
    }

    fun resolveLifeStage(
        species: PetSpecies,
        age: PetAge?
    ): LifeStage {
        if (age == null) return LifeStage.UNKNOWN
        val totalMonths = age.totalMonths
        val caps = species.capabilities()
        return when {
            totalMonths < caps.babyMaxMonths -> LifeStage.BABY
            totalMonths < caps.youngMaxMonths -> LifeStage.YOUNG
            totalMonths >= caps.seniorMinMonths -> LifeStage.SENIOR
            else -> LifeStage.ADULT
        }
    }

    fun resolveLifeStage(pet: PetProfile, nowEpochMillis: Long = System.currentTimeMillis()): LifeStage {
        val age = calculateAge(pet.birthDateEpochMillis, pet.estimatedAgeMonths, nowEpochMillis)
        return resolveLifeStage(pet.species, age)
    }

    fun formatDate(
        epochMillis: Long,
        preference: DateFormatPreference,
        locale: Locale
    ): String {
        val date = Date(epochMillis)
        return when (preference) {
            DateFormatPreference.DMY_DOT -> SimpleDateFormat("dd.MM.yyyy", locale).format(date)
            DateFormatPreference.MDY_SLASH -> SimpleDateFormat("MM/dd/yyyy", locale).format(date)
            DateFormatPreference.YMD_DASH -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
            DateFormatPreference.LOCALE_MEDIUM -> DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(date)
        }
    }

    fun formatTime(
        epochMillis: Long,
        preference: TimeFormatPreference,
        locale: Locale
    ): String {
        val date = Date(epochMillis)
        val pattern = when (preference) {
            TimeFormatPreference.HOUR_24 -> "HH:mm"
            TimeFormatPreference.HOUR_12 -> "hh:mm a"
        }
        return SimpleDateFormat(pattern, locale).format(date)
    }
}
