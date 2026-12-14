package com.example

import android.app.Application
import com.example.core.di.DefaultAppContainer

class PawLifeApplication : Application() {
    lateinit var container: DefaultAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        com.example.core.reminders.CareReminders.refresh(this,container.careDatabase)
    }
}
