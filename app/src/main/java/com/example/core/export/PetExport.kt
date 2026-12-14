package com.example.core.export

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.OutputStream

object PetExport {
    fun identityPayload(name:String,species:String,contact:String):String {
        fun field(s:String)=s.replace(Regex("[\\r\\n\\p{Cntrl}]")," ").trim()
        return listOf("PawLife",field(name).take(100),field(species).take(50),field(contact).take(120))
            .filter { it.isNotBlank() }.joinToString("\n")
    }
    fun qr(payload:String):Bitmap {
        val matrix=QRCodeWriter().encode(payload,BarcodeFormat.QR_CODE,512,512,
            mapOf(EncodeHintType.CHARACTER_SET to "UTF-8",EncodeHintType.MARGIN to 4,EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M))
        val pixels=IntArray(matrix.width*matrix.height){ i->if(matrix[i%matrix.width,i/matrix.width])Color.BLACK else Color.WHITE }
        return Bitmap.createBitmap(pixels,matrix.width,matrix.height,Bitmap.Config.ARGB_8888)
    }
    // Native PDF, no remote service. StaticLayout handles international text and pagination.
    fun pdf(lines:List<String>,output:OutputStream) {
        val document=PdfDocument()
        val paint=TextPaint().apply { color=Color.rgb(32,44,37);textSize=12f;isAntiAlias=true }
        var pageNumber=1
        var page=document.startPage(PdfDocument.PageInfo.Builder(595,842,pageNumber).create())
        var y=32f
        try {
            for(line in lines) {
                val layout=StaticLayout.Builder.obtain(line,0,line.length,paint,531)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).build()
                for(i in 0 until layout.lineCount) {
                    val h=(layout.getLineBottom(i)-layout.getLineTop(i)).toFloat().coerceAtLeast(16f)
                    if(y+h>810f) {
                        document.finishPage(page)
                        page=document.startPage(PdfDocument.PageInfo.Builder(595,842,++pageNumber).create())
                        y=32f
                    }
                    // Draw clipped line from original layout, preserving script shaping.
                    page.canvas.save()
                    page.canvas.clipRect(32f,y,563f,y+h)
                    page.canvas.translate(32f,y-layout.getLineTop(i))
                    layout.draw(page.canvas)
                    page.canvas.restore()
                    y+=h
                }
                y+=6f
            }
            document.finishPage(page)
            output.use { document.writeTo(it) }
        } finally { document.close() }
    }
}
