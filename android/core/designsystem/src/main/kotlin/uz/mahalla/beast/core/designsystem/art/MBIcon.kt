package uz.mahalla.beast.core.designsystem.art

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.R
import uz.mahalla.beast.core.designsystem.theme.MBShape
import uz.mahalla.beast.core.designsystem.theme.MBSize
import uz.mahalla.beast.core.designsystem.theme.MBTheme

/** Line icons of one family (Phosphor, MIT; see docs/THIRD_PARTY.md). */
enum class MBIcon(@DrawableRes internal val res: Int) {
    MAP_PIN(R.drawable.ic_map_pin),
    CALENDAR(R.drawable.ic_calendar),
    BAG(R.drawable.ic_bag),
    HOME(R.drawable.ic_home),
    HOME_FILLED(R.drawable.ic_home_filled),
    TASKS(R.drawable.ic_tasks),
    TASKS_FILLED(R.drawable.ic_tasks_filled),
    BEAST(R.drawable.ic_beast),
    BEAST_FILLED(R.drawable.ic_beast_filled),
    RANKING(R.drawable.ic_ranking),
    RANKING_FILLED(R.drawable.ic_ranking_filled),
    PROFILE(R.drawable.ic_profile),
    PROFILE_FILLED(R.drawable.ic_profile_filled),
    BACK(R.drawable.ic_back),
    REFRESH(R.drawable.ic_refresh),
    CHECK_CIRCLE(R.drawable.ic_check_circle),
    CHEVRON(R.drawable.ic_chevron),
    CLOCK(R.drawable.ic_clock),
    MAIL(R.drawable.ic_mail),
    LOCK(R.drawable.ic_lock),
    PERSON(R.drawable.ic_person),
    SEARCH(R.drawable.ic_search),
    EYE(R.drawable.ic_eye),
    EYE_OFF(R.drawable.ic_eye_off),
    AT(R.drawable.ic_at),
    RUN(R.drawable.ic_run),
    BOOK(R.drawable.ic_book),
    PALETTE(R.drawable.ic_palette),
    HANDSHAKE(R.drawable.ic_handshake),
    PEOPLE(R.drawable.ic_people),
    LIGHTNING(R.drawable.ic_lightning),
    HEART(R.drawable.ic_heart),
    SPARKLE(R.drawable.ic_sparkle),
    LEAF(R.drawable.ic_leaf),
    NOTEBOOK(R.drawable.ic_notebook),
    VOTE(R.drawable.ic_vote),
    INVITE(R.drawable.ic_invite),
    TROPHY(R.drawable.ic_trophy),
    GLOBE(R.drawable.ic_globe),
    CITY(R.drawable.ic_city),
    TREE(R.drawable.ic_tree),
    HOUSE(R.drawable.ic_house),
    PLUS(R.drawable.ic_plus),
    GIFT(R.drawable.ic_gift),
    DIAMOND(R.drawable.ic_diamond),
    FLAG(R.drawable.ic_flag),
}

@Composable
fun MBIconImage(
    icon: MBIcon,
    modifier: Modifier = Modifier,
    size: Dp = MBSize.icon,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
) {
    Icon(
        painter = painterResource(icon.res),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

/** An icon in a circle of its own colour, at the start of a row. */
@Composable
fun MBIconTile(icon: MBIcon, modifier: Modifier = Modifier, size: Dp = 44.dp, tint: Color = MBTheme.extended.lavender) {
    Box(
        modifier = modifier.size(size).background(tint.copy(alpha = 0.18f), MBShape.pill),
        contentAlignment = Alignment.Center,
    ) {
        MBIconImage(icon, size = size * 0.5f, tint = tint)
    }
}
