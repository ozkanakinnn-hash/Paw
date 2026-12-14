package com.example

import android.app.Application
import com.example.core.di.DefaultAppContainer

class PawLifeApplication : Application() {
    lateinit var container: DefaultAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        cacheDir.listFiles()?.filter { it.isFile && it.name.startsWith("paw-preview-") && it.name.endsWith(".pdf") }?.forEach { it.delete() }
        container = DefaultAppContainer(this)
        com.example.core.reminders.CareReminders.refresh(this,container.careDatabase)
    }
}
