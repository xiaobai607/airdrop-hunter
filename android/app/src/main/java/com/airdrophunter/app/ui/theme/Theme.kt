package com.airdrophunter.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val D = AppDesignTokens.Dark

private val DropPilotColorScheme = darkColorScheme(
    primary = D.Brand,
    onPrimary = Color(0xFF06231B),
    primaryContainer = D.BrandSoft,
    onPrimaryContainer = D.Brand,
    secondary = D.Success,
    onSecondary = Color(0xFF06231B),
    secondaryContainer = D.Group,
    onSecondaryContainer = D.Ink1,
    tertiary = D.Warning,
    onTertiary = Color(0xFF2E2708),
    tertiaryContainer = D.WarningSoft,
    onTertiaryContainer = D.Warning,
    error = D.Danger,
    onError = Color(0xFF2B0A10),
    errorContainer = D.DangerSoft,
    onErrorContainer = D.Danger,
    background = D.Background,
    onBackground = D.Ink1,
    surface = D.Surface,
    onSurface = D.Ink1,
    surfaceVariant = D.Group,
    onSurfaceVariant = D.Ink2,
    surfaceContainerLowest = D.Background,
    surfaceContainerLow = Color(0xFF11161B),
    surfaceContainer = D.Surface,
    surfaceContainerHigh = D.SurfaceHigh,
    surfaceContainerHighest = D.Group,
    inverseSurface = D.Ink1,
    inverseOnSurface = D.Background,
    inversePrimary = D.BrandPressed,
    outline = Color(0xFF2A333C),
    outlineVariant = D.Line,
    scrim = D.Scrim
)

/**
 * One type scale for the whole app: wordmark 17 SemiBold, section 14 SemiBold,
 * row title 13, body 13, caption 12, label 11. No page-size titles.
 * Weights are limited to Normal / Medium / SemiBold.
 */
private val DropPilotTypography = Typography(
    displayLarge = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    displayMedium = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    displaySmall = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    headlineLarge = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    headlineSmall = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleLarge = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleSmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    bodyLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
)

/** Forced dark brand theme: the app never falls back to a light surface. */
@Composable
fun AirdropHunterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DropPilotColorScheme,
        typography = DropPilotTypography,
        content = content
    )
}
