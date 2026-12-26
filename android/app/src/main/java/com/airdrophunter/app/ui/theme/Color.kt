package com.airdrophunter.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Single source of truth for the Airdrop Hunter v1.1 visual system.
 * Keep legacy AppColors aliases below until each screen is migrated to MaterialTheme.
 */
object AppDesignTokens {
    object Light {
        val Brand = Color(0xFF0A6B5C)
        val BrandPressed = Color(0xFF07584B)
        val BrandSoft = Color(0xFFE1EFEA)
        val Success = Color(0xFF12805C)
        val Warning = Color(0xFFB45309)
        val Danger = Color(0xFFC93A3A)
        val WarningSoft = Color(0xFFFBF0DC)
        val DangerSoft = Color(0xFFFBEAEA)
        val Ink1 = Color(0xFF0F172A)
        val Ink2 = Color(0xFF556173)
        val Ink3 = Color(0xFF8A94A6)
        val Ink4 = Color(0xFFB9C0CC)
        val Background = Color(0xFFF4F5F7)
        val Group = Color(0xFFECEEF1)
        val Surface = Color(0xFFFFFFFF)
        val Glass = Color(0xB8FFFFFF)
        val Line = Color(0x140F172A)
        val Stroke = Color(0x120F172A)
        val Scrim = Color(0x52000000)
    }

    object Dark {
        val Brand = Color(0xFF34B79F)
        val BrandPressed = Color(0xFF2A9A86)
        val BrandSoft = Color(0xFF12332D)
        val Success = Color(0xFF34C98A)
        val Warning = Color(0xFFE8A33D)
        val Danger = Color(0xFFF06A5E)
        val WarningSoft = Color(0xFF33270F)
        val DangerSoft = Color(0xFF3A1D1C)
        val Ink1 = Color(0xFFF2F5F7)
        val Ink2 = Color(0xFFA7B0BC)
        val Ink3 = Color(0xFF7E8896)
        val Ink4 = Color(0xFF48484A)
        val Background = Color(0xFF0B1015)
        val Group = Color(0xFF1A222B)
        val Surface = Color(0xFF141C24)
        val Glass = Color(0xAD141C24)
        val Line = Color(0x1AFFFFFF)
        val Stroke = Color(0x14FFFFFF)
        val Scrim = Color(0x8F000000)
    }

    object Radius {
        const val Sm = 8
        const val Xl = 20
        const val Lg = 16
        const val Md = 12
        const val Full = 999
    }

    object Spacing {
        const val Xs = 4
        const val Sm = 8
        const val Md = 12
        const val Lg = 16
        const val Xl = 20
        const val Xxl = 24
        const val Xxxl = 32
    }

    object Motion {
        const val FastMs = 150
        const val StandardMs = 250
        const val TabMs = 200
        const val PageMs = 320
        const val SheetMs = 380
        const val DialogMs = 240
        const val ExitMs = 260
        const val NumberRollMs = 400
        const val StaggerMs = 40
        const val MaxStaggerItems = 6
        const val PressCardScale = 0.96f
        const val PressButtonScale = 0.94f
    }

    object Control {
        const val ButtonHeight = 50
        const val InputHeight = 52
        const val IconHitTarget = 48
        const val ListRowHeight = 56
        const val TwoLineRowHeight = 64
        const val TabHeight = 60
        const val ChipHeight = 32
    }
}

/** Compatibility aliases: migrate screens to MaterialTheme.colorScheme during page passes. */
object AppColors {
    val Background = AppDesignTokens.Light.Background
    val BackgroundDeep = AppDesignTokens.Light.Background
    val Surface = AppDesignTokens.Light.Surface
    val SurfaceElevated = AppDesignTokens.Light.Surface
    val Primary = AppDesignTokens.Light.Brand
    val PrimaryPressed = AppDesignTokens.Light.BrandPressed
    val AccentBlue = AppDesignTokens.Light.Brand
    val AccentPurple = AppDesignTokens.Light.Brand
    val TextPrimary = AppDesignTokens.Light.Ink1
    val TextSecondary = AppDesignTokens.Light.Ink2
    val TextHelper = AppDesignTokens.Light.Ink3
    val TextDisabled = AppDesignTokens.Light.Ink4
    val Border = AppDesignTokens.Light.Stroke
    val Success = AppDesignTokens.Light.Success
    val SuccessBackground = Color(0xFFE1EFEA)
    val MutedBackground = AppDesignTokens.Light.Group
    val Danger = AppDesignTokens.Light.Danger
    val DangerBackground = AppDesignTokens.Light.DangerSoft
    val NavIndicator = AppDesignTokens.Light.BrandSoft
    val Navigation = AppDesignTokens.Light.Glass
    val TealTint = AppDesignTokens.Light.BrandSoft
    val TealSoft = Color(0xFFCFE5DD)
}
