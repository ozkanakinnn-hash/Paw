package com.example.data.life

import androidx.room.*
import com.example.data.local.entity.PetProfileEntity
import kotlinx.coroutines.flow.Flow

@Entity(tableName="life_records", foreignKeys=[ForeignKey(entity=PetProfileEntity::class,parentColumns=["id"],childColumns=["petId"],onDelete=ForeignKey.CASCADE)],indices=[Index(value=["petId","day"])])
data class LifeRecordEntity(@PrimaryKey val id:String,val petId:String,val kind:String,val category:String,val title:String,val amount:Long,val unit:String,val day:Long,val notes:String)

@Entity(tableName="life_goals",primaryKeys=["petId","kind","unit"],foreignKeys=[ForeignKey(entity=PetProfileEntity::class,parentColumns=["id"],childColumns=["petId"],onDelete=ForeignKey.CASCADE)])
data class LifeGoalEntity(val petId:String,val kind:String,val unit:String,val amount:Long)

@Entity(tableName="pet_documents",foreignKeys=[ForeignKey(entity=PetProfileEntity::class,parentColumns=["id"],childColumns=["petId"],onDelete=ForeignKey.CASCADE)],indices=[Index("petId")])
data class PetDocumentEntity(@PrimaryKey val id:String,val petId:String,val kind:String,val title:String,val mime:String,val size:Long,val createdAt:Long)

@Entity(tableName="pet_document_chunks",primaryKeys=["documentId","position"],foreignKeys=[ForeignKey(entity=PetDocumentEntity::class,parentColumns=["id"],childColumns=["documentId"],onDelete=ForeignKey.CASCADE)])
data class DocumentChunkEntity(val documentId:String,val position:Int,val bytes:ByteArray)

@Dao
interface LifeDao {
    @Query("SELECT * FROM life_records WHERE petId=:petId ORDER BY day DESC,id DESC") fun records(petId:String):Flow<List<LifeRecordEntity>>
    @Query("SELECT * FROM life_records WHERE id=:id") suspend fun record(id:String):LifeRecordEntity?
    @Upsert suspend fun saveRecord(record:LifeRecordEntity)
    @Query("DELETE FROM life_records WHERE petId=:petId AND id=:id") suspend fun deleteRecord(petId:String,id:String)
    @Query("SELECT * FROM life_goals WHERE petId=:petId") fun goals(petId:String):Flow<List<LifeGoalEntity>>
    @Upsert suspend fun saveGoal(goal:LifeGoalEntity)
    @Query("DELETE FROM life_goals WHERE petId=:petId AND kind=:kind AND unit=:unit") suspend fun deleteGoal(petId:String,kind:String,unit:String)
    @Query("SELECT * FROM pet_documents WHERE petId=:petId ORDER BY createdAt DESC") fun documents(petId:String):Flow<List<PetDocumentEntity>>
    @Query("SELECT * FROM pet_documents WHERE petId=:petId AND id=:id") suspend fun document(petId:String,id:String):PetDocumentEntity?
    @Query("SELECT COALESCE(SUM(size),0) FROM pet_documents") suspend fun totalDocumentBytes():Long
    @Insert suspend fun addDocument(document:PetDocumentEntity)
    @Insert suspend fun addChunk(chunk:DocumentChunkEntity)
    @Query("SELECT bytes FROM pet_document_chunks WHERE documentId=:id ORDER BY position") suspend fun chunks(id:String):List<ByteArray>
    @Query("DELETE FROM pet_documents WHERE petId=:petId AND id=:id") suspend fun deleteDocument(petId:String,id:String)
}
