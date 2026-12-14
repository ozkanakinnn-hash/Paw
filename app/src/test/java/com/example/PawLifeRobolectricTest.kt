package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.di.AppContainer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalEffectiveLocale
import com.example.core.i18n.LocalizationRegistry
import com.example.data.local.db.PawLifeDatabase
import com.example.data.local.media.SafeMediaStorage
import com.example.data.repository.LocalMediaRepository
import com.example.data.repository.LocalPetRepository
import com.example.data.repository.LocalSettingsRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSpecies
import com.example.domain.model.ThemeMode
import com.example.domain.repository.MediaErrorReason
import com.example.domain.repository.MediaRepository
import com.example.domain.repository.MediaSaveResult
import com.example.domain.repository.PetRepository
import com.example.domain.repository.SettingsRepository
import com.example.ui.PawLifeApp
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.today.TodayScreen
import com.example.ui.theme.PawLifeTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class PawLifeRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var dbFile: File
    private lateinit var database: PawLifeDatabase
    private lateinit var safeMediaStorage: SafeMediaStorage
    private lateinit var mediaRepository: MediaRepository
    private lateinit var petRepository: PetRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var container: AppContainer

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        dbFile = File(context.cacheDir, "test_pawlife_${UUID.randomUUID()}.db")
        database = buildDatabase()
        safeMediaStorage = SafeMediaStorage(context)
        mediaRepository = LocalMediaRepository(database.localMediaDao(), safeMediaStorage)
        petRepository = LocalPetRepository(database.petDao(), mediaRepository)
        settingsRepository = LocalSettingsRepository(database.appSettingsDao(), database.onboardingStateDao())
        container = object : AppContainer {
            override val petRepository: PetRepository get() = this@PawLifeRobolectricTest.petRepository
            override val settingsRepository: SettingsRepository get() = this@PawLifeRobolectricTest.settingsRepository
            override val mediaRepository: MediaRepository get() = this@PawLifeRobolectricTest.mediaRepository
        }
    }

    @After
    fun tearDown() {
        database.close()
        safeMediaStorage.deleteAllMediaFiles()
        if (dbFile.exists()) dbFile.delete()
    }

    private fun buildDatabase(): PawLifeDatabase {
        return Room.databaseBuilder(context, PawLifeDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
    }

    private fun waitUntilTag(tag: String, timeoutMs: Long = 5_000L) {
        composeTestRule.waitUntil(timeoutMs) {
            composeTestRule.onAllNodesWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
    }

    private fun waitUntilText(text: String, timeoutMs: Long = 5_000L) {
        composeTestRule.waitUntil(timeoutMs) {
            composeTestRule.onAllNodesWithText(text, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `database persists pets, active pet, settings, and onboarding across reopen`(): Unit = runBlocking {
        val petId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        petRepository.upsertPet(
            PetProfile(
                id = petId,
                name = "Pati",
                species = PetSpecies.CAT,
                breed = "Tekir",
                weightKg = 4.2,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now
            )
        )
        settingsRepository.setActivePetId(petId)
        settingsRepository.updateLanguage(AppLanguage.TR)
        settingsRepository.updateThemeMode(ThemeMode.DARK)
        settingsRepository.completeOnboarding()

        database.close()

        database = buildDatabase()
        val reopenedMedia = LocalMediaRepository(database.localMediaDao(), safeMediaStorage)
        val reopenedPets = LocalPetRepository(database.petDao(), reopenedMedia)
        val reopenedSettings = LocalSettingsRepository(database.appSettingsDao(), database.onboardingStateDao())

        val pets = reopenedPets.observeAllPets().first()
        assertEquals(1, pets.size)
        assertEquals("Pati", pets.first().name)
        assertEquals(PetSpecies.CAT, pets.first().species)

        val settings = reopenedSettings.getSettings()
        assertEquals(petId, settings.activePetId)
        assertEquals(AppLanguage.TR, settings.language)
        assertEquals(ThemeMode.DARK, settings.themeMode)

        val onboarding = reopenedSettings.getOnboardingState()
        assertTrue(onboarding.completed)
    }

    @Test
    fun `safe media storage downscales valid image, rejects corrupt input, and cleans up on pet delete`(): Unit = runBlocking {
        val petId = UUID.randomUUID().toString()
        val largeBitmap = Bitmap.createBitmap(2400, 1600, Bitmap.Config.ARGB_8888)
        val tempInputFile = File(context.cacheDir, "large_pet_photo.jpg")
        FileOutputStream(tempInputFile).use { fos ->
            largeBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        largeBitmap.recycle()

        val currentBytes = tempInputFile.readBytes()
        if (currentBytes.size < 3 || (currentBytes[0].toInt() and 0xFF) != 0xFF) {
            val validHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
            tempInputFile.writeBytes(validHeader + currentBytes)
        }

        val saveResult = mediaRepository.savePetPhotoFromUri(petId, Uri.fromFile(tempInputFile))
        assertTrue(saveResult is MediaSaveResult.Success)
        val savedMedia = (saveResult as MediaSaveResult.Success).media
        assertTrue(savedMedia.widthPx <= 1024)
        assertTrue(savedMedia.heightPx <= 1024)
        val storedFile = File(savedMedia.localFilePath)
        assertTrue(storedFile.exists())

        val now = System.currentTimeMillis()
        petRepository.upsertPet(
            PetProfile(
                id = petId,
                name = "Badem",
                species = PetSpecies.DOG,
                photoMediaId = savedMedia.id,
                photoPath = savedMedia.localFilePath,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now
            )
        )

        petRepository.deletePet(petId)
        assertFalse(storedFile.exists())
        assertNull(petRepository.getPetById(petId))

        val corruptFile = File(context.cacheDir, "corrupt_photo.jpg").apply {
            writeText("not-an-image-at-all")
        }
        val corruptResult = mediaRepository.savePetPhotoFromUri(petId, Uri.fromFile(corruptFile))
        assertTrue(corruptResult is MediaSaveResult.Error)
        assertEquals(MediaErrorReason.CORRUPT_IMAGE, (corruptResult as MediaSaveResult.Error).reason)

        tempInputFile.delete()
        corruptFile.delete()
    }

    @Test
    fun `first launch opens onboarding, completes once, and is skipped on subsequent launch`() {
        composeTestRule.setContent {
            PawLifeApp(container = container)
        }
        waitUntilTag("onboarding_screen")
        composeTestRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()

        waitUntilTag("today_screen")
        composeTestRule.onNodeWithTag("today_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("empty_home_pet_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("today_screen")
            .performScrollToNode(hasTestTag("today_daily_care_empty"))
        composeTestRule.onNodeWithTag("today_daily_care_empty").assertIsDisplayed()
        composeTestRule.onNodeWithTag("today_screen")
            .performScrollToNode(hasTestTag("today_upcoming_events_empty"))
        composeTestRule.onNodeWithTag("today_upcoming_events_empty").assertIsDisplayed()

        val state = runBlocking { settingsRepository.getOnboardingState() }
        assertTrue(state.completed)
    }

    @Test
    fun `cuj create multiple pets, switch active, edit, cancel and confirm delete`() {
        runBlocking { settingsRepository.completeOnboarding() }

        composeTestRule.setContent {
            PawLifeApp(container = container)
        }
        waitUntilTag("empty_home_create_pet_button")

        // Create first pet via empty card CTA
        composeTestRule.onNodeWithTag("empty_home_create_pet_button").performClick()
        waitUntilTag("pet_editor_screen")
        composeTestRule.onNodeWithTag("pet_editor_name_input").performTextInput("Milo")
        composeTestRule.onNodeWithTag("pet_editor_top_save_button").performClick()

        waitUntilTag("active_pet_add_button")
        waitUntilText("Milo")
        composeTestRule.onNodeWithText("Milo").assertIsDisplayed()

        // Create second pet
        composeTestRule.onNodeWithTag("active_pet_add_button").performClick()
        waitUntilTag("pet_editor_screen")
        composeTestRule.onNodeWithTag("species_chip_cat").performClick()
        composeTestRule.onNodeWithTag("pet_editor_name_input").performTextInput("Luna")
        composeTestRule.onNodeWithTag("pet_editor_top_save_button").performClick()

        waitUntilTag("active_pet_switch_button")
        waitUntilText("Luna")
        composeTestRule.onNodeWithText("Luna").assertIsDisplayed()

        // Switch back to Milo
        val pets = runBlocking { petRepository.observeAllPets().first() }
        assertEquals(2, pets.size)
        val milo = pets.first { it.name == "Milo" }
        composeTestRule.onNodeWithTag("active_pet_switch_button").performClick()
        waitUntilTag("switch_pet_item_${milo.id}")
        composeTestRule.onNodeWithTag("switch_pet_item_${milo.id}").performClick()

        waitUntilTag("quick_action_view_pet")
        waitUntilText("Milo")
        composeTestRule.onNodeWithText("Milo").assertIsDisplayed()

        // View details, cancel delete, then confirm delete
        composeTestRule.onNodeWithTag("quick_action_view_pet").performClick()
        waitUntilTag("pet_detail_delete_button")
        composeTestRule.onNodeWithTag("pet_detail_delete_button").performClick()
        waitUntilTag("cancel_delete_pet_button")
        composeTestRule.onNodeWithTag("cancel_delete_pet_button").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(runBlocking { petRepository.getPetById(milo.id) })

        composeTestRule.onNodeWithTag("pet_detail_delete_button").performClick()
        waitUntilTag("confirm_delete_pet_button")
        composeTestRule.onNodeWithTag("confirm_delete_pet_button").performClick()
        waitUntilTag("active_pet_card")
        waitUntilText("Luna")
        assertNull(runBlocking { petRepository.getPetById(milo.id) })
    }

    @Test
    fun `settings language switch updates ui immediately and delete all data wipes database`() {
        runBlocking {
            settingsRepository.completeOnboarding()
            val now = System.currentTimeMillis()
            petRepository.upsertPet(
                PetProfile(
                    id = UUID.randomUUID().toString(),
                    name = "Karamel",
                    species = PetSpecies.DOG,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )
            )
        }

        composeTestRule.setContent {
            PawLifeApp(container = container)
        }
        waitUntilTag("today_settings_button")

        composeTestRule.onNodeWithTag("today_settings_button").performClick()
        waitUntilTag("settings_screen")

        // Switch language to Turkish live
        composeTestRule.onNodeWithTag("settings_language_row").performClick()
        waitUntilTag("settings_lang_option_tr")
        composeTestRule.onNodeWithTag("settings_lang_option_tr").performClick()
        composeTestRule.waitUntil(5_000L) {
            composeTestRule.onAllNodesWithTag("settings_lang_option_tr").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ayarlar").assertIsDisplayed()

        // Switch theme to Dark
        composeTestRule.onNodeWithTag("settings_theme_dark").performClick()
        waitUntilText("Koyu")
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.DARK, runBlocking { settingsRepository.getSettings().themeMode })

        // Scroll LazyColumn to Delete All Local Data and confirm
        composeTestRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("settings_delete_all_button"))
        composeTestRule.onNodeWithTag("settings_delete_all_button").performClick()
        waitUntilTag("confirm_delete_all_data_button")
        composeTestRule.onNodeWithTag("confirm_delete_all_data_button").performClick()

        // After wiping all data including onboarding state, app navigates back to Onboarding
        waitUntilTag("onboarding_screen")
        val petsAfter = runBlocking { petRepository.observeAllPets().first() }
        assertTrue(petsAfter.isEmpty())
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp")
    fun `small screen, large font scale, and German locale render cleanly without errors`() {
        val deStrings = LocalizationRegistry.stringsFor(AppLanguage.DE)
        val now = System.currentTimeMillis()
        val pet = PetProfile(
            id = "de-pet-1",
            name = "Maximilian von Schnauzer",
            species = PetSpecies.DOG,
            breed = "Zwergschnauzer",
            weightKg = 8.4,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides deStrings,
                LocalEffectiveLocale provides Locale.GERMAN,
                LocalDensity provides Density(density = 2f, fontScale = 1.6f)
            ) {
                PawLifeTheme(themeMode = ThemeMode.LIGHT) {
                    TodayScreen(
                        pets = listOf(pet),
                        activePet = pet,
                        settings = AppSettings(language = AppLanguage.DE),
                        onSelectActivePet = {},
                        onAddPet = {},
                        onEditPet = {},
                        onViewPetDetails = {},
                        onOpenSettings = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("today_screen")
            .performScrollToNode(hasTestTag("active_pet_card"))
        composeTestRule.onNodeWithText("Maximilian von Schnauzer", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp")
    fun `onboarding renders cleanly across compact density`() {
        val enStrings = LocalizationRegistry.stringsFor(AppLanguage.EN)
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppStrings provides enStrings,
                LocalEffectiveLocale provides Locale.ENGLISH,
                LocalDensity provides Density(density = 1.5f, fontScale = 1.3f)
            ) {
                PawLifeTheme(themeMode = ThemeMode.DARK) {
                    OnboardingScreen(
                        initialStep = 0,
                        selectedLanguage = AppLanguage.EN,
                        onLanguageSelected = {},
                        onStepChanged = {},
                        onSkip = {},
                        onCreateFirstPet = {},
                        onContinueToApp = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_next_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(1000L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(enStrings.onboardingTitle2)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `cuj edit pet, invalid form validation, and 5-tab bottom navigation`() {
        val petId = UUID.randomUUID().toString()
        runBlocking {
            settingsRepository.completeOnboarding()
            val now = System.currentTimeMillis()
            petRepository.upsertPet(
                PetProfile(
                    id = petId,
                    name = "Pamuk",
                    species = PetSpecies.RABBIT,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )
            )
            settingsRepository.setActivePetId(petId)
        }

        composeTestRule.setContent {
            PawLifeApp(container = container)
        }
        waitUntilTag("today_screen")

        // Navigate across all 5 bottom tabs
        composeTestRule.onNodeWithTag("nav_tab_health").performClick()
        waitUntilTag("health_placeholder_screen")
        composeTestRule.onNodeWithTag("nav_tab_calendar").performClick()
        waitUntilTag("calendar_placeholder_screen")
        composeTestRule.onNodeWithTag("nav_tab_insights").performClick()
        waitUntilTag("insights_placeholder_screen")
        composeTestRule.onNodeWithTag("nav_tab_profile").performClick()
        waitUntilTag("profile_screen")
        composeTestRule.onNodeWithText("Pamuk").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_today").performClick()
        waitUntilTag("today_screen")

        // Open Add Pet and verify empty name validation blocks save
        composeTestRule.onNodeWithTag("quick_action_add_pet").performClick()
        waitUntilTag("pet_editor_screen")
        composeTestRule.onNodeWithTag("pet_editor_top_save_button").performClick()
        waitUntilText("Please enter your pet's name.")
        composeTestRule.onNodeWithTag("pet_editor_cancel_button").performClick()
        waitUntilTag("today_screen")

        // Edit existing pet Pamuk -> Pamuk II
        composeTestRule.onNodeWithTag("quick_action_edit_pet").performClick()
        waitUntilTag("pet_editor_screen")
        composeTestRule.onNodeWithTag("pet_editor_name_input").performTextReplacement("Pamuk II")
        composeTestRule.onNodeWithTag("pet_editor_top_save_button").performClick()
        waitUntilTag("today_screen")
        waitUntilText("Pamuk II")
        assertEquals("Pamuk II", runBlocking { petRepository.getPetById(petId)?.name })
    }
}
