package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ConsoleColors(
    val displayRecessed: Color,
    val cardBorder: Color,
    val subtleDivider: Color,
    val statusFound: Color,
    val statusFoundContainer: Color,
    val statusWarning: Color,
    val statusWarningContainer: Color,
    val statusError: Color,
    val statusErrorContainer: Color,
    val accentCyan: Color,
    val canvasGlowStart: Color,
    val canvasGlowEnd: Color
)

private val DarkConsoleColors = ConsoleColors(
    displayRecessed = ObsidianDisplayRecessed,
    cardBorder = ObsidianOutline,
    subtleDivider = ObsidianOutlineSubtle,
    statusFound = LedEmeraldDark,
    statusFoundContainer = LedEmeraldDarkContainer,
    statusWarning = LedAmberDark,
    statusWarningContainer = LedAmberDarkContainer,
    statusError = LedRoseDark,
    statusErrorContainer = LedRoseDarkContainer,
    accentCyan = LedCyanDark,
    canvasGlowStart = Color(0xFF121B2E),
    canvasGlowEnd = ObsidianCanvas
)

private val LightConsoleColors = ConsoleColors(
    displayRecessed = AluminumDisplayRecessed,
    cardBorder = AluminumOutline,
    subtleDivider = AluminumOutlineSubtle,
    statusFound = LedEmeraldLight,
    statusFoundContainer = LedEmeraldLightContainer,
    statusWarning = LedAmberLight,
    statusWarningContainer = LedAmberLightContainer,
    statusError = LedRoseLight,
    statusErrorContainer = LedRoseLightContainer,
    accentCyan = LedCyanLight,
    canvasGlowStart = Color(0xFFE3ECFA),
    canvasGlowEnd = AluminumCanvas
)

private val DarkColorScheme = darkColorScheme(
    primary = SignalCobaltDark,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = SignalCobaltDarkContainer,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = LedCyanDark,
    onSecondary = Color(0xFF002026),
    secondaryContainer = Color(0xFF0C2B36),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = LedEmeraldDark,
    onTertiary = Color(0xFF002116),
    background = ObsidianCanvas,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceRaised,
    onSurfaceVariant = ObsidianOnSurfaceMuted,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = LedRoseDark,
    onError = Color(0xFFFFFFFF),
    errorContainer = LedRoseDarkContainer,
    onErrorContainer = Color(0xFFFFE4E6)
)

private val LightColorScheme = lightColorScheme(
    primary = SignalCobaltLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = SignalCobaltLightContainer,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LedCyanLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = LedEmeraldLight,
    onTertiary = Color(0xFFFFFFFF),
    background = AluminumCanvas,
    onBackground = AluminumOnSurface,
    surface = AluminumSurface,
    onSurface = AluminumOnSurface,
    surfaceVariant = AluminumSurfaceRaised,
    onSurfaceVariant = AluminumOnSurfaceMuted,
    outline = AluminumOutline,
    outlineVariant = AluminumOutlineSubtle,
    error = LedRoseLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = LedRoseLightContainer,
    onErrorContainer = Color(0xFF881337)
)

private val ConsoleShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalConsoleColors = staticCompositionLocalOf { DarkConsoleColors }

object ConsoleTheme {
    val colors: ConsoleColors
        @Composable
        get() = LocalConsoleColors.current
}

@Composable
fun KorgSetReaderTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val consoleColors = if (darkTheme) DarkConsoleColors else LightConsoleColors

    CompositionLocalProvider(LocalConsoleColors provides consoleColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ConsoleShapes,
            content = content
        )
    }
}
