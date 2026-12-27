package uz.mahalla.beast.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBTextButton
import uz.mahalla.beast.core.designsystem.theme.MBSpacing

/** Names the photographers of the animals, as their licences ask. The full list with links is in [SourcesUrl]. */
@Composable
internal fun PhotoCredits() {
    val uriHandler = LocalUriHandler.current
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
            MBCardTitle(stringResource(R.string.profile_photos_title))
            MBCaption(Photographers.joinToString())
            MBCaption(stringResource(R.string.profile_photos_note))
            MBTextButton(text = stringResource(R.string.profile_photos_link), onClick = { runCatching { uriHandler.openUri(SourcesUrl) } })
        }
    }
}

private const val SourcesUrl = "https://github.com/mirakbar20/mahalla-beast/blob/main/docs/THIRD_PARTY.md"

private val Photographers = listOf(
    "Andrew Napier (CC BY 2.0)",
    "Andy Morffew (CC BY 2.0)",
    "Becker1999 (CC BY 2.0)",
    "Caroline Legg (CC BY 4.0)",
    "Charles Barilleaux (CC BY 2.0)",
    "Hannes Grobe/AWI (CC BY 3.0)",
    "Kevin M. Gill (CC BY 2.0)",
    "Lisa (Flickr) (CC BY 2.0)",
    "Michael Gäbler (CC BY 3.0)",
    "OpenCage (CC BY 2.5)",
    "Peter Trimming (CC BY 2.0)",
    "Rolf Dietrich Brecher (CC BY 2.0)",
    "Tony Hisgett (CC BY 2.0)",
)
