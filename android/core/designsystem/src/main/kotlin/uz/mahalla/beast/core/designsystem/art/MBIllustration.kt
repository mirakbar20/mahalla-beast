package uz.mahalla.beast.core.designsystem.art

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.R

/** Small pictures of things. Rendered for this app from real materials; the moon, the tree and the snow leopard are photographs. */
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

    // Things in place of icons.
    AT(R.drawable.illo_at),
    BACK(R.drawable.illo_back),
    BAG(R.drawable.illo_bag),
    BALLOT(R.drawable.illo_vote),
    BOLT(R.drawable.illo_bolt),
    BOOK(R.drawable.illo_book),
    CHECK(R.drawable.illo_check),
    CHEVRON(R.drawable.illo_chevron),
    CITY(R.drawable.illo_city),
    CLOCK(R.drawable.illo_clock),
    DUMBBELL(R.drawable.illo_sport),
    FLAG(R.drawable.illo_flag),
    GLOBE(R.drawable.illo_globe),
    HEART(R.drawable.illo_heart),
    IRBIS(R.drawable.illo_irbis),
    LOCK(R.drawable.illo_lock),
    PAINTS(R.drawable.illo_paint),
    PEOPLE(R.drawable.illo_people),
    PERSON(R.drawable.illo_person),
    PIN(R.drawable.illo_pin),
    REFRESH(R.drawable.illo_refresh),
    SEARCH(R.drawable.illo_search),
    TEAPOT(R.drawable.illo_tea),
}

@Composable
fun MBPicture(
    illustration: MBIllustration,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = null,
) {
    val resources = LocalContext.current.resources
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val picture = remember(resources, illustration, pixels) { loadPicture(resources, illustration.res, pixels) }
    Image(
        bitmap = picture,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
    )
}

/** The same picture stands in a row at 42 dp and in a line of text at 20, so it is read close to the size it is shown in. */
private fun loadPicture(resources: Resources, @DrawableRes id: Int, pixels: Int): ImageBitmap {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(resources, id, options)
    var sample = 1
    while (options.outWidth / (sample * 2) >= pixels) sample *= 2
    val key = id to sample
    return loadedPictures[key] ?: BitmapFactory
        .decodeResource(resources, id, BitmapFactory.Options().apply { inSampleSize = sample; inScaled = false })
        .asImageBitmap()
        .also { loadedPictures.put(key, it) }
}

/** Rows that scroll in find their pictures ready. */
private val loadedPictures = LruCache<Pair<Int, Int>, ImageBitmap>(48)
