package uz.mahalla.beast.core.network

import io.github.jan.supabase.exceptions.BadRequestRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.NotFoundRestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.exceptions.UnauthorizedRestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import java.io.IOException

suspend fun <T> safeSupabaseCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Throwable) {
    Result.failure(error.toAppError())
}

fun Throwable.toAppError(): AppError {
    if (this is AppError) return this
    // Typed failures first. The message of a RestException also contains the request URL and headers (with the
    // access token), so it must be neither matched against nor kept.
    return when (this) {
        is HttpRequestTimeoutException -> AppError(AppErrorKey.TIMEOUT, "request timed out", this)
        is HttpRequestException, is IOException -> AppError(AppErrorKey.NETWORK, "network request failed", this)
        is RestException -> {
            val text = listOfNotNull(error, description).joinToString(" ")
            val fallback = when (this) {
                is UnauthorizedRestException -> AppErrorKey.UNAUTHORIZED
                is NotFoundRestException -> AppErrorKey.NOT_FOUND
                is BadRequestRestException -> AppErrorKey.VALIDATION
                else -> AppErrorKey.SERVER
            }
            AppError(classifyErrorText(text) ?: fallback, detail = text)
        }

        else -> AppError(classifyErrorText(message.orEmpty()) ?: AppErrorKey.UNKNOWN, detail = message, cause = this)
    }
}

internal fun classifyErrorText(text: String): AppErrorKey? {
    val raw = text.lowercase()
    return when {
        raw.contains("purchase_not_completed") || raw.contains("purchase_lookup_failed") || raw.contains("google_auth_failed") || raw.contains("consume_failed") || raw.contains("credit_failed") || raw.contains("google_play_not_configured") || raw.contains("purchase_token_already") || raw.contains("invalid purchase data") -> AppErrorKey.PAYMENT_FAILED
        raw.contains("unknown_product") -> AppErrorKey.VALIDATION
        raw.contains("invalid login credentials") || raw.contains("invalid_grant") -> AppErrorKey.INVALID_CREDENTIALS
        raw.contains("email not confirmed") || raw.contains("email_not_confirmed") -> AppErrorKey.EMAIL_NOT_CONFIRMED
        raw.contains("already registered") || raw.contains("user already exists") || raw.contains("user_already_exists") || raw.contains("username_taken") || raw.contains("username already") -> AppErrorKey.USER_ALREADY_EXISTS
        raw.contains("password should be") || raw.contains("weak password") || raw.contains("weak_password") -> AppErrorKey.WEAK_PASSWORD
        // Letters have limits of their own: one for the whole project per hour, one per address per minute.
        raw.contains("email rate limit") || raw.contains("you can only request this after") -> AppErrorKey.EMAIL_LIMIT
        raw.contains("rate limit") || raw.contains("too many requests") || raw.contains("too many") || raw.contains("429") -> AppErrorKey.RATE_LIMITED
        raw.contains("cooldown") || raw.contains("30 days") || raw.contains("30 kun") -> AppErrorKey.COOLDOWN
        raw.contains("not a member") || raw.contains("not_member") -> AppErrorKey.NOT_MEMBER
        raw.contains("already completed") || raw.contains("already submitted") || raw.contains("already_completed") || raw.contains("already submitted for this period") -> AppErrorKey.ALREADY_COMPLETED
        raw.contains("voting closed") || raw.contains("voting not finished") || raw.contains("voting not found") || raw.contains("event not active") -> AppErrorKey.CONFLICT
        raw.contains("insufficient") -> AppErrorKey.INSUFFICIENT_FUNDS
        raw.contains("timeout") || raw.contains("timed out") -> AppErrorKey.TIMEOUT
        raw.contains("unable to resolve host") || raw.contains("failed to connect") || raw.contains("network") || raw.contains("unknown host") || raw.contains("connectexception") || raw.contains("socket") -> AppErrorKey.NETWORK
        raw.contains("jwt") || raw.contains("unauthorized") || raw.contains("not authenticated") || raw.contains("401") -> AppErrorKey.UNAUTHORIZED
        raw.contains("not found") || raw.contains("404") || raw.contains("pgrst116") -> AppErrorKey.NOT_FOUND
        raw.contains("duplicate") || raw.contains("conflict") || raw.contains("409") || raw.contains("23505") -> AppErrorKey.CONFLICT
        raw.contains("invalid") || raw.contains("validation") || raw.contains("required") || raw.contains("must be") -> AppErrorKey.VALIDATION
        raw.contains("pgrst") || raw.contains("500") -> AppErrorKey.SERVER
        else -> null
    }
}
