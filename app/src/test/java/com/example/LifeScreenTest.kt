package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.i18n.*
import com.example.data.life.LifeRepository
import com.example.data.local.db.PawLifeDatabase
import com.example.data.local.entity.PetProfileEntity
import com.example.domain.model.*
import com.example.ui.screens.life.LifeScreen
import com.example.ui.theme.PawLifeTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[36],qualifiers="w411dp-h915dp")
class LifeScreenTest {
    @get:Rule val compose=createComposeRule()
    @Test fun saveMilestoneThroughUi(){
        val context:Context=ApplicationProvider.getApplicationContext()
        val db=Room.inMemoryDatabaseBuilder(context,PawLifeDatabase::class.java).build()
        val pet=PetProfile("p","Pati",species=PetSpecies.DOG,createdAtEpochMillis=0,updatedAtEpochMillis=0)
        runBlocking{db.petDao().upsertPet(PetProfileEntity.fromDomain(pet))}
        val repo=LifeRepository(db)
        try{
            compose.setContent{
                CompositionLocalProvider(LocalAppStrings provides LocalizationRegistry.stringsFor(AppLanguage.EN),LocalEffectiveLocale provides Locale.ENGLISH){
                    PawLifeTheme(themeMode=ThemeMode.LIGHT){LifeScreen(pet,repo,{},initial="memories")}
                }
            }
            compose.onNodeWithTag("life_add_record").performClick()
            compose.onNodeWithTag("life_record_title").performTextReplacement("First park visit")
            compose.onNodeWithText("Save").performScrollTo().performClick()
            compose.waitUntil(10000){runBlocking{repo.records("p").first().any{it.title=="First park visit"}}}
            Assert.assertEquals(1,runBlocking{repo.records("p").first().size})
        }finally{db.close()}
    }
}
