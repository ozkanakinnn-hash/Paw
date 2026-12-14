package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.db.*
import com.example.data.local.entity.PetProfileEntity
import com.example.data.life.*
import com.example.domain.life.*
import com.example.domain.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.*
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[36])
class LifeDatabaseTest {
    private val context:Context=ApplicationProvider.getApplicationContext()
    private fun pet(id:String)=PetProfileEntity.fromDomain(PetProfile(id,"Pati",species=PetSpecies.CAT,createdAtEpochMillis=0,updatedAtEpochMillis=0))
    @Test fun vaultIsolationChunkRoundTripAndCascade()=runBlocking{
        val db=Room.inMemoryDatabaseBuilder(context,PawLifeDatabase::class.java).build()
        try{
            db.petDao().upsertPet(pet("p"));db.petDao().upsertPet(pet("q"))
            val repo=LifeRepository(db)
            val bytes=ByteArray(300000){(it%251).toByte()}
            "%PDF-1.7".toByteArray().copyInto(bytes)
            val doc=repo.importDocument("p",DocumentKind.LAB,"lab.pdf",ByteArrayInputStream(bytes))
            val output=ByteArrayOutputStream();repo.export("p",doc.id,output)
            assertArrayEquals(bytes,output.toByteArray())
            assertTrue(repo.documents("q").first().isEmpty())
            assertTrue(runCatching{repo.export("q",doc.id,ByteArrayOutputStream())}.isFailure)
            assertTrue(runCatching{repo.importDocument("p",DocumentKind.OTHER,"bad",ByteArrayInputStream(byteArrayOf(1,2,3)))}.isFailure)
            repo.save(LifeRecordEntity("r","p","EXPENSE","VET","Checkup",2000,"USD",20000,""))
            repo.goal(LifeGoalEntity("p","EXPENSE","USD",5000))
            db.petDao().upsertPet(pet("p").copy(name="New"))
            assertEquals(1,repo.records("p").first().size)
            db.petDao().deletePetById("p")
            assertTrue(repo.documents("p").first().isEmpty())
            assertTrue(db.lifeDao().chunks(doc.id).isEmpty())
            assertTrue(repo.records("p").first().isEmpty())
            assertTrue(repo.goals("p").first().isEmpty())
        }finally{db.close()}
    }
    @Test fun migrateV2RetainsCare()=runBlocking {
        val name="life-migration-${UUID.randomUUID()}";val file=context.getDatabasePath(name);file.parentFile?.mkdirs()
        val schema=File("schemas/com.example.data.local.db.PawLifeDatabase/2.json").takeIf{it.exists()}?:File("app/schemas/com.example.data.local.db.PawLifeDatabase/2.json")
        val json=JSONObject(schema.readText()).getJSONObject("database")
        SQLiteDatabase.openOrCreateDatabase(file,null).use{sqlite->
            val entities=json.getJSONArray("entities")
            for(i in 0 until entities.length()){
                val e=entities.getJSONObject(i);val table=e.getString("tableName")
                sqlite.execSQL(e.getString("createSql").replace("\${TABLE_NAME}",table))
                val indexes=e.optJSONArray("indices")
                if(indexes!=null)for(j in 0 until indexes.length())sqlite.execSQL(indexes.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}",table))
            }
            val setup=json.getJSONArray("setupQueries");for(i in 0 until setup.length())sqlite.execSQL(setup.getString(i))
            sqlite.execSQL("INSERT INTO pet_profiles(id,name,species,sex,preferredWeightUnit,neuteredStatus,createdAtEpochMillis,updatedAtEpochMillis) VALUES ('p','Pati','cat','unknown','kg','unknown',0,0)")
            sqlite.execSQL("INSERT INTO care_entries VALUES ('e','p','VACCINE','Vaccine',null,'','',0,null,null,'DONE','{}',null,null)")
            sqlite.version=2
        }
        val db=Room.databaseBuilder(context,PawLifeDatabase::class.java,name).addMigrations(*PawLifeDatabaseMigrations.ALL_MIGRATIONS).build()
        try{assertEquals("Pati",db.petDao().getPetById("p")?.name);assertEquals(1,db.careDao().entries("p").size);assertTrue(db.lifeDao().records("p").first().isEmpty())}
        finally{db.close();context.deleteDatabase(name)}
    }
}
