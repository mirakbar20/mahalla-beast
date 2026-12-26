package uz.mahalla.beast.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import uz.mahalla.beast.core.designsystem.art.MBIllustration
import uz.mahalla.beast.core.designsystem.components.MBAmount

/** What a task or an event gives. */
@Composable
fun Rewards(xp: Int, coins: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        if (xp > 0) MBAmount(MBIllustration.STAR, stringResource(R.string.ui_reward_xp, xp))
        if (coins > 0) MBAmount(MBIllustration.COIN, stringResource(R.string.ui_reward, coins(coins)))
    }
}

/** "5 coins" with the right form of the word. */
@Composable
fun coins(count: Int): String = pluralStringResource(R.plurals.ui_coins, count, count)

@Composable
fun crystals(count: Int): String = pluralStringResource(R.plurals.ui_crystals, count, count)
