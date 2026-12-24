package uz.mahalla.beast.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME(Routes.HOME, R.string.nav_home, Icons.Rounded.Home),
    BEAST(Routes.BEAST, R.string.nav_beast, Icons.Rounded.Pets),
    TASKS(Routes.TASKS, R.string.nav_tasks, Icons.Rounded.Assignment),
    RANKING(Routes.RANKING, R.string.nav_ranking, Icons.Rounded.Leaderboard),
    PROFILE(Routes.PROFILE, R.string.nav_profile, Icons.Rounded.Person);

    companion object {
        val routes: Set<String> = entries.map { it.route }.toSet()
        fun fromRoute(route: String?): MainTab? = entries.firstOrNull { it.route == route }
    }
}
