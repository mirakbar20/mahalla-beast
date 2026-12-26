package uz.mahalla.beast.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** The only corner radii of the app. */
object MBRadius {
    val tag = 8.dp
    val control = 16.dp
    val card = 20.dp
}

object MBShape {
    val tag = RoundedCornerShape(MBRadius.tag)
    val control = RoundedCornerShape(MBRadius.control)
    val card = RoundedCornerShape(MBRadius.card)
    val pill = CircleShape
}

val MBShapes = Shapes(
    extraSmall = MBShape.tag,
    small = MBShape.tag,
    medium = MBShape.control,
    large = MBShape.card,
    extraLarge = MBShape.card,
)

/** The only gaps of the app. */
object MBSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
    val xxl = 40.dp
}

object MBSize {
    val button = 56.dp
    val touch = 48.dp
    val icon = 24.dp
    val iconSmall = 20.dp
    val progress = 14.dp

    /** Height of the lower edge that makes buttons and badges look raised. */
    val raise = 5.dp
    val border = 2.dp
}

object MBScreen {
    val horizontal = 20.dp
    val bottomBarHeight = 68.dp
    val railWidth = 80.dp

    /** The widest a column of text and cards gets. */
    val readable = 640.dp

    /** The widest a form with a button gets. */
    val form = 480.dp

    /** The widest a grid of cards gets. */
    val cards = 1200.dp
}
