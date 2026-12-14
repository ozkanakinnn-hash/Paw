package com.example

import com.example.core.i18n.DashboardText
import com.example.domain.care.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class DashboardSnapshotTest {
    private val now=LocalDate.of(2026,12,14).atTime(10,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val day=CareSchedule.day(now)

    @Test fun emptyAndOtherPetsDoNotInventCareOrHealthStatus(){
        val other=CarePlan("otherPlan","other",CareKind.VACCINE,"Other",startDay=day,minute=500)
        val s=DashboardSnapshot.from("pet",listOf(other),emptyList(),now)
        assertTrue(s.today.isEmpty())
        assertTrue(s.next.isEmpty())
        assertEquals(0,s.completed)
        assertNull(s.latestWeightKg)
    }

    @Test fun actualCompletedTasksNextDoseAndWeightAreScoped(){
        val daily=CarePlan("dose","pet",CareKind.MEDICATION,"Dose",startDay=day,minute=500,repeat=RepeatRule.DAILY)
        val vet=CarePlan("visit","pet",CareKind.VET,"Visit",startDay=day+12,minute=600)
        val done=CareEntry(petId="pet",kind=CareKind.MEDICATION,title="Dose",time=now,slot="dose:$day")
        val weight=CareEntry(petId="pet",kind=CareKind.WEIGHT,title="Weight",amount=4.8,unit="kg",time=now)
        val other=weight.copy(petId="else",amount=30.0,time=now+1)
        val s=DashboardSnapshot.from("pet",listOf(daily,vet),listOf(done,weight,other),now)
        assertEquals(1,s.today.size)
        assertEquals(1,s.completed)
        assertEquals(day+1,requireNotNull(s.next[CareKind.MEDICATION]).day)
        assertEquals(day+12,requireNotNull(s.next[CareKind.VET]).day)
        assertEquals(4.8,s.latestWeightKg?:0.0,0.0)
    }

    @Test fun skipsDoNotCountAsCompletionAndFuturePlansAreShown(){
        val p=CarePlan("vax","pet",CareKind.VACCINE,"Vaccine",startDay=day+500,minute=800)
        val task=CarePlan("meal","pet",CareKind.FOOD,"Meal",startDay=day,minute=500)
        val skip=CareEntry(petId="pet",kind=CareKind.FOOD,title="Meal",time=now,slot="meal:$day",status=CareStatus.SKIPPED)
        val s=DashboardSnapshot.from("pet",listOf(p,task),listOf(skip),now)
        assertEquals(day+500,requireNotNull(s.next[CareKind.VACCINE]).day)
        assertEquals(0,s.completed)
        assertEquals(CareStatus.SKIPPED,s.statuses["meal:$day"]?.status)
    }

    @Test fun compactLabelsAvailableForTenLanguages(){
        for(lang in listOf("en","tr","de","fr","es","it","pt-BR","ja","ko","nl")){
            val t=DashboardText.forLocale(Locale.forLanguageTag(lang))
            assertTrue(t.home.isNotBlank())
            assertTrue(t.noTasks.isNotBlank())
            assertTrue(t.completed(1,3).startsWith("1/3"))
        }
    }
}
