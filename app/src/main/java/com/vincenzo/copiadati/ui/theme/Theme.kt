package com.vincenzo.copiadati.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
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
    surfaceContainerLow = Color(0xFFFBFAF8),
    surfaceContainer = SurfaceAlt,
    surfaceContainerHigh = Color(0xFFE2DFD5),
    surfaceContainerHighest = Color(0xFFDAD6CB),
    outline = Hairline,
    outlineVariant = Hairline,
    error = Danger,
    onError = Surface,
    errorContainer = DangerSoft,
    onErrorContainer = Danger,
)

/**
 * The pairing amber resolves per theme: light amber on paper, luminous amber
 * on dark surfaces. Exposed through [LocalPairing] since it has no role in
 * the Material color scheme.
 */
val LocalPairing = staticCompositionLocalOf { Pairing }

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
    surfaceContainerLowest = Color(0xFF0B0D11),
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceAltDark,
    surfaceContainerHigh = Color(0xFF262B33),
    surfaceContainerHighest = Color(0xFF2E333C),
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
    CompositionLocalProvider(LocalPairing provides if (darkTheme) PairingDark else Pairing) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            content = content,
        )
    }
}
