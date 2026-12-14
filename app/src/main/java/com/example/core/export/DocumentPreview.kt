package com.example.core.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.data.life.LifeRepository
import com.example.data.life.PetDocumentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

data class PreviewPage(val image:Bitmap,val pages:Int,val page:Int)
object DocumentPreview {
    suspend fun render(context:Context,repo:LifeRepository,doc:PetDocumentEntity,index:Int):PreviewPage=withContext(Dispatchers.IO) {
        if(doc.mime=="application/pdf") {
            val file=File.createTempFile("paw-preview-",".pdf",context.cacheDir)
            try{
                repo.export(doc.petId,doc.id,FileOutputStream(file))
                ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use { fd->
                    PdfRenderer(fd).use { renderer->
                        require(renderer.pageCount>0)
                        val safe=index.coerceIn(0,renderer.pageCount-1)
                        renderer.openPage(safe).use { page->
                            val scale=(1024.0/max(page.width,page.height)).coerceAtMost(2.0)
                            val bitmap=Bitmap.createBitmap((page.width*scale).toInt().coerceAtLeast(1),(page.height*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            PreviewPage(bitmap,renderer.pageCount,safe)
                        }
                    }
                }
            }finally{file.delete()}
        }else{
            val bytes=ByteArrayOutputStream().also{repo.export(doc.petId,doc.id,it)}.toByteArray()
            val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
            require(bounds.outWidth>0&&bounds.outHeight>0)
            var sample=1
            while(max(bounds.outWidth,bounds.outHeight)/sample>1536)sample*=2
            val bitmap=requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample}))
            PreviewPage(bitmap,1,0)
        }
    }
}
