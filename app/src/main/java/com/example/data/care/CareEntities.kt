package com.example.data.care

import androidx.room.*
import com.example.data.local.entity.PetProfileEntity
import com.example.domain.care.*
import org.json.JSONObject

private fun decodeDetails(value: String): Map<String,String> = JSONObject(value).let { json -> json.keys().asSequence().associateWith { json.optString(it) } }
private fun encodeDetails(value: Map<String,String>): String = JSONObject(value).toString()

@Entity(tableName = "care_plans", foreignKeys = [ForeignKey(entity = PetProfileEntity::class,
    parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("petId")])
data class CarePlanEntity(
    @PrimaryKey val id: String, val petId: String, val kind: String, val title: String,
    val amount: Double?, val unit: String, val notes: String, val startDay: Long, val minute: Int,
    val repeatRule: String, val endDay: Long?, val reminder: Boolean, val archived: Boolean,
    val intervalDays: Int, val details: String, val photoMediaId: String?, val photoPath: String?
) {
    fun domain() = CarePlan(id,petId,CareKind.valueOf(kind),title,amount,unit,notes,startDay,minute,RepeatRule.valueOf(repeatRule),endDay,reminder,archived,intervalDays,decodeDetails(details),photoMediaId,photoPath)
    companion object { fun from(p: CarePlan) = CarePlanEntity(p.id,p.petId,p.kind.name,p.title,p.amount,p.unit,p.notes,p.startDay,p.minute,p.repeat.name,p.endDay,p.reminder,p.archived,p.intervalDays,encodeDetails(p.details),p.photoMediaId,p.photoPath) }
}
@Entity(tableName = "care_entries", foreignKeys = [ForeignKey(entity = PetProfileEntity::class,
    parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("petId"), Index(value=["slot"], unique=true), Index(value=["petId","time"])])
data class CareEntryEntity(
    @PrimaryKey val id: String, val petId: String, val kind: String, val title: String,
    val amount: Double?, val unit: String, val notes: String, val time: Long,
    val planId: String?, val slot: String?, val status: String, val details: String, val photoMediaId: String?, val photoPath: String?
) {
    fun domain() = CareEntry(id,petId,CareKind.valueOf(kind),title,amount,unit,notes,time,planId,slot,CareStatus.valueOf(status),decodeDetails(details),photoMediaId,photoPath)
    companion object { fun from(e: CareEntry) = CareEntryEntity(e.id,e.petId,e.kind.name,e.title,e.amount,e.unit,e.notes,e.time,e.planId,e.slot,e.status.name,encodeDetails(e.details),e.photoMediaId,e.photoPath) }
}
@Entity(tableName = "care_deliveries", foreignKeys = [ForeignKey(entity = PetProfileEntity::class,
    parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)], indices = [Index("petId")])
data class CareDeliveryEntity(@PrimaryKey val slot: String, val petId: String, val at: Long)
@Dao
interface CareDao {
    @Query("SELECT * FROM care_plans WHERE petId=:petId ORDER BY startDay, minute") fun observePlans(petId: String): kotlinx.coroutines.flow.Flow<List<CarePlanEntity>>
    @Query("SELECT * FROM care_entries WHERE petId=:petId ORDER BY time DESC") fun observeEntries(petId: String): kotlinx.coroutines.flow.Flow<List<CareEntryEntity>>
    @Query("SELECT * FROM care_plans WHERE archived=0 AND reminder=1") suspend fun reminderPlans(): List<CarePlanEntity>
    @Query("SELECT * FROM care_entries WHERE kind='STOCK' AND status='DONE' ORDER BY time DESC") suspend fun stockEntries(): List<CareEntryEntity>
    @Query("DELETE FROM care_deliveries WHERE slot=:slot") suspend fun clearDelivery(slot:String)
    @Query("SELECT * FROM care_entries WHERE petId=:petId") suspend fun entries(petId: String): List<CareEntryEntity>
    @Query("SELECT * FROM care_plans WHERE id=:id") suspend fun plan(id: String): CarePlanEntity?
    @Query("SELECT * FROM care_entries WHERE id=:id") suspend fun entry(id: String): CareEntryEntity?
    @Upsert suspend fun savePlan(plan: CarePlanEntity)
    @Query("UPDATE care_plans SET photoMediaId=:mediaId, photoPath=:path WHERE id=:id AND petId=:petId") suspend fun setPlanPhoto(id:String,petId:String,mediaId:String?,path:String?):Int
    @Query("UPDATE care_entries SET photoMediaId=:mediaId, photoPath=:path WHERE id=:id AND petId=:petId") suspend fun setEntryPhoto(id:String,petId:String,mediaId:String?,path:String?):Int
    @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insertEntry(entry: CareEntryEntity): Long
    @Update suspend fun updateEntry(entry: CareEntryEntity)
    @Query("DELETE FROM care_entries WHERE id=:id AND petId=:petId") suspend fun deleteEntry(id: String, petId: String)
    @Query("UPDATE care_plans SET archived=1, reminder=0 WHERE id=:id AND petId=:petId") suspend fun archive(id: String, petId: String)
    @Query("SELECT slot FROM care_deliveries WHERE at>=:since") suspend fun delivered(since: Long): List<String>
    @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun markDelivered(delivery: CareDeliveryEntity): Long
    @Query("DELETE FROM care_deliveries WHERE at<:before AND slot NOT LIKE 'stock:%'") suspend fun pruneDelivered(before: Long)
}
