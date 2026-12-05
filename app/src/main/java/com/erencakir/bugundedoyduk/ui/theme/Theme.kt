package com.erencakir.bugundedoyduk.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracotta,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = OliveSecondary,
    onSecondary = OnOlive,
    secondaryContainer = OliveContainer,
    onSecondaryContainer = OnOliveContainer,
    tertiary = HoneyTertiary,
    onTertiary = OnHoney,
    tertiaryContainer = HoneyContainer,
    onTertiaryContainer = OnHoneyContainer,
    background = WarmCreamBackground,
    onBackground = OnWarmSurface,
    surface = WarmSurface,
    onSurface = OnWarmSurface,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = OnWarmSurfaceVariant
)

private val DarkColors = darkColorScheme(
    primary = DarkTerracotta,
    onPrimary = OnTerracottaContainer,
    primaryContainer = TerracottaPrimary,
    onPrimaryContainer = OnTerracotta,
    secondary = DarkOlive,
    onSecondary = OnOliveContainer,
    secondaryContainer = OliveSecondary,
    onSecondaryContainer = OnOlive,
    tertiary = DarkHoney,
    onTertiary = OnHoneyContainer,
    background = DarkBackground,
    onBackground = OnDarkSurface,
    surface = DarkSurface,
    onSurface = OnDarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = OnDarkSurface
)

@Composable
fun BugundeDoydukTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
