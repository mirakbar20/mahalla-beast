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

/** Small pictures of things. Rendered for this app from real materials; the moon and the tree are photographs. */
enum class MBIllustration(@DrawableRes internal val res: Int) {
    HOUSE(R.drawable.illo_house),
    TREE(R.drawable.illo_tree),
    CLIPBOARD(R.drawable.illo_clipboard),
    EGG(R.drawable.illo_egg),
    TROPHY(R.drawable.illo_trophy),
    SEEDLING(R.drawable.illo_seedling),
    CALENDAR(R.drawable.illo_calendar),
    MEDAL_GOLD(R.drawable.illo_medal1),
    MEDAL_SILVER(R.drawable.illo_medal2),
    MEDAL_BRONZE(R.drawable.illo_medal3),
    SCROLL(R.drawable.illo_scroll),
    LANTERN_OFF(R.drawable.illo_lantern_off),
    COIN(R.drawable.illo_coin),
    GEM(R.drawable.illo_gem),
    GIFT(R.drawable.illo_gift),
    STAR(R.drawable.illo_star),
    MAIL(R.drawable.illo_mail),
    SCARF(R.drawable.illo_scarf),
    CROWN(R.drawable.illo_crown),
    EARRING(R.drawable.illo_earring),
    SPARKLES(R.drawable.illo_sparkles),
    FIREFLIES(R.drawable.illo_fireflies),
    LANTERN(R.drawable.illo_lantern),
    MOON(R.drawable.illo_moon),
    AURA_SAND(R.drawable.illo_aura_sand),
    AURA_EMERALD(R.drawable.illo_aura_emerald),
    AURA_SKY(R.drawable.illo_aura_sky),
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
