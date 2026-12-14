package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import com.example.core.i18n.*
import java.util.Locale
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.care.CareRepository
import com.example.data.local.db.PawLifeDatabase
import com.example.data.local.entity.PetProfileEntity
import com.example.domain.care.CareKind
import com.example.domain.model.*
import com.example.ui.screens.today.TodayScreen
import com.example.ui.theme.PawLifeTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[36],qualifiers="w411dp-h915dp")
class DashboardUiTest {
    @get:Rule val compose=createComposeRule()
    @Test fun dashboardShortcutsOpenRealDestinations(){
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,PawLifeDatabase::class.java).build()
        val pet=PetProfile("p","Pati",species=PetSpecies.CAT,createdAtEpochMillis=0,updatedAtEpochMillis=0)
        runBlocking{db.petDao().upsertPet(PetProfileEntity.fromDomain(pet))}
        val repo=CareRepository(db)
        var kind:CareKind?=null
        var documents=false
        var calendar=false
        try{
            compose.setContent{
                CompositionLocalProvider(LocalAppStrings provides LocalizationRegistry.stringsFor(AppLanguage.EN),LocalEffectiveLocale provides Locale.ENGLISH){
                PawLifeTheme(themeMode=ThemeMode.LIGHT){
                    TodayScreen(pets=listOf(pet),activePet=pet,settings=AppSettings(),onSelectActivePet={},
                        onAddPet={},onEditPet={},onViewPetDetails={},onOpenSettings={},careRepository=repo,
                        onOpenCare={kind=it},onOpenCalendar={calendar=true},onOpenDocuments={documents=true})
                }
                }
            }
            compose.onNodeWithTag("today_screen").performScrollToNode(hasTestTag("home_medication"))
            compose.onNodeWithTag("home_medication").performClick()
            assertEquals(CareKind.MEDICATION,kind)
            compose.onNodeWithTag("today_screen").performScrollToNode(hasTestTag("home_documents"))
            compose.onNodeWithTag("home_documents").performClick()
            assertTrue(documents)
            compose.onNodeWithTag("today_screen").performScrollToNode(hasTestTag("today_notifications_button"))
            compose.onNodeWithTag("today_notifications_button").performClick()
            assertTrue(calendar)
            compose.onNodeWithTag("today_screen").performScrollToNode(hasTestTag("home_daily_care"))
            compose.onNodeWithTag("home_daily_care").assertIsDisplayed()
        }finally{db.close()}
    }
}
