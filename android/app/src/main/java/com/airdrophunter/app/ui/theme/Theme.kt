package com.airdrophunter.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val L = AppDesignTokens.Light

private val DropPilotColorScheme = lightColorScheme(
    primary = L.Brand,
    onPrimary = Color.White,
    primaryContainer = L.BrandSoft,
    onPrimaryContainer = L.Brand,
    secondary = L.Success,
    onSecondary = Color.White,
    secondaryContainer = L.Group,
    onSecondaryContainer = L.Ink1,
    tertiary = L.Warning,
    onTertiary = Color.White,
    tertiaryContainer = L.WarningSoft,
    onTertiaryContainer = L.Ink1,
    error = L.Danger,
    onError = Color.White,
    errorContainer = L.DangerSoft,
    onErrorContainer = L.Danger,
    background = L.Background,
    onBackground = L.Ink1,
    surface = L.Surface,
    onSurface = L.Ink1,
    surfaceVariant = L.Group,
    onSurfaceVariant = L.Ink2,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = L.Surface,
    surfaceContainer = L.Surface,
    surfaceContainerHigh = L.SurfaceHigh,
    surfaceContainerHighest = L.Group,
    inverseSurface = L.Ink1,
    inverseOnSurface = Color.White,
    inversePrimary = L.BrandPressed,
    outline = L.Stroke,
    outlineVariant = L.Line,
    scrim = L.Scrim
)

/**
 * Consistent typography for the full app: clear page titles, compact section
 * headings, readable body copy, and restrained supporting labels.
 */
private val DropPilotTypography = Typography(
    displayLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    displayMedium = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    displaySmall = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    headlineLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    headlineSmall = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    titleSmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    bodyLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
)

@Composable
fun AirdropHunterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DropPilotColorScheme,
        typography = DropPilotTypography,
        content = content
    )
}
