package com.example.ui.screens.health

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.core.i18n.LocalAppStrings
import com.example.ui.components.PhaseTwoModulePlaceholderScreen

@Composable
fun HealthScreen(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    PhaseTwoModulePlaceholderScreen(
        icon = Icons.Outlined.MedicalServices,
        title = strings.healthEmptyTitle,
        body = strings.healthEmptyBody,
        badgeText = strings.phase2Badge,
        modifier = modifier,
        testTag = "health_placeholder_screen"
    )
}
