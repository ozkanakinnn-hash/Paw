package com.example.ui.screens.insights

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.core.i18n.LocalAppStrings
import com.example.ui.components.PhaseTwoModulePlaceholderScreen

@Composable
fun InsightsScreen(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    PhaseTwoModulePlaceholderScreen(
        icon = Icons.Outlined.Insights,
        title = strings.insightsEmptyTitle,
        body = strings.insightsEmptyBody,
        badgeText = strings.phase2Badge,
        modifier = modifier,
        testTag = "insights_placeholder_screen"
    )
}
