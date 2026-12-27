package uz.mahalla.beast.core.navigation

import androidx.annotation.StringRes
import uz.mahalla.beast.core.designsystem.art.MBIcon

enum class MainTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: MBIcon,
    val selectedIcon: MBIcon,
) {
    HOME(Routes.HOME, R.string.nav_home, MBIcon.HOME, MBIcon.HOME_FILLED),
    TASKS(Routes.TASKS, R.string.nav_tasks, MBIcon.TASKS, MBIcon.TASKS_FILLED),
    BEAST(Routes.BEAST, R.string.nav_beast, MBIcon.BEAST, MBIcon.BEAST_FILLED),
    RANKING(Routes.RANKING, R.string.nav_ranking, MBIcon.RANKING, MBIcon.RANKING_FILLED),
    PROFILE(Routes.PROFILE, R.string.nav_profile, MBIcon.PROFILE, MBIcon.PROFILE_FILLED);

    companion object {
        val routes: Set<String> = entries.map { it.route }.toSet()
        fun fromRoute(route: String?): MainTab? = entries.firstOrNull { it.route == route }
    }
}
