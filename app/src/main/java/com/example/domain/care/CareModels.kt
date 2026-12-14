package com.example.domain.care

import java.time.*
import java.util.UUID

enum class CareKind(val quantity: Boolean, val schedulable: Boolean) {
    VACCINE(false,true), MEDICATION(true,true), VET(false,true), PARASITE(false,true),
    HEALTH(false,false), SYMPTOM(false,false), FOOD(true,true), WATER(true,true),
    WEIGHT(true,false), GROOMING(false,true), WALK(true,true), PLAY(true,true),
    SLEEP(true,true), STOCK(true,false), CUSTOM(false,true)
}
enum class RepeatRule { ONCE, DAILY, WEEKLY, MONTHLY, INTERVAL }
enum class CareStatus { DONE, SKIPPED }
data class CarePlan(
    val id: String = UUID.randomUUID().toString(),
    val petId: String, val kind: CareKind, val title: String,
    val amount: Double? = null, val unit: String = "", val notes: String = "",
    val startDay: Long, val minute: Int, val repeat: RepeatRule = RepeatRule.ONCE,
    val endDay: Long? = null, val reminder: Boolean = false, val archived: Boolean = false,
    val intervalDays: Int = 1, val details: Map<String,String> = emptyMap(),
    val photoMediaId: String? = null, val photoPath: String? = null
) {
    fun valid() = title.isNotBlank() && title.length <= 120 && notes.length <= 2000 &&
        minute in 0..1439 && (endDay == null || endDay >= startDay) &&
        (amount == null || amount.isFinite() && amount > 0) && unit.length <= 30 &&
        (amount == null || unit.isNotBlank()) && intervalDays in 1..365 &&
        details.size <= 12 && details.values.all { it.length <= 300 }
}
data class CareEntry(
    val id: String = UUID.randomUUID().toString(), val petId: String,
    val kind: CareKind, val title: String, val amount: Double? = null,
    val unit: String = "", val notes: String = "", val time: Long,
    val planId: String? = null, val slot: String? = null, val status: CareStatus = CareStatus.DONE,
    val details: Map<String,String> = emptyMap(),
    val photoMediaId: String? = null, val photoPath: String? = null
)
data class CareOccurrence(val plan: CarePlan, val day: Long, val at: Long) {
    val key: String get() = "${plan.id}:$day"
}
object CareSchedule {
    fun day(now: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toEpochDay()
    fun occurrence(plan: CarePlan, day: Long, zone: ZoneId = ZoneId.systemDefault()): CareOccurrence? {
        if (plan.archived || day < plan.startDay || (plan.endDay != null && day > plan.endDay)) return null
        val start = LocalDate.ofEpochDay(plan.startDay)
        val date = LocalDate.ofEpochDay(day)
        val matches = when(plan.repeat) {
            RepeatRule.ONCE -> day == plan.startDay
            RepeatRule.DAILY -> true
            RepeatRule.WEEKLY -> (day - plan.startDay) % 7 == 0L
            RepeatRule.INTERVAL -> (day-plan.startDay) % plan.intervalDays == 0L
            RepeatRule.MONTHLY -> date.dayOfMonth == minOf(start.dayOfMonth, date.lengthOfMonth())
        }
        if (!matches) return null
        val at = date.atTime(plan.minute / 60, plan.minute % 60).atZone(zone).toInstant().toEpochMilli()
        return CareOccurrence(plan, day, at)
    }
    fun between(plans: List<CarePlan>, first: Long, last: Long, zone: ZoneId = ZoneId.systemDefault()): List<CareOccurrence> {
        require(last >= first && last-first <= 366)
        return plans.flatMap { p -> (first..last).mapNotNull { occurrence(p,it,zone) } }.sortedBy { it.at }
    }
    fun stock(entries: List<CareEntry>, title: String, unit: String): Double =
        entries.filter { it.status == CareStatus.DONE && it.title.trim().equals(title.trim(),true) && it.unit == unit }
            .sumOf { when(it.kind) { CareKind.STOCK -> it.amount ?: 0.0; CareKind.FOOD -> -(it.amount ?: 0.0); else -> 0.0 } }
    fun stockDays(entries: List<CareEntry>, title: String, unit: String, now: Long): Double? {
        val start = day(now)-6
        val logs = entries.filter { it.kind == CareKind.FOOD && it.status == CareStatus.DONE &&
            it.title.trim().equals(title.trim(),true) && it.unit == unit && day(it.time) in start..day(now) }
        if (logs.map { day(it.time) }.distinct().size < 3) return null
        val average = logs.sumOf { it.amount ?: 0.0 } / 7.0
        return if (average > 0) (stock(entries,title,unit)/average).coerceAtLeast(0.0) else null
    }
}
