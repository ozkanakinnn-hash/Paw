package com.example

import com.example.core.export.PetExport
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[36])
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class PetExportTest {
    @Test fun pdfOutputHasHeader(){
        val out=java.io.ByteArrayOutputStream()
        PetExport.pdf(listOf("PawLife","Pati — Aşı", "記録"),out)
        assertTrue(out.toByteArray().take(5).toByteArray().decodeToString().startsWith("%PDF"))
    }
    @Test fun qrRoundTrip(){
        val payload=PetExport.identityPayload("Pati","Kedi","")
        val bitmap=PetExport.qr(payload)
        val pixels=IntArray(bitmap.width*bitmap.height)
        bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height)
        val decoded=MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width,bitmap.height,pixels))))
        assertEquals(payload,decoded.text)
    }
}
