package uz.mahalla.beast.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBAmount
import uz.mahalla.beast.core.designsystem.theme.MBSpacing

/** What a task or an event gives. */
@Composable
fun Rewards(xp: Int, coins: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        if (xp > 0) MBAmount(MBIllustration.STAR, stringResource(R.string.ui_reward_xp, xp))
        if (coins > 0) MBAmount(MBIllustration.COIN, stringResource(R.string.ui_reward, coins(coins)))
    }
}

/** The reward and what can be done now; with large text the second goes under the first instead of squeezing it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RewardFooter(xp: Int, coins: Int, action: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(MBSpacing.xs),
    ) {
        Rewards(xp, coins, Modifier.align(Alignment.CenterVertically))
        Box(Modifier.align(Alignment.CenterVertically)) { action() }
    }
}

/** "5 coins" with the right form of the word. */
@Composable
fun coins(count: Int): String = pluralStringResource(R.plurals.ui_coins, count, count)

@Composable
fun crystals(count: Int): String = pluralStringResource(R.plurals.ui_crystals, count, count)
