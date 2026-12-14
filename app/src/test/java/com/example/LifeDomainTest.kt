package com.example

import com.example.domain.life.LifeMath
import com.example.core.i18n.LifeText
import com.example.core.export.PetExport
import com.example.data.life.LifeRepository
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class LifeDomainTest {
    @Test fun currencyUsesExactMinorUnits() {
        assertEquals(1234L,LifeMath.minorUnits("12,34","EUR"))
        assertEquals(123L,LifeMath.minorUnits("123","JPY"))
        assertNull(LifeMath.minorUnits("12.345","EUR"))
        assertNull(LifeMath.minorUnits("-2","USD"))
        assertEquals("12.34",LifeMath.majorUnits(1234,"USD").toPlainString())
    }
    @Test fun periodsAndGoals() {
        val d=LocalDate.of(2024,2,15).toEpochDay()
        assertEquals(29,LifeMath.monthDays(d).count())
        assertNull(LifeMath.calories("0"))
        assertEquals(400L,LifeMath.calories("400"))
        assertEquals(1f,LifeMath.ratio(20,10),0f)
    }
    @Test fun signaturesAndIdentityPrivacy() {
        assertEquals("application/pdf",LifeRepository.signature("%PDF-1.7".toByteArray()))
        assertNull(LifeRepository.signature("malicious".toByteArray()))
        assertEquals("PawLife\nPati\nCat",PetExport.identityPayload("Pati","Cat",""))
        assertFalse(PetExport.identityPayload("Pati","Cat","").contains("@"))
    }
    @Test fun allLanguagesComplete(){
        val en=LifeText.forLocale(Locale.ENGLISH)
        listOf("tr","en","de","fr","es","it","pt","ja","ko","nl").forEach { code ->
            val row=LifeText.forLocale(Locale.forLanguageTag(code))
            assertEquals(en.keys,row.keys)
            assertTrue(row.values.all{it.isNotBlank()})
        }
    }
}
