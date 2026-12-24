package uz.mahalla.beast.domain.repository

interface PushRepository {
    suspend fun registerToken(token: String): Result<Unit>

    /**
     * Reads the current FCM token when Firebase is configured and uploads it.
     * Returns success(false) when Firebase is not configured on this build.
     */
    suspend fun syncCurrentToken(): Result<Boolean>
}
