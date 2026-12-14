package com.example.core.di

import android.content.Context
import com.example.data.local.db.PawLifeDatabase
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
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext
    private val database: PawLifeDatabase by lazy { PawLifeDatabase.create(appContext) }
    private val safeMediaStorage: SafeMediaStorage by lazy { SafeMediaStorage(appContext) }

    override val mediaRepository: MediaRepository by lazy {
        LocalMediaRepository(
            localMediaDao = database.localMediaDao(),
            safeMediaStorage = safeMediaStorage
        )
    }

    override val petRepository: PetRepository by lazy {
        LocalPetRepository(
            petDao = database.petDao(),
            mediaRepository = mediaRepository
        )
    }

    override val settingsRepository: SettingsRepository by lazy {
        LocalSettingsRepository(
            settingsDao = database.appSettingsDao(),
            onboardingDao = database.onboardingStateDao()
        )
    }
}
