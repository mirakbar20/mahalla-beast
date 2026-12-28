package uz.mahalla.beast.core.navigation

import androidx.annotation.StringRes
import uz.mahalla.beast.core.designsystem.art.MBIllustration

enum class MainTab(
    val route: String,
    @StringRes val labelRes: Int,
    val picture: MBIllustration,
) {
    HOME(Routes.HOME, R.string.nav_home, MBIllustration.HOUSE),
    TASKS(Routes.TASKS, R.string.nav_tasks, MBIllustration.CLIPBOARD),
    BEAST(Routes.BEAST, R.string.nav_beast, MBIllustration.IRBIS),
    RANKING(Routes.RANKING, R.string.nav_ranking, MBIllustration.TROPHY),
    PROFILE(Routes.PROFILE, R.string.nav_profile, MBIllustration.PERSON);

    companion object {
        val routes: Set<String> = entries.map { it.route }.toSet()
        fun fromRoute(route: String?): MainTab? = entries.firstOrNull { it.route == route }
    }
}
