package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object PawLifeTokens {
    // Spacing Scale (8dp grid + fine 4dp / 12dp steps)
    val SpaceXXS = 4.dp
    val SpaceXS = 8.dp
    val SpaceSM = 12.dp
    val SpaceMD = 16.dp
    val SpaceLG = 20.dp
    val SpaceXL = 24.dp
    val SpaceXXL = 32.dp

    // Corner Radii (16dp - 24dp card system)
    val RadiusSmall = 12.dp
    val RadiusCard = 20.dp
    val RadiusCardLarge = 24.dp
    val RadiusButton = 16.dp
    val RadiusPill = 999.dp

    // Touch & Sizing
    val MinTouchTarget = 48.dp
    val MaxContentWidth = 600.dp
    val CardElevationSubtle = 0.dp
}

val PawLifeShapes = Shapes(
    small = RoundedCornerShape(PawLifeTokens.RadiusSmall),
    medium = RoundedCornerShape(PawLifeTokens.RadiusButton),
    large = RoundedCornerShape(PawLifeTokens.RadiusCard),
    extraLarge = RoundedCornerShape(PawLifeTokens.RadiusCardLarge)
)
