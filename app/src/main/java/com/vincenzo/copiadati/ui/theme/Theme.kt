package com.vincenzo.copiadati.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Ink,
    secondary = Ink,
    onSecondary = Surface,
    secondaryContainer = SurfaceAlt,
    onSecondaryContainer = Ink,
    tertiary = Ok,
    onTertiary = Surface,
    background = Paper,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = SurfaceAlt,
    onSurfaceVariant = InkSoft,
    surfaceContainerLowest = Surface,
    surfaceContainerLow = Color(0xFFFBFBFC),
    surfaceContainer = SurfaceAlt,
    surfaceContainerHigh = Color(0xFFE7E9EE),
    surfaceContainerHighest = Color(0xFFE0E3E9),
    outline = Hairline,
    outlineVariant = Hairline,
    error = Danger,
    onError = Surface,
    errorContainer = DangerSoft,
    onErrorContainer = Danger,
)

private val DarkColorScheme = darkColorScheme(
    primary = AccentDark,
    onPrimary = OnAccentDark,
    primaryContainer = AccentSoftDark,
    onPrimaryContainer = InkDark,
    secondary = InkDark,
    onSecondary = PaperDark,
    secondaryContainer = SurfaceAltDark,
    onSecondaryContainer = InkDark,
    tertiary = OkDark,
    onTertiary = PaperDark,
    background = PaperDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SurfaceAltDark,
    onSurfaceVariant = InkSoftDark,
    surfaceContainerLowest = Color(0xFF0A0E15),
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceAltDark,
    surfaceContainerHigh = Color(0xFF232B38),
    surfaceContainerHighest = Color(0xFF2A3342),
    outline = HairlineDark,
    outlineVariant = HairlineDark,
    error = DangerDark,
    onError = PaperDark,
    errorContainer = DangerSoftDark,
    onErrorContainer = DangerDark,
)

@Composable
fun CopiaDatiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
