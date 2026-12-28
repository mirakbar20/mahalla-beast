package uz.mahalla.beast.core.common

import kotlin.coroutines.cancellation.CancellationException

enum class AppErrorKey {
    NOT_CONFIGURED,
    NETWORK,
    TIMEOUT,
    UNAUTHORIZED,
    EMAIL_NOT_CONFIRMED,
    INVALID_CREDENTIALS,
    USER_ALREADY_EXISTS,
    WEAK_PASSWORD,
    VALIDATION,
    RATE_LIMITED,
    EMAIL_LIMIT,
    GOOGLE_UNAVAILABLE,
    COOLDOWN,
    NOT_MEMBER,
    ALREADY_COMPLETED,
    INSUFFICIENT_FUNDS,
    PAYMENT_FAILED,
    NOT_FOUND,
    CONFLICT,
    SERVER,
    UNKNOWN,
}

class AppError(
    val key: AppErrorKey,
    val detail: String? = null,
    cause: Throwable? = null,
) : Exception(detail ?: key.name, cause)

inline fun <T> runCatchingApp(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: AppError) {
    Result.failure(error)
} catch (error: Exception) {
    Result.failure(AppError(AppErrorKey.UNKNOWN, error.message, error))
}
