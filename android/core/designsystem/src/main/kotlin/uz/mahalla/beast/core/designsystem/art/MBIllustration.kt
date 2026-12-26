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
    PAWS(R.drawable.illo_paws),
    TROPHY(R.drawable.illo_trophy),
    SMILE(R.drawable.illo_smile),
    HANDSHAKE(R.drawable.illo_handshake),
    SEEDLING(R.drawable.illo_seedling),
    SNEAKER(R.drawable.illo_sneaker),
    BOOKS(R.drawable.illo_books),
    PALETTE(R.drawable.illo_palette),
    CALENDAR(R.drawable.illo_calendar),
    BAGS(R.drawable.illo_bags),
    MEDAL_GOLD(R.drawable.illo_medal1),
    MEDAL_SILVER(R.drawable.illo_medal2),
    MEDAL_BRONZE(R.drawable.illo_medal3),
    INVITE(R.drawable.illo_invite),
    BALLOT(R.drawable.illo_ballot),
    DIARY(R.drawable.illo_diary),
    CLOUD(R.drawable.illo_cloud),
    HEART(R.drawable.illo_heart),
    LIGHTNING(R.drawable.illo_lightning),
    COIN(R.drawable.illo_coin),
    GEM(R.drawable.illo_gem),
    GIFT(R.drawable.illo_gift),
    STAR(R.drawable.illo_star),
    MAIL(R.drawable.illo_mail),
    LOCK(R.drawable.illo_lock),
    SCARF(R.drawable.illo_scarf),
    CROWN(R.drawable.illo_crown),
    SPARKLES(R.drawable.illo_sparkles),
    LANTERN(R.drawable.illo_lantern),
    FLAME(R.drawable.illo_flame),
    MOON(R.drawable.illo_moon),
    GLOBE(R.drawable.illo_globe),
    CITY(R.drawable.illo_city),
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
