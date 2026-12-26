package com.airdrophunter.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val T = AppDesignTokens.Light
private val D = AppDesignTokens.Dark

private val AirdropLightColorScheme = lightColorScheme(
    primary = T.Brand,
    onPrimary = Color.White,
    primaryContainer = T.BrandSoft,
    onPrimaryContainer = T.BrandPressed,
    secondary = T.Success,
    onSecondary = Color.White,
    secondaryContainer = T.Group,
    onSecondaryContainer = T.Ink1,
    tertiary = T.BrandPressed,
    onTertiary = Color.White,
    tertiaryContainer = T.WarningSoft,
    onTertiaryContainer = T.Warning,
    error = T.Danger,
    onError = Color.White,
    errorContainer = T.DangerSoft,
    onErrorContainer = T.Danger,
    background = T.Background,
    onBackground = T.Ink1,
    surface = T.Surface,
    onSurface = T.Ink1,
    surfaceVariant = T.Group,
    onSurfaceVariant = T.Ink2,
    surfaceContainerLowest = T.Surface,
    surfaceContainerLow = T.Surface,
    surfaceContainer = T.Group,
    surfaceContainerHigh = T.Group,
    surfaceContainerHighest = T.Group,
    inverseSurface = T.Ink1,
    inverseOnSurface = Color.White,
    inversePrimary = T.BrandSoft,
    outline = T.Stroke,
    outlineVariant = T.Line,
    scrim = T.Scrim
)

private val AirdropDarkColorScheme = darkColorScheme(
    primary = D.Brand,
    onPrimary = Color(0xFF04211B),
    primaryContainer = D.BrandSoft,
    onPrimaryContainer = D.Brand,
    secondary = D.Success,
    onSecondary = Color(0xFF04211B),
    secondaryContainer = D.Group,
    onSecondaryContainer = D.Ink1,
    tertiary = D.Brand,
    onTertiary = Color(0xFF04211B),
    tertiaryContainer = D.WarningSoft,
    onTertiaryContainer = D.Warning,
    error = D.Danger,
    onError = Color(0xFF3D080B),
    errorContainer = D.DangerSoft,
    onErrorContainer = D.Danger,
    background = D.Background,
    onBackground = D.Ink1,
    surface = D.Surface,
    onSurface = D.Ink1,
    surfaceVariant = D.Group,
    onSurfaceVariant = D.Ink2,
    surfaceContainerLowest = D.Background,
    surfaceContainerLow = D.Surface,
    surfaceContainer = D.Group,
    surfaceContainerHigh = D.Group,
    surfaceContainerHighest = D.Group,
    inverseSurface = D.Ink1,
    inverseOnSurface = D.Background,
    inversePrimary = D.BrandPressed,
    outline = D.Stroke,
    outlineVariant = D.Line,
    scrim = D.Scrim
)

/**
 * Explicitly define every Material 3 typography slot used by Compose.
 * Leaving a slot unset silently falls back to Material defaults (for example 45sp
 * display text), which breaks the compact 34/28/22/20/17/15/14/13/12/11sp scale.
 */
private val AirdropTypography = Typography(
    displayLarge = TextStyle(fontSize = 27.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
    displayMedium = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
    displaySmall = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    headlineLarge = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    headlineSmall = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleLarge = TextStyle(fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
)

@Composable
fun AirdropHunterTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (dark) AirdropDarkColorScheme else AirdropLightColorScheme,
        typography = AirdropTypography,
        content = content
    )
}
