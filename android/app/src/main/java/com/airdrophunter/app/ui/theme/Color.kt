package com.airdrophunter.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * DropPilot design system — dark trading-terminal theme (single brand theme).
 * Background #0B0E11, surface #14181D, hairline #232A31,
 * text #EDEFF2 / #9AA4B2 / #6B7684, accent mint #2DD4A7 used sparingly.
 * Light and Dark objects hold the same palette so legacy references can
 * never fall back to a white theme.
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

    /** Compatibility alias: the brand theme is dark-only. */
    object Light {
        val Brand = Dark.Brand
        val BrandPressed = Dark.BrandPressed
        val BrandSoft = Dark.BrandSoft
        val Success = Dark.Success
        val Warning = Dark.Warning
        val Danger = Dark.Danger
        val WarningSoft = Dark.WarningSoft
        val DangerSoft = Dark.DangerSoft
        val Ink1 = Dark.Ink1
        val Ink2 = Dark.Ink2
        val Ink3 = Dark.Ink3
        val Ink4 = Dark.Ink4
        val Background = Dark.Background
        val Group = Dark.Group
        val Surface = Dark.Surface
        val SurfaceHigh = Dark.SurfaceHigh
        val Glass = Dark.Glass
        val Line = Dark.Line
        val Stroke = Dark.Stroke
        val Scrim = Dark.Scrim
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
    val Background = AppDesignTokens.Dark.Background
    val BackgroundDeep = AppDesignTokens.Dark.Background
    val Surface = AppDesignTokens.Dark.Surface
    val SurfaceElevated = AppDesignTokens.Dark.SurfaceHigh
    val Primary = AppDesignTokens.Dark.Brand
    val PrimaryPressed = AppDesignTokens.Dark.BrandPressed
    val AccentBlue = AppDesignTokens.Dark.Brand
    val AccentPurple = AppDesignTokens.Dark.Brand
    val TextPrimary = AppDesignTokens.Dark.Ink1
    val TextSecondary = AppDesignTokens.Dark.Ink2
    val TextHelper = AppDesignTokens.Dark.Ink3
    val TextDisabled = AppDesignTokens.Dark.Ink4
    val Border = AppDesignTokens.Dark.Stroke
    val Success = AppDesignTokens.Dark.Success
    val SuccessBackground = AppDesignTokens.Dark.BrandSoft
    val MutedBackground = AppDesignTokens.Dark.Group
    val Danger = AppDesignTokens.Dark.Danger
    val DangerBackground = AppDesignTokens.Dark.DangerSoft
    val NavIndicator = AppDesignTokens.Dark.BrandSoft
    val Navigation = AppDesignTokens.Dark.Background
    val TealTint = AppDesignTokens.Dark.BrandSoft
    val TealSoft = AppDesignTokens.Dark.BrandSoft
}
