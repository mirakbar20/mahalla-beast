package uz.mahalla.beast.core.common

import android.content.Context

fun AppError.userMessage(context: Context): String {
    val resource = when (key) {
        AppErrorKey.NOT_CONFIGURED -> R.string.core_error_not_configured
        AppErrorKey.NETWORK -> R.string.core_error_network
        AppErrorKey.TIMEOUT -> R.string.core_error_timeout
        AppErrorKey.UNAUTHORIZED -> R.string.core_error_unauthorized
        AppErrorKey.EMAIL_NOT_CONFIRMED -> R.string.core_error_email_not_confirmed
        AppErrorKey.INVALID_CREDENTIALS -> R.string.core_error_invalid_credentials
        AppErrorKey.USER_ALREADY_EXISTS -> R.string.core_error_user_exists
        AppErrorKey.WEAK_PASSWORD -> R.string.core_error_weak_password
        AppErrorKey.VALIDATION -> R.string.core_error_validation
        AppErrorKey.RATE_LIMITED -> R.string.core_error_rate_limited
        AppErrorKey.EMAIL_LIMIT -> R.string.core_error_email_limit
        AppErrorKey.GOOGLE_UNAVAILABLE -> R.string.core_error_google
        AppErrorKey.COOLDOWN -> R.string.core_error_cooldown
        AppErrorKey.NOT_MEMBER -> R.string.core_error_not_member
        AppErrorKey.ALREADY_COMPLETED -> R.string.core_error_already_completed
        AppErrorKey.INSUFFICIENT_FUNDS -> R.string.core_error_insufficient_funds
        AppErrorKey.PAYMENT_FAILED -> R.string.core_error_payment_failed
        AppErrorKey.NOT_FOUND -> R.string.core_error_not_found
        AppErrorKey.CONFLICT -> R.string.core_error_conflict
        AppErrorKey.SERVER -> R.string.core_error_server
        AppErrorKey.UNKNOWN -> R.string.core_error_unknown
    }
    return context.getString(resource)
}
