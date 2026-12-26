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
    primaryContainer = Color(0xFFD9EEEA),
    onPrimaryContainer = Color(0xFF0A4F4D),
    secondary = Color(0xFFB9543B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7D7CE),
    onSecondaryContainer = Color(0xFF45180D),
    tertiary = Color(0xFF9A6B14),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8E6BF),
    onTertiaryContainer = Color(0xFF33240A),
    background = Color(0xFFF5F8F5),
    onBackground = Color(0xFF15211C),
    surface = Color(0xFFF5F8F5),
    onSurface = Color(0xFF15211C),
    surfaceVariant = Color(0xFFE7EEE9),
    onSurfaceVariant = Color(0xFF56645D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEEF3EF),
    surfaceContainerHigh = Color(0xFFE7EEE9),
    surfaceContainerHighest = Color(0xFFE1EAE4),
    outline = Color(0xFFC3D0C8),
    outlineVariant = Color(0xFFDFE7E1),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF15211C),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF63D2C4),
    onPrimary = Color(0xFF00312E),
    primaryContainer = Color(0xFF1B3F3B),
    onPrimaryContainer = Color(0xFFB9F1E9),
    secondary = Color(0xFFFF9A7D),
    onSecondary = Color(0xFF4A150A),
    secondaryContainer = Color(0xFF4B2118),
    onSecondaryContainer = Color(0xFFFFDAD0),
    tertiary = Color(0xFFF2C14E),
    onTertiary = Color(0xFF3B2C05),
    tertiaryContainer = Color(0xFF41320F),
    onTertiaryContainer = Color(0xFFFBE4A6),
    background = Color(0xFF0F1714),
    onBackground = Color(0xFFEFF4F0),
    surface = Color(0xFF0F1714),
    onSurface = Color(0xFFEFF4F0),
    surfaceVariant = Color(0xFF223029),
    onSurfaceVariant = Color(0xFFA5B5AC),
    surfaceContainerLowest = Color(0xFF18231E),
    surfaceContainerLow = Color(0xFF18231E),
    surfaceContainer = Color(0xFF1D2A24),
    surfaceContainerHigh = Color(0xFF223029),
    surfaceContainerHighest = Color(0xFF2A3831),
    outline = Color(0xFF3D4F46),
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
