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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.R
import uz.mahalla.beast.core.designsystem.theme.MBShape

@DrawableRes
private val Faces = listOf(
    R.drawable.face_fox, R.drawable.face_panda, R.drawable.face_cat, R.drawable.face_bear,
    R.drawable.face_tiger, R.drawable.face_koala, R.drawable.face_rabbit, R.drawable.face_lion,
    R.drawable.face_frog, R.drawable.face_owl, R.drawable.face_penguin, R.drawable.face_hamster,
)
private val Backgrounds = listOf(
    Color(0xFFFFB45E), Color(0xFF58CC9A), Color(0xFFFF8FB1), Color(0xFF7CC4FF), Color(0xFFB79BFF), Color(0xFFFFD66B),
)

/**
 * People have no pictures of their own yet. Until then everyone gets an animal; it depends only on [userId], so it is the
 * same on every screen and on every phone.
 */
@Composable
fun MBAvatar(userId: String, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val number = userId.hashCode().mod(Faces.size * Backgrounds.size)
    Box(
        modifier = modifier.size(size).background(Backgrounds[number / Faces.size], MBShape.pill),
        contentAlignment = Alignment.Center,
    ) {
        Image(painter = painterResource(Faces[number % Faces.size]), contentDescription = null, modifier = Modifier.size(size * 0.78f))
    }
}

/** A few people at once, each a little over the one before. */
@Composable
fun MBAvatarRow(userIds: List<String>, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(-size / 4)) {
        userIds.forEach { id ->
            Box(Modifier.background(RowEdge, MBShape.pill).padding(2.dp)) { MBAvatar(id, size = size - 4.dp) }
        }
    }
}

private val RowEdge = Color(0xFF21164F)
