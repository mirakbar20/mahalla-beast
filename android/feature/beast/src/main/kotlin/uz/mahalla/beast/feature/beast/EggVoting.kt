package uz.mahalla.beast.feature.beast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import uz.mahalla.beast.core.designsystem.art.BeastArt
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBCaption
import uz.mahalla.beast.core.designsystem.components.MBCardTitle
import uz.mahalla.beast.core.designsystem.components.MBCounter
import uz.mahalla.beast.core.designsystem.components.MBPanel
import uz.mahalla.beast.core.designsystem.components.MBPictureRow
import uz.mahalla.beast.core.designsystem.components.MBProgressBar
import uz.mahalla.beast.core.designsystem.components.MBSecondaryButton
import uz.mahalla.beast.core.designsystem.components.MBSectionHeader
import uz.mahalla.beast.core.designsystem.theme.MBSpacing
import uz.mahalla.beast.core.designsystem.theme.MBTheme
import uz.mahalla.beast.core.ui.formatDateTime
import uz.mahalla.beast.core.ui.toArtSpec
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.VotingCandidate

/** Before the beast is born: how many neighbours are still needed, and who may hatch. */
@Composable
internal fun EggVoting(state: BeastUiState, onVote: (String) -> Unit) {
    val egg = state.egg
    Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(MBSpacing.xs)) {
            Text(
                text = stringResource(R.string.beast_egg_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).alignByBaseline().semantics { heading() },
            )
            MBCounter(
                stringResource(R.string.beast_egg_progress, egg?.progress ?: 0, state.eggThreshold),
                Modifier.alignByBaseline(),
            )
        }
        MBProgressBar(progress = egg?.fraction ?: 0f, height = 16.dp, colors = listOf(MBTheme.extended.gold))
        MBCaption(stringResource(R.string.beast_egg_hint, state.eggThreshold))
    }

    MBSectionHeader(title = stringResource(R.string.beast_voting_title))
    val voting = state.voting
    val session = voting?.session
    MBPanel(modifier = Modifier.fillMaxWidth()) {
        MBPictureRow(MBIllustration.BALLOT) {
            if (voting != null && session != null) {
                MBCardTitle(stringResource(R.string.beast_voting_ends, formatDateTime(session.endsAt, state.language)))
                MBCaption(stringResource(R.string.beast_voting_subtitle))
            } else {
                MBCardTitle(stringResource(R.string.beast_voting_no_session))
                MBCaption(stringResource(R.string.beast_voting_no_session_desc))
            }
        }
    }
    if (voting != null && session != null) {
        voting.candidates.forEach { candidate ->
            CandidateCard(
                candidate = candidate,
                totalVotes = voting.totalVotes,
                language = state.language,
                busy = state.votingBusySpeciesId == candidate.species.id,
                enabled = state.votingBusySpeciesId == null,
                onVote = { onVote(candidate.species.id) },
            )
        }
    }
}

@Composable
private fun CandidateCard(
    candidate: VotingCandidate,
    totalVotes: Int,
    language: Language,
    busy: Boolean,
    enabled: Boolean,
    onVote: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val species = candidate.species
    MBPanel(
        modifier = Modifier.fillMaxWidth(),
        color = if (candidate.isMyVote) colors.primaryContainer else null,
        borderColor = if (candidate.isMyVote) colors.primary else null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                BeastArt(spec = remember(species) { species.toArtSpec() }, width = 112.dp, height = 112.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MBSpacing.xxs)) {
                    MBCardTitle(species.names.forLanguage(language))
                    species.descriptions.forLanguage(language).takeIf { it.isNotBlank() }?.let { MBCaption(it, maxLines = 3) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MBSpacing.sm)) {
                MBProgressBar(
                    progress = if (totalVotes > 0) candidate.votes.toFloat() / totalVotes else 0f,
                    modifier = Modifier.weight(1f),
                )
                MBCounter(pluralStringResource(R.plurals.beast_votes_count, candidate.votes, candidate.votes))
            }
            if (candidate.isMyVote) {
                MBCardTitle(stringResource(R.string.beast_voted_button))
            } else {
                MBSecondaryButton(
                    text = stringResource(R.string.beast_vote_button),
                    onClick = onVote,
                    enabled = enabled,
                    loading = busy,
                )
            }
        }
    }
}
