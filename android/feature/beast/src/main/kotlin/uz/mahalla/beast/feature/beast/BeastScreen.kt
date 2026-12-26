package uz.mahalla.beast.feature.beast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.common.userMessage
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.MeadowHero
import uz.mahalla.beast.core.designsystem.components.MBErrorState
import uz.mahalla.beast.core.designsystem.components.MBIconCircleButton
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.components.MBNotice
import uz.mahalla.beast.core.designsystem.components.MBNoticeTone
import uz.mahalla.beast.core.designsystem.components.MBPullToRefresh
import uz.mahalla.beast.core.designsystem.components.MBScreenTitle
import uz.mahalla.beast.core.designsystem.theme.MBScreen
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.EggArtSpec
import uz.mahalla.beast.core.ui.RefreshOnReturn
import uz.mahalla.beast.core.ui.toArtSpec
import uz.mahalla.beast.core.ui.toOutfit

@Composable
fun BeastScreen(viewModel: BeastViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RefreshOnReturn(viewModel::refreshQuietly)
    BeastContent(
        state = state,
        actions = BeastActions(
            pet = viewModel::pet,
            wake = viewModel::wake,
            vote = viewModel::vote,
            loadMoreDiary = viewModel::loadMoreDiary,
            refresh = viewModel::refresh,
            retry = viewModel::load,
        ),
    )
}

internal class BeastActions(
    val pet: () -> Unit,
    val wake: () -> Unit,
    val vote: (String) -> Unit,
    val loadMoreDiary: () -> Unit,
    val refresh: () -> Unit,
    val retry: () -> Unit,
)

@Composable
internal fun BeastContent(state: BeastUiState, actions: BeastActions) {
    val error = state.error
    // The egg alone proves nothing: it is also known for a beast that has long hatched.
    val empty = state.beastDetail == null && state.voting == null
    when {
        empty && error == null -> MBLoadingState(label = stringResource(R.string.beast_loading))
        empty && error != null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MBErrorState(
                title = stringResource(R.string.beast_error_title),
                message = error.userMessage(LocalContext.current),
                retryText = stringResource(R.string.beast_retry),
                onRetry = actions.retry,
            )
        }
        else -> MBPullToRefresh(state.refreshing, actions.refresh, edgeToEdge = true) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BeastHero(state, actions)
                Column(
                    modifier = Modifier.padding(
                        start = MBScreen.horizontal,
                        top = MBSpacing.md,
                        end = MBScreen.horizontal,
                        bottom = MBSpacing.xl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(MBSpacing.md),
                ) {
                    state.noticeRes?.let { MBNotice(stringResource(it), tone = MBNoticeTone.SUCCESS) }
                    when {
                        error == null -> Unit
                        error.key == AppErrorKey.NETWORK ->
                            MBNotice(stringResource(R.string.beast_from_cache), tone = MBNoticeTone.INFO)
                        else -> MBNotice(error.userMessage(LocalContext.current), tone = MBNoticeTone.ERROR)
                    }
                    val beast = state.beastDetail?.beast
                    if (beast != null) BeastDetails(beast, state, actions) else EggVoting(state, actions.vote)
                }
            }
        }
    }
}

@Composable
private fun BeastHero(state: BeastUiState, actions: BeastActions) {
    val beast = state.beastDetail?.beast
    val outfit = remember(state.outfit) { state.outfit.toOutfit() }
    MeadowHero(height = 420.dp, outfit = outfit) {
        BeastArt(
            spec = remember(beast) { beast?.toArtSpec() ?: EggArtSpec },
            eggProgress = state.egg?.fraction ?: 0f,
            reactionKey = state.reactionKey,
            width = 330.dp,
            height = 330.dp,
            outfit = outfit,
            onTap = actions.pet.takeIf { beast != null },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        MBScreenTitle(
            title = state.districtName.forLanguage(state.language).ifBlank { stringResource(R.string.beast_name_fallback) },
            color = MBTheme.extended.scenery.onSky,
            modifier = Modifier.padding(horizontal = MBScreen.horizontal, vertical = MBSpacing.sm),
        ) {
            MBIconCircleButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.beast_refresh),
                onClick = actions.refresh,
            )
        }
    }
}
