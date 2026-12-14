package com.example

import android.os.Bundle
import android.content.Intent
import androidx.compose.runtime.mutableStateOf
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.PawLifeApp

class MainActivity : ComponentActivity() {
    private val requestedPet=mutableStateOf<String?>(null)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedPet.value=intent.getStringExtra("carePetId")
    }
    override fun onResume() {
        super.onResume()
        val app=application as PawLifeApplication
        com.example.core.reminders.CareReminders.refresh(app,app.container.careDatabase)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedPet.value=intent.getStringExtra("carePetId")
        val container = (application as PawLifeApplication).container
        setContent {
            PawLifeApp(container = container, requestedPetId=requestedPet.value, onRequestConsumed={requestedPet.value=null})
        }
    }
}
