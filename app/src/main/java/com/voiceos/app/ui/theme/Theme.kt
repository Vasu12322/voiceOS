package com.voiceos.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VoiceOSDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = NavyBackground,
    primaryContainer = NavySurfaceVariant,
    onPrimaryContainer = CyanGlow,
    secondary = ElectricBlue,
    onSecondary = TextPrimary,
    secondaryContainer = NavySurfaceVariant,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanGlow,
    background = NavyBackground,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    error = ErrorRose,
    onError = TextPrimary
)

@Composable
fun VoiceOSTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VoiceOSDarkColorScheme,
        typography = VoiceOSTypography,
        content = content
    )
}
