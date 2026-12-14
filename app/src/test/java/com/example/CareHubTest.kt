package com.example
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.i18n.*
import com.example.data.care.CareRepository
import com.example.data.local.db.PawLifeDatabase
import com.example.data.local.entity.PetProfileEntity
import com.example.domain.model.*
import com.example.ui.screens.care.CareHub
import com.example.ui.theme.PawLifeTheme
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[36],qualifiers="w411dp-h915dp")
class CareHubTest {
    @get:Rule val compose=createComposeRule()
    @Test fun saveVaccinationThroughUi() {
        val context:Context=ApplicationProvider.getApplicationContext()
        val db=Room.inMemoryDatabaseBuilder(context,PawLifeDatabase::class.java).build()
        val pet=PetProfile("p","Pati",species=PetSpecies.DOG,createdAtEpochMillis=0,updatedAtEpochMillis=0)
        runBlocking { db.petDao().upsertPet(PetProfileEntity.fromDomain(pet)) }
        val repo=CareRepository(db)
        try {
            compose.setContent {
                CompositionLocalProvider(LocalAppStrings provides LocalizationRegistry.stringsFor(AppLanguage.EN),LocalEffectiveLocale provides Locale.ENGLISH) {
                    PawLifeTheme(themeMode=ThemeMode.LIGHT){CareHub(pet,repo)}
                }
            }
            compose.onNodeWithTag("care_hub").performScrollToNode(hasText("New record"))
            compose.onNodeWithText("New record").performClick()
            compose.onNodeWithTag("care_editor_title").performTextReplacement("Sample vaccination")
            compose.onNodeWithText("Save").performClick()
            compose.waitUntil(10000){runBlocking{db.careDao().entries("p").any{it.title=="Sample vaccination"}}}
            Assert.assertEquals(1,runBlocking{db.careDao().entries("p").size})
        } finally { db.close() }
    }
}
