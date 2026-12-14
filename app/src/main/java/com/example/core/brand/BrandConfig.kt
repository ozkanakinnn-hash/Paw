package com.example.core.brand

import androidx.annotation.DrawableRes
import com.example.R

/**
 * Centralized brand identity configuration.
 * Changing brandName or logoRes updates brand presentation across Splash, TopBar, Onboarding, and About.
 */
object BrandConfig {
    const val brandName: String = "PawLife"
    const val appVersionName: String = "1.0.0"
    const val appPhaseLabel: String = "Phase 1"
    @DrawableRes val logoRes: Int = R.drawable.ic_pawlife_logo
}
