package uz.mahalla.beast.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import uz.mahalla.beast.core.designsystem.R

private val Inter = FontFamily(
    Font(R.font.inter_medium, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_display, FontWeight.ExtraBold),
)

/** Large text is set tighter, as Inter asks for. Digits have one width, so that a growing number does not jump. */
private fun style(weight: FontWeight, size: Int, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.em,
    fontFeatureSettings = "tnum",
)

val MBTypography = Typography(
    displayLarge = style(FontWeight.ExtraBold, size = 68, line = 72, spacing = -0.045),
    displayMedium = style(FontWeight.ExtraBold, size = 40, line = 46, spacing = -0.035),
    displaySmall = style(FontWeight.Bold, size = 28, line = 34, spacing = -0.025),
    headlineLarge = style(FontWeight.Bold, size = 26, line = 32, spacing = -0.02),
    headlineMedium = style(FontWeight.Bold, size = 22, line = 28, spacing = -0.02),
    headlineSmall = style(FontWeight.Bold, size = 19, line = 25, spacing = -0.015),
    titleLarge = style(FontWeight.SemiBold, size = 18, line = 24, spacing = -0.01),
    titleMedium = style(FontWeight.SemiBold, size = 16, line = 22, spacing = -0.005),
    titleSmall = style(FontWeight.SemiBold, size = 14, line = 20),
    bodyLarge = style(FontWeight.Medium, size = 16, line = 24),
    bodyMedium = style(FontWeight.Medium, size = 14, line = 20),
    bodySmall = style(FontWeight.Medium, size = 13, line = 18),
    labelLarge = style(FontWeight.SemiBold, size = 15, line = 20),
    labelMedium = style(FontWeight.Medium, size = 13, line = 18),
    labelSmall = style(FontWeight.SemiBold, size = 11, line = 14),
)
