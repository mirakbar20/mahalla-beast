package uz.mahalla.beast.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/** The app has one look, a lit stage in the dark, whatever theme the phone uses. White is what can be tapped. */
private val Colors = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF140C38),
    primaryContainer = Color(0xFF3A2C82),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFFF7AC6),
    onSecondary = Color(0xFF3A0628),
    secondaryContainer = Color(0xFF14463B),
    onSecondaryContainer = Color(0xFFC9F7E4),
    tertiary = Color(0xFFA996FF),
    onTertiary = Color(0xFF140C38),
    tertiaryContainer = Color(0xFF2E2460),
    onTertiaryContainer = Color(0xFFECE8FF),
    background = Ground,
    onBackground = Color(0xFFFFFFFF),
    surface = Ground,
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF241B4C),
    onSurfaceVariant = Color(0xFFCFC6FF),
    surfaceContainerLowest = Color(0xFF120D2A),
    surfaceContainerLow = Color(0xFF1B1438),
    surfaceContainer = Color(0xFF1F1742),
    surfaceContainerHigh = Color(0xFF261D4F),
    surfaceContainerHighest = Color(0xFF30265F),
    outline = Color(0xFF7D71B8),
    outlineVariant = Color(0x1FFFFFFF),
    error = Color(0xFFFF9FAE),
    onError = Color(0xFF4A0614),
    errorContainer = Color(0xFF5C1833),
    onErrorContainer = Color(0xFFFFDFE4),
    scrim = Color(0xFF000000),
)

@Composable
fun MahallaBeastTheme(reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        MaterialTheme(colorScheme = Colors, typography = MBTypography, shapes = MBShapes, content = content)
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
