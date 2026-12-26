package uz.mahalla.beast.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFFD2450E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFF1D6),
    onPrimaryContainer = Color(0xFF7A2A05),
    secondary = Color(0xFF0A7F77),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3F5F0),
    onSecondaryContainer = Color(0xFF00433E),
    tertiary = Color(0xFF8A5A00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE9B0),
    onTertiaryContainer = Color(0xFF4A2F00),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF25313A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF25313A),
    surfaceVariant = Color(0xFFEEF2F5),
    onSurfaceVariant = Color(0xFF5C6A73),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF5F8FA),
    surfaceContainerHigh = Color(0xFFEEF2F5),
    surfaceContainerHighest = Color(0xFFE6ECF0),
    outline = Color(0xFFC6D1D8),
    outlineVariant = Color(0xFFE3E9ED),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE1DE),
    onErrorContainer = Color(0xFF5F1210),
    scrim = Color(0xFF25313A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8A4F),
    onPrimary = Color(0xFF3A1200),
    primaryContainer = Color(0xFF43301A),
    onPrimaryContainer = Color(0xFFFFD9A0),
    secondary = Color(0xFF4FD6C9),
    onSecondary = Color(0xFF00322E),
    secondaryContainer = Color(0xFF134541),
    onSecondaryContainer = Color(0xFFB5F3EC),
    tertiary = Color(0xFFFFC93D),
    onTertiary = Color(0xFF3D2B00),
    tertiaryContainer = Color(0xFF4A3808),
    onTertiaryContainer = Color(0xFFFFE7A3),
    background = Color(0xFF121E26),
    onBackground = Color(0xFFF1F6F9),
    surface = Color(0xFF121E26),
    onSurface = Color(0xFFF1F6F9),
    surfaceVariant = Color(0xFF22323D),
    onSurfaceVariant = Color(0xFFA5B7C2),
    surfaceContainerLowest = Color(0xFF182833),
    surfaceContainerLow = Color(0xFF182833),
    surfaceContainer = Color(0xFF1C2D38),
    surfaceContainerHigh = Color(0xFF22323D),
    surfaceContainerHighest = Color(0xFF2D404D),
    outline = Color(0xFF466072),
    outlineVariant = Color(0xFF2D404D),
    error = Color(0xFFFF9A90),
    onError = Color(0xFF5F0B08),
    errorContainer = Color(0xFF7A1F1A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

@Composable
fun MahallaBeastTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(
        LocalMBExtendedColors provides extended,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = MBTypography,
            shapes = MBShapes,
            content = content,
        )
    }
}

object MBTheme {
    val extended: MBExtendedColors
        @Composable get() = LocalMBExtendedColors.current

    val reduceMotion: Boolean
        @Composable get() = LocalReduceMotion.current

    val colorScheme: ColorScheme
        @Composable get() = MaterialTheme.colorScheme
}
