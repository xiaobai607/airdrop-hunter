package com.airdrophunter.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Shared design tokens. The app uses a clean white surface, dark readable
 * typography, and a restrained blue primary accent.
 */
object AppDesignTokens {
    object Dark {
        val Brand = Color(0xFF2DD4A7)
        val BrandPressed = Color(0xFF25B98F)
        val BrandSoft = Color(0xFF122B25)
        val Success = Color(0xFF2EBD85)
        val Warning = Color(0xFFF0B90B)
        val Danger = Color(0xFFF6465D)
        val WarningSoft = Color(0xFF2E2708)
        val DangerSoft = Color(0xFF33151C)
        val Ink1 = Color(0xFFEDEFF2)
        val Ink2 = Color(0xFF9AA4B2)
        val Ink3 = Color(0xFF6B7684)
        val Ink4 = Color(0xFF4A545F)
        val Background = Color(0xFF0B0E11)
        val Group = Color(0xFF1C232B)
        val Surface = Color(0xFF14181D)
        val SurfaceHigh = Color(0xFF171C22)
        val Glass = Color(0xF214181D)
        val Line = Color(0xFF232A31)
        val Stroke = Color(0xFF232A31)
        val Scrim = Color(0xB3000000)
    }

    object Light {
        val Brand = Color(0xFF1677FF)
        val BrandPressed = Color(0xFF0958D9)
        val BrandSoft = Color(0xFFEAF2FF)
        val Success = Color(0xFF16A36A)
        val Warning = Color(0xFFD99100)
        val Danger = Color(0xFFD9364F)
        val WarningSoft = Color(0xFFFFF4D6)
        val DangerSoft = Color(0xFFFDECEF)
        val Ink1 = Color(0xFF171C2C)
        val Ink2 = Color(0xFF5D6678)
        val Ink3 = Color(0xFF8791A3)
        val Ink4 = Color(0xFFB7BECA)
        val Background = Color.White
        val Group = Color(0xFFF5F7FB)
        val Surface = Color.White
        val SurfaceHigh = Color(0xFFFAFBFD)
        val Glass = Color(0xF2FFFFFF)
        val Line = Color(0xFFE8ECF3)
        val Stroke = Color(0xFFDDE3ED)
        val Scrim = Color(0x80000000)
    }

    object Radius {
        const val Sm = 8
        const val Md = 10
        const val Lg = 12
        const val Xl = 16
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
        const val PressCardScale = 0.98f
        const val PressButtonScale = 0.97f
    }

    object Control {
        const val ButtonHeight = 48
        const val InputHeight = 44
        const val IconHitTarget = 44
        const val ListRowHeight = 52
        const val TwoLineRowHeight = 60
        const val TabHeight = 58
        const val ChipHeight = 30
    }
}

object AppColors {
    val Background = AppDesignTokens.Light.Background
    val BackgroundDeep = AppDesignTokens.Light.Background
    val Surface = AppDesignTokens.Light.Surface
    val SurfaceElevated = AppDesignTokens.Light.SurfaceHigh
    val Primary = AppDesignTokens.Light.Brand
    val PrimaryPressed = AppDesignTokens.Light.BrandPressed
    val AccentBlue = AppDesignTokens.Light.Brand
    val AccentPurple = Color(0xFF8057D8)
    val TextPrimary = AppDesignTokens.Light.Ink1
    val TextSecondary = AppDesignTokens.Light.Ink2
    val TextHelper = AppDesignTokens.Light.Ink3
    val TextDisabled = AppDesignTokens.Light.Ink4
    val Border = AppDesignTokens.Light.Stroke
    val Success = AppDesignTokens.Light.Success
    val SuccessBackground = Color(0xFFE7F7EF)
    val MutedBackground = AppDesignTokens.Light.Group
    val Danger = AppDesignTokens.Light.Danger
    val DangerBackground = AppDesignTokens.Light.DangerSoft
    val NavIndicator = AppDesignTokens.Light.BrandSoft
    val Navigation = AppDesignTokens.Light.Background
    val TealTint = Color(0xFFE9F7F4)
    val TealSoft = Color(0xFFE9F7F4)
}
