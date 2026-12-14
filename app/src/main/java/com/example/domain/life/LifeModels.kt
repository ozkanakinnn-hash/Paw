package com.example.domain.life

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.util.Currency

enum class LifeKind { EXPENSE, NUTRITION, MILESTONE }
enum class ExpenseCategory { FOOD, VET, MEDICATION, GROOMING, EQUIPMENT, OTHER }
enum class DocumentKind { VACCINATION, LAB, RECEIPT, OTHER }

object LifeMath {
    // Currency-specific integer minor units avoid floating-point expense errors.
    fun minorUnits(raw: String, currency: String): Long? = runCatching {
        val scale = Currency.getInstance(currency).defaultFractionDigits
        require(scale in 0..3)
        BigDecimal(raw.trim().replace(',', '.')).setScale(scale, RoundingMode.UNNECESSARY)
            .movePointRight(scale).longValueExact().takeIf { it in 1..1_000_000_000_000L }
    }.getOrNull()
    fun majorUnits(minor: Long, currency: String): BigDecimal =
        BigDecimal.valueOf(minor, Currency.getInstance(currency).defaultFractionDigits)
    fun monthDays(day: Long): LongRange = YearMonth.from(LocalDate.ofEpochDay(day)).let {
        it.atDay(1).toEpochDay()..it.atEndOfMonth().toEpochDay()
    }
    fun calories(raw: String): Long? = raw.trim().toLongOrNull()?.takeIf { it in 1..100_000 }
    fun ratio(actual: Long, goal: Long): Float = if (goal > 0) (actual.toDouble()/goal).coerceIn(0.0,1.0).toFloat() else 0f
}
