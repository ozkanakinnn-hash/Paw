package com.example

import com.example.core.cloud.BackupCipher
import com.example.core.i18n.CloudText
import org.junit.Test
import org.junit.Assert.*
import java.util.Locale

class BackupCipherTest {
    @Test fun encryptedRoundTripAndAuthentication() {
        val password="sample password 123".toCharArray()
        val payload="private pet details".toByteArray()
        val one=BackupCipher.encrypt(payload,password)
        val two=BackupCipher.encrypt(payload,password)
        assertFalse(one.contentEquals(two))
        assertFalse(String(one).contains("private pet details"))
        assertArrayEquals(payload,BackupCipher.decrypt(one,password))
        assertTrue(runCatching{BackupCipher.decrypt(one,"different password".toCharArray())}.isFailure)
        one[one.lastIndex]=(one.last().toInt() xor 1).toByte()
        assertTrue(runCatching{BackupCipher.decrypt(one,password)}.isFailure)
    }
    @Test fun validatesEnvelopeAndPassword(){
        assertTrue(runCatching{BackupCipher.encrypt(byteArrayOf(1),"short".toCharArray())}.isFailure)
        assertTrue(runCatching{BackupCipher.decrypt(ByteArray(50),"long password".toCharArray())}.isFailure)
    }
    @Test fun allTenLanguagesHaveSameKeys(){
        val en=CloudText.forLocale(Locale.ENGLISH)
        for(code in listOf("en","tr","de","fr","es","it","pt-BR","ja","ko","nl")){
            val row=CloudText.forLocale(Locale.forLanguageTag(code))
            assertEquals(en.keys,row.keys)
            assertTrue(row.values.all{it.isNotBlank()})
        }
    }
}
