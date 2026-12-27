package uz.mahalla.beast.core.designsystem.art

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.R

/** Small 3D pictures (Microsoft Fluent Emoji, MIT; see docs/THIRD_PARTY.md). */
enum class MBIllustration(@DrawableRes internal val res: Int) {
    HOUSE(R.drawable.illo_house),
    TREE(R.drawable.illo_tree),
    CLIPBOARD(R.drawable.illo_clipboard),
    FOX(R.drawable.illo_fox),
    TROPHY(R.drawable.illo_trophy),
    SEEDLING(R.drawable.illo_seedling),
    PALETTE(R.drawable.illo_palette),
    CALENDAR(R.drawable.illo_calendar),
    MEDAL_GOLD(R.drawable.illo_medal1),
    MEDAL_SILVER(R.drawable.illo_medal2),
    MEDAL_BRONZE(R.drawable.illo_medal3),
    DIARY(R.drawable.illo_diary),
    CLOUD(R.drawable.illo_cloud),
    COIN(R.drawable.illo_coin),
    GEM(R.drawable.illo_gem),
    GIFT(R.drawable.illo_gift),
    STAR(R.drawable.illo_star),
    MAIL(R.drawable.illo_mail),
    SCARF(R.drawable.illo_scarf),
    CROWN(R.drawable.illo_crown),
    SPARKLES(R.drawable.illo_sparkles),
    LANTERN(R.drawable.illo_lantern),
    FLAME(R.drawable.illo_flame),
    MOON(R.drawable.illo_moon),
}

@Composable
fun MBPicture(
    illustration: MBIllustration,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(illustration.res),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
    )
}
