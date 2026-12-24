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
    primary = Color(0xFF0E6F6C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEDEA),
    onPrimaryContainer = Color(0xFF043B3A),
    secondary = Color(0xFFB9543B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7D7CE),
    onSecondaryContainer = Color(0xFF45180D),
    tertiary = Color(0xFF9A6B14),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8E6BF),
    onTertiaryContainer = Color(0xFF33240A),
    background = Color(0xFFF5EFE3),
    onBackground = Color(0xFF1C1B18),
    surface = Color(0xFFFAF6EC),
    onSurface = Color(0xFF1C1B18),
    surfaceVariant = Color(0xFFEDE5D6),
    onSurfaceVariant = Color(0xFF5E584D),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = Color(0xFFFAF5EA),
    surfaceContainer = Color(0xFFF4EEE1),
    surfaceContainerHigh = Color(0xFFEFE7D8),
    surfaceContainerHighest = Color(0xFFE9E0D0),
    outline = Color(0xFFD5C9B5),
    outlineVariant = Color(0xFFE4DAC8),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF1C1B18),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF63D2C4),
    onPrimary = Color(0xFF00312E),
    primaryContainer = Color(0xFF16413D),
    onPrimaryContainer = Color(0xFFB9F1E9),
    secondary = Color(0xFFFF9A7D),
    onSecondary = Color(0xFF4A150A),
    secondaryContainer = Color(0xFF4B2118),
    onSecondaryContainer = Color(0xFFFFDAD0),
    tertiary = Color(0xFFF2C14E),
    onTertiary = Color(0xFF3B2C05),
    tertiaryContainer = Color(0xFF41320F),
    onTertiaryContainer = Color(0xFFFBE4A6),
    background = Color(0xFF0E1512),
    onBackground = Color(0xFFF2EDE2),
    surface = Color(0xFF131C18),
    onSurface = Color(0xFFF2EDE2),
    surfaceVariant = Color(0xFF223029),
    onSurfaceVariant = Color(0xFFB6C1B9),
    surfaceContainerLowest = Color(0xFF0A100D),
    surfaceContainerLow = Color(0xFF131C18),
    surfaceContainer = Color(0xFF17231E),
    surfaceContainerHigh = Color(0xFF1D2B25),
    surfaceContainerHighest = Color(0xFF24352E),
    outline = Color(0xFF394A41),
    outlineVariant = Color(0xFF2A3831),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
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
