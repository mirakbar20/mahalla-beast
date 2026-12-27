package uz.mahalla.beast.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.R
import uz.mahalla.beast.core.designsystem.theme.MBShape

/** The faces a person can choose from: the six beasts of the mahallas and six of their friends. [code] is what the server keeps. */
enum class MBFace(val code: String, @DrawableRes internal val res: Int) {
    QUMTOSH("beast:qumtosh", R.drawable.face_qumtosh),
    ZUMRAD("beast:zumrad", R.drawable.face_zumrad),
    LOCHIN("beast:lochin", R.drawable.face_lochin),
    OLOV("beast:olov", R.drawable.face_olov),
    SUV("beast:suv", R.drawable.face_suv),
    YULDUZ("beast:yulduz", R.drawable.face_yulduz),
    IRBIS("beast:irbis", R.drawable.face_irbis),
    BUNNY("beast:bunny", R.drawable.face_bunny),
    BEAR("beast:bear", R.drawable.face_bear),
    PANTHER("beast:panther", R.drawable.face_panther),
    LYNX("beast:lynx", R.drawable.face_lynx),
    MINT("beast:mint", R.drawable.face_mint),
    ;

    companion object {
        /** The chosen face, or for those who have not chosen the one that belongs to [userId] on every phone. */
        fun of(userId: String, chosen: String? = null): MBFace =
            entries.firstOrNull { it.code == chosen } ?: entries[userId.hashCode().mod(entries.size)]
    }
}

private val Backgrounds = listOf(
    Color(0xFFFFB45E), Color(0xFF58CC9A), Color(0xFFFF8FB1), Color(0xFF7CC4FF), Color(0xFFB79BFF), Color(0xFFFFD66B),
)

/** The face of a person on a colored disc. The color depends only on [userId], so it is the same on every screen. */
@Composable
fun MBAvatar(userId: String, modifier: Modifier = Modifier, chosen: String? = null, size: Dp = 44.dp) {
    val color = Backgrounds[(userId.hashCode() / MBFace.entries.size).mod(Backgrounds.size)]
    Image(
        painter = painterResource(MBFace.of(userId, chosen).res),
        contentDescription = null,
        modifier = modifier.size(size).clip(MBShape.pill).background(color),
    )
}

/** A few people at once, each a little over the one before: their ids with the faces they have chosen. */
@Composable
fun MBAvatarRow(people: List<Pair<String, String?>>, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(-size / 4)) {
        people.forEach { (id, chosen) ->
            Box(Modifier.background(RowEdge, MBShape.pill).padding(2.dp)) { MBAvatar(id, chosen = chosen, size = size - 4.dp) }
        }
    }
}

private val RowEdge = Color(0xFF21164F)
