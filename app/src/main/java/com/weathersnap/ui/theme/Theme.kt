package com.weathersnap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = OliveYellow,
    onPrimary = TextOnPrimary,
    primaryContainer = OliveYellowDark,
    onPrimaryContainer = TextPrimary,
    secondary = OliveYellowMuted,
    onSecondary = TextOnPrimary,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    outlineVariant = CardBorderLight,
    error = ErrorRed,
    onError = TextPrimary
)

@Composable
fun WeatherSnapTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = WeatherSnapTypography,
        content = content
    )
}
