package uz.mahalla.beast.core.navigation

import android.net.Uri

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "auth/welcome"
    const val LOGIN = "auth/login"
    const val SIGN_UP = "auth/signup"
    const val FORGOT_PASSWORD = "auth/forgot"
    const val RESET_PASSWORD = "auth/reset"
    const val VERIFY_EMAIL = "auth/verify?email={email}"
    const val ONBOARDING = "onboarding"
    const val HOME = "main/home"
    const val BEAST = "main/beast"
    const val TASKS = "main/tasks"
    const val RANKING = "main/ranking"
    const val PROFILE = "main/profile"
    const val EVENTS = "events"
    const val SHOP = "shop"
    const val GUEST_DISTRICT = "guest/district"

    fun verifyEmail(email: String): String = VERIFY_EMAIL.replace("{email}", Uri.encode(email))

    fun guestDistrict(districtId: String): String = "$GUEST_DISTRICT/$districtId"
}
