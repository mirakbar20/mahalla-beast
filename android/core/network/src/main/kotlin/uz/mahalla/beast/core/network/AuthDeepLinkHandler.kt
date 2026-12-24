package uz.mahalla.beast.core.network

import android.content.Intent
import io.github.jan.supabase.gotrue.handleDeeplinks
import uz.mahalla.beast.core.common.AppDispatchers
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

enum class AuthDeepLinkType { RECOVERY, CONFIRMATION, UNKNOWN }

@Singleton
class AuthDeepLinkHandler @Inject constructor(
    private val gateway: SupabaseGateway,
) {
    private val _events = MutableSharedFlow<AuthDeepLinkType>(extraBufferCapacity = 2)
    val events: SharedFlow<AuthDeepLinkType> = _events

    fun handle(intent: Intent?): Boolean {
        val client = gateway.clientOrNull ?: return false
        val data = intent?.data ?: return false
        if (data.scheme != gateway.config.redirectScheme || data.host != gateway.config.redirectHost) {
            return false
        }
        val fragment = data.fragment.orEmpty()
        val type = when {
            fragment.contains("type=recovery") || data.getQueryParameter("type") == "recovery" -> AuthDeepLinkType.RECOVERY
            fragment.contains("type=signup") || fragment.contains("type=magiclink") || data.getQueryParameter("type") == "signup" -> AuthDeepLinkType.CONFIRMATION
            else -> AuthDeepLinkType.UNKNOWN
        }
        client.handleDeeplinks(intent) {
            _events.tryEmit(type)
        }
        if (type == AuthDeepLinkType.RECOVERY) {
            _events.tryEmit(AuthDeepLinkType.RECOVERY)
        }
        return true
    }
}
