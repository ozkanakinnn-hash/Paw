package com.example.data.care

import androidx.room.withTransaction
import android.net.Uri
import com.example.domain.repository.MediaRepository
import com.example.domain.repository.MediaSaveResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import com.example.data.local.db.PawLifeDatabase
import com.example.domain.care.*
import kotlinx.coroutines.flow.map

class CareRepository(private val db: PawLifeDatabase, private val media: MediaRepository? = null, private val onChanged: () -> Unit = {}) {
    private val dao = db.careDao()
    fun plans(pet: String) = dao.observePlans(pet).map { list -> list.map { it.domain() } }
    fun entries(pet: String) = dao.observeEntries(pet).map { list -> list.map { it.domain() } }

    suspend fun save(plan: CarePlan) {
        require(plan.valid() && plan.kind.schedulable)
        db.withTransaction {
            val previous = dao.plan(plan.id)
            require(previous == null || previous.petId == plan.petId && previous.kind == plan.kind.name)
            dao.savePlan(CarePlanEntity.from(plan.copy(photoMediaId=previous?.photoMediaId,photoPath=previous?.photoPath)))
        }
        onChanged()
    }

    suspend fun record(entry: CareEntry): Boolean {
        require(entry.title.isNotBlank() && entry.title.length <= 120 && entry.notes.length <= 2000 && entry.unit.length <= 30)
        require(entry.amount == null || entry.amount.isFinite() && entry.amount > 0 && entry.unit.isNotBlank())
        require(entry.details.size <= 12 && entry.details.values.all { it.length <= 300 })
        require((entry.planId == null) == (entry.slot == null))
        val saved = db.withTransaction {
            val old = dao.entry(entry.id)
            require(old == null || old.petId == entry.petId && old.slot == entry.slot && old.kind == entry.kind.name)
            if (entry.planId != null && old == null) {
                val p = requireNotNull(dao.plan(entry.planId)).domain()
                require(p.petId == entry.petId && p.kind == entry.kind && !p.archived)
                val parts = requireNotNull(entry.slot).split(":")
                require(parts.size == 2 && parts[0] == p.id)
                require(CareSchedule.occurrence(p,parts[1].toLong())?.key == entry.slot)
            }
            val existing = dao.entries(entry.petId).map { it.domain() }.filterNot { it.id == entry.id }
            // A tracked stock may never be consumed below zero. Untracked feed is still loggable.
            val proposed = existing + entry
            val keys = (existing + listOfNotNull(old?.domain()) + entry).filter { it.kind == CareKind.STOCK }
                .map { it.title.trim().lowercase(java.util.Locale.ROOT) to it.unit }.distinct()
            require(keys.all { (title,unit) -> CareSchedule.stock(proposed,title,unit) >= -0.000001 })
            if (old == null) dao.insertEntry(CareEntryEntity.from(entry)) != -1L
            else { dao.updateEntry(CareEntryEntity.from(entry.copy(photoMediaId=old.photoMediaId,photoPath=old.photoPath))); true }
        }
        onChanged()
        return saved
    }
    suspend fun complete(o: CareOccurrence, status: CareStatus): Boolean = record(CareEntry(
        petId=o.plan.petId, kind=o.plan.kind, title=o.plan.title, amount=o.plan.amount,
        unit=o.plan.unit, notes=o.plan.notes, time=System.currentTimeMillis(), planId=o.plan.id,
        slot=o.key,status=status,details=o.plan.details))
    suspend fun archive(plan: CarePlan) { dao.archive(plan.id,plan.petId); onChanged() }
    suspend fun attachPhoto(petId:String,id:String,isPlan:Boolean,uri:Uri?) {
        val repository=requireNotNull(media)
        val saved=if(uri!=null) (repository.savePetPhotoFromUri(petId,uri) as? MediaSaveResult.Success)?.media ?: error("Photo rejected") else null
        val old=try {
            db.withTransaction {
                val previous=if(isPlan) dao.plan(id)?.takeIf{it.petId==petId}?.photoMediaId else dao.entry(id)?.takeIf{it.petId==petId}?.photoMediaId
                val count=if(isPlan)dao.setPlanPhoto(id,petId,saved?.id,saved?.localFilePath) else dao.setEntryPhoto(id,petId,saved?.id,saved?.localFilePath)
                check(count==1)
                previous
            }
        } catch(e:Exception) {
            if(saved!=null) withContext(NonCancellable){repository.deleteMediaById(saved.id)}
            throw e
        }
        if(old!=null) repository.deleteMediaById(old)
    }
    suspend fun delete(entry: CareEntry) {
        db.withTransaction {
            val rest=dao.entries(entry.petId).map { it.domain() }.filterNot { it.id == entry.id }
            if (entry.kind == CareKind.STOCK) require(CareSchedule.stock(rest,entry.title,entry.unit) >= -0.000001)
            val photo=dao.entry(entry.id)?.takeIf{it.petId==entry.petId}?.photoMediaId
            dao.deleteEntry(entry.id,entry.petId)
            photo
        }?.let{media?.deleteMediaById(it)}
        onChanged()
    }
}
