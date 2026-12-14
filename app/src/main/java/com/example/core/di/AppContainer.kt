package com.example.core.di

import android.content.Context
import com.example.data.local.db.PawLifeDatabase
import com.example.data.care.CareRepository
import com.example.data.life.LifeRepository
import com.example.core.cloud.PetBackup
import com.example.core.cloud.PawCloud
import com.example.core.reminders.CareReminders
import com.example.data.local.media.SafeMediaStorage
import com.example.data.repository.LocalMediaRepository
import com.example.data.repository.LocalPetRepository
import com.example.data.repository.LocalSettingsRepository
import com.example.domain.repository.MediaRepository
import com.example.domain.repository.PetRepository
import com.example.domain.repository.SettingsRepository

interface AppContainer {
    val petRepository: PetRepository
    val settingsRepository: SettingsRepository
    val mediaRepository: MediaRepository
    val careRepository: CareRepository? get() = null
    val lifeRepository: LifeRepository? get() = null
    val petBackup: PetBackup? get() = null
    val pawCloud: PawCloud? get() = null
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext
    val careDatabase: PawLifeDatabase by lazy { PawLifeDatabase.create(appContext) }
    private val safeMediaStorage: SafeMediaStorage by lazy { SafeMediaStorage(appContext) }

    override val petBackup: PetBackup by lazy { PetBackup(appContext,careDatabase) }
    override val pawCloud: PawCloud by lazy { PawCloud() }
    override val lifeRepository: LifeRepository by lazy { LifeRepository(careDatabase) }
    override val careRepository: CareRepository by lazy { CareRepository(careDatabase,mediaRepository) { CareReminders.refresh(appContext,careDatabase) } }

    override val mediaRepository: MediaRepository by lazy {
        LocalMediaRepository(
            localMediaDao = careDatabase.localMediaDao(),
            safeMediaStorage = safeMediaStorage
        )
    }

    override val petRepository: PetRepository by lazy {
        LocalPetRepository(
            petDao = careDatabase.petDao(),
            mediaRepository = mediaRepository,
            onChanged = { CareReminders.refresh(appContext,careDatabase) }
        )
    }

    override val settingsRepository: SettingsRepository by lazy {
        LocalSettingsRepository(
            settingsDao = careDatabase.appSettingsDao(),
            onboardingDao = careDatabase.onboardingStateDao()
        )
    }
}
