package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.cloud.PetBackup
import com.example.data.local.db.PawLifeDatabase
import com.example.data.local.entity.PetProfileEntity
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSpecies
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[36])
class PetBackupTest {
    @Test fun restoresOnlySelectedPetAndRequiresReplacement()=runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,PawLifeDatabase::class.java).build()
        try{
            fun pet(id:String,name:String)=PetProfileEntity.fromDomain(PetProfile(id,name,species=PetSpecies.CAT,createdAtEpochMillis=0,updatedAtEpochMillis=0))
            db.petDao().upsertPet(pet("p","Pati"))
            db.petDao().upsertPet(pet("q","Other"))
            val backup=PetBackup(context,db)
            val pass="sample password 123".toCharArray()
            val bytes=backup.export("p",pass)
            db.petDao().upsertPet(pet("p","Changed"))
            assertTrue(runCatching{backup.restore(bytes,pass)}.isFailure)
            assertEquals("Changed",db.petDao().getPetById("p")?.name)
            assertTrue(runCatching{backup.restore(bytes,pass,true,"q")}.isFailure)
            assertEquals("p",backup.restore(bytes,pass,true))
            assertEquals("Pati",db.petDao().getPetById("p")?.name)
            assertEquals("Other",db.petDao().getPetById("q")?.name)
        }finally{db.close()}
    }
}
