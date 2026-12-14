package com.example.data.life

import androidx.room.withTransaction
import com.example.data.local.db.PawLifeDatabase
import com.example.domain.life.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

class LifeRepository(private val db:PawLifeDatabase) {
    private val dao=db.lifeDao()
    fun records(petId:String)=dao.records(petId)
    fun goals(petId:String)=dao.goals(petId)
    fun documents(petId:String)=dao.documents(petId)
    suspend fun care(petId:String)=db.careDao().entries(petId).map { it.domain() }.sortedByDescending { it.time }
    fun walks(petId:String)=db.walkDao().observe(petId)
    suspend fun save(r:LifeRecordEntity) = db.withTransaction {
        require(r.title.isNotBlank() && r.title.length<=120 && r.notes.length<=2000)
        require(dao.record(r.id)?.petId.let { it==null || it==r.petId })
        require(r.day in -36525L..100000L)
        when(LifeKind.valueOf(r.kind)) {
            LifeKind.EXPENSE -> { ExpenseCategory.valueOf(r.category); require(r.amount in 1..1_000_000_000_000L && LifeMath.minorUnits(LifeMath.majorUnits(r.amount,r.unit).toPlainString(),r.unit)==r.amount) }
            LifeKind.NUTRITION -> require(r.unit=="kcal" && r.amount in 1..100000)
            LifeKind.MILESTONE -> require(r.amount==0L && r.unit.isEmpty())
        }
        dao.saveRecord(r)
    }
    suspend fun delete(r:LifeRecordEntity)=dao.deleteRecord(r.petId,r.id)
    suspend fun goal(g:LifeGoalEntity) {
        require(g.kind==LifeKind.NUTRITION.name && g.unit=="kcal" || g.kind==LifeKind.EXPENSE.name)
        if(g.amount==0L) { dao.deleteGoal(g.petId,g.kind,g.unit);return }
        require(g.amount>0)
        if(g.kind==LifeKind.NUTRITION.name) require(g.amount<=100000)
        else require(LifeMath.minorUnits(LifeMath.majorUnits(g.amount,g.unit).toPlainString(),g.unit)==g.amount)
        dao.saveGoal(g)
    }
    suspend fun importDocument(petId:String,kind:DocumentKind,title:String,input:InputStream):PetDocumentEntity = withContext(Dispatchers.IO) {
        val name=title.trim().take(120)
        require(name.isNotBlank())
        // Read only a bounded amount. Validate magic bytes rather than trusting provider MIME or filename.
        val content=ArrayList<ByteArray>()
        var size=0L
        input.use { stream ->
            val buffer=ByteArray(CHUNK)
            while(true) {
                var count=0
                while(count<buffer.size){
                    val n=stream.read(buffer,count,buffer.size-count)
                    if(n<0)break
                    if(n==0){ val b=stream.read(); if(b<0)break; buffer[count++]=b.toByte() } else count+=n
                }
                if(count==0)break
                size+=count
                require(size<=MAX_DOCUMENT)
                content.add(buffer.copyOf(count))
            }
        }
        val mime=signature(content.firstOrNull()?:byteArrayOf()) ?: throw IllegalArgumentException("Unsupported document")
        val document=PetDocumentEntity(UUID.randomUUID().toString(),petId,kind.name,name,mime,size,System.currentTimeMillis())
        db.withTransaction {
            require(dao.totalDocumentBytes()+size<=MAX_VAULT)
            dao.addDocument(document)
            content.forEachIndexed { i,bytes -> dao.addChunk(DocumentChunkEntity(document.id,i,bytes)) }
        }
        document
    }
    suspend fun export(petId:String,id:String,output:OutputStream) = withContext(Dispatchers.IO) {
        output.use { stream ->
            val chunks=db.withTransaction { requireNotNull(dao.document(petId,id)); dao.chunks(id) }
            chunks.forEach { stream.write(it) }
        }
    }
    suspend fun deleteDocument(petId:String,id:String)=dao.deleteDocument(petId,id)
    companion object {
        const val CHUNK=128*1024
        const val MAX_DOCUMENT=10L*1024*1024
        const val MAX_VAULT=100L*1024*1024
        fun signature(bytes:ByteArray):String? {
            fun head(vararg v:Int)=bytes.size>=v.size && v.indices.all { (bytes[it].toInt() and 255) == v[it] }
            return when {
                head(37,80,68,70,45)->"application/pdf"
                head(255,216,255)->"image/jpeg"
                head(137,80,78,71,13,10,26,10)->"image/png"
                else->null
            }
        }
    }
}
