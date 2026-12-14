package com.example.ui.screens.calendar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.core.i18n.LocalAppStrings
import com.example.ui.components.PhaseTwoModulePlaceholderScreen

@Composable
fun CalendarScreen(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    PhaseTwoModulePlaceholderScreen(
        icon = Icons.Outlined.CalendarMonth,
        title = strings.calendarEmptyTitle,
        body = strings.calendarEmptyBody,
        badgeText = strings.phase2Badge,
        modifier = modifier,
        testTag = "calendar_placeholder_screen"
    )
}
