package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.care.*
import com.example.data.local.db.PawLifeDatabase
import com.example.data.local.db.PawLifeDatabaseMigrations
import com.example.data.local.entity.PetProfileEntity
import com.example.domain.care.*
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSpecies
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[36])
class CareDatabaseTest {
    private val context:Context=ApplicationProvider.getApplicationContext()
    private fun pet(id:String)=PetProfileEntity.fromDomain(PetProfile(id,"Pati",species=PetSpecies.CAT,createdAtEpochMillis=0,updatedAtEpochMillis=0))
    @Test fun migrateAndRetainProfile()= runBlocking {
        val name="migration-${UUID.randomUUID()}"
        val file=context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val schema=File("schemas/com.example.data.local.db.PawLifeDatabase/1.json").takeIf { it.exists() }
            ?:File("app/schemas/com.example.data.local.db.PawLifeDatabase/1.json")
        val json=JSONObject(schema.readText()).getJSONObject("database")
        SQLiteDatabase.openOrCreateDatabase(file,null).use { sqlite ->
            val entities=json.getJSONArray("entities")
            for(i in 0 until entities.length()){
                val e=entities.getJSONObject(i);val table=e.getString("tableName")
                sqlite.execSQL(e.getString("createSql").replace("\${TABLE_NAME}",table))
                val indexes=e.optJSONArray("indices")
                if(indexes!=null)for(j in 0 until indexes.length())sqlite.execSQL(indexes.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}",table))
            }
            val setup=json.getJSONArray("setupQueries")
            for(i in 0 until setup.length())sqlite.execSQL(setup.getString(i))
            sqlite.execSQL("INSERT INTO pet_profiles(id,name,species,sex,preferredWeightUnit,neuteredStatus,createdAtEpochMillis,updatedAtEpochMillis) VALUES ('p','Pati','cat','unknown','kg','unknown',0,0)")
            sqlite.version=1
        }
        val db=Room.databaseBuilder(context,PawLifeDatabase::class.java,name).addMigrations(*PawLifeDatabaseMigrations.ALL_MIGRATIONS).build()
        try { assertEquals("Pati",db.petDao().getPetById("p")?.name);assertTrue(db.careDao().entries("p").isEmpty()) }
        finally { db.close();context.deleteDatabase(name) }
    }
    @Test fun doseUniqueAndProfileUpsertPreservesChildren()=runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,PawLifeDatabase::class.java).build()
        try {
            db.petDao().upsertPet(pet("p"));db.petDao().upsertPet(pet("q"))
            val repo=CareRepository(db)
            val day=CareSchedule.day(System.currentTimeMillis())
            val p=CarePlan(petId="p",kind=CareKind.MEDICATION,title="Medicine",startDay=day,minute=500)
            repo.save(p)
            val o=CareSchedule.occurrence(p,day)!!
            assertTrue(repo.complete(o,CareStatus.DONE))
            assertFalse(repo.complete(o,CareStatus.DONE))
            db.petDao().upsertPet(pet("p").copy(name="New"))
            assertEquals(1,db.careDao().entries("p").size)
            assertTrue(db.careDao().entries("q").isEmpty())
            db.petDao().deletePetById("p")
            assertTrue(db.careDao().entries("p").isEmpty())
            assertNull(db.careDao().plan(p.id))
        } finally { db.close() }
    }
}
