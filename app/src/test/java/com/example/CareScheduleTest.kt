package com.example
import com.example.domain.care.*
import com.example.core.i18n.CareText
import org.junit.Assert.*
import org.junit.Test
import java.time.*
import java.util.Locale

class CareScheduleTest {
    private val utc=ZoneId.of("UTC")
    private val jan31=LocalDate.of(2024,1,31).toEpochDay()
    private fun plan(rule:RepeatRule)=CarePlan(id="p",petId="pet",kind=CareKind.MEDICATION,title="vet plan",startDay=jan31,minute=510,repeat=rule)
    @Test fun monthlyClampsToLeapDayAndRecovers() {
        assertNotNull(CareSchedule.occurrence(plan(RepeatRule.MONTHLY),LocalDate.of(2024,2,29).toEpochDay(),utc))
        assertNotNull(CareSchedule.occurrence(plan(RepeatRule.MONTHLY),LocalDate.of(2024,3,31).toEpochDay(),utc))
        assertNull(CareSchedule.occurrence(plan(RepeatRule.MONTHLY),LocalDate.of(2024,3,29).toEpochDay(),utc))
    }
    @Test fun weeklyAndEndDate() {
        val p=plan(RepeatRule.WEEKLY).copy(endDay=jan31+7)
        assertEquals(2,CareSchedule.between(listOf(p),jan31,jan31+21,utc).size)
    }
    @Test fun customDayInterval() {
        val p=plan(RepeatRule.INTERVAL).copy(intervalDays=3)
        assertEquals(3,CareSchedule.between(listOf(p),jan31,jan31+6,utc).size)
    }
    @Test fun editTimeDoesNotDuplicateDose() {
        val p=plan(RepeatRule.DAILY)
        assertEquals(CareSchedule.occurrence(p,jan31,utc)!!.key,CareSchedule.occurrence(p.copy(minute=600),jan31,utc)!!.key)
    }
    @Test fun daylightSavingUsesWallClock() {
        val zone=ZoneId.of("Europe/Berlin")
        val d=LocalDate.of(2024,3,30).toEpochDay()
        val p=plan(RepeatRule.DAILY).copy(startDay=d)
        val a=CareSchedule.occurrence(p,d,zone)!!
        val b=CareSchedule.occurrence(p,d+1,zone)!!
        assertEquals(23*3600000L,b.at-a.at)
        assertEquals(8,Instant.ofEpochMilli(b.at).atZone(zone).hour)
    }
    @Test fun stockIgnoresSkippedAndOtherUnits() {
        fun entry(kind:CareKind,amount:Double,unit:String,status:CareStatus=CareStatus.DONE)=CareEntry(petId="p",kind=kind,title="Food",amount=amount,unit=unit,time=0,status=status)
        val entries=listOf(entry(CareKind.STOCK,1000.0,"g"),entry(CareKind.FOOD,100.0,"g"),entry(CareKind.FOOD,400.0,"g",CareStatus.SKIPPED),entry(CareKind.FOOD,1.0,"kg"))
        assertEquals(900.0,CareSchedule.stock(entries,"food","g"),0.00001)
        assertNull(CareSchedule.stockDays(entries,"food","g",0))
    }
    @Test fun everyLanguageHasLabels() {
        listOf("en","tr","de","fr","es","it","pt","ja","ko","nl").forEach { language->
            val t=CareText.forLocale(Locale(language))
            CareKind.entries.forEach{assertTrue(t.kind(it).isNotBlank())}
            assertTrue(t["gpsInfo"].isNotBlank())
        }
    }
}
