package uz.mahalla.beast.data.repository

import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.domain.repository.LiveUpdatesRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LiveUpdatesRepositoryImpl @Inject constructor(private val gateway: SupabaseGateway) : LiveUpdatesRepository {

    override fun changes(districtId: String): Flow<Unit> = channelFlow {
        val client = gateway.clientOrNull ?: return@channelFlow
        // Waits for the saved session: the server shows the changes only to signed-in people.
        gateway.currentUserId() ?: return@channelFlow
        // Two screens may listen at once for a moment, and channels with one name would replace each other.
        val channel = client.channel("mahalla-$districtId-${UUID.randomUUID()}")
        WATCHED_TABLES.forEach { name ->
            channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = name
                filter("district_id", FilterOperator.EQ, districtId)
            }.onEach { send(Unit) }.launchIn(this)
        }
        try {
            channel.subscribe()
            awaitCancellation()
        } finally {
            withContext(NonCancellable) {
                withTimeoutOrNull(CLOSE_MS) { runCatching { client.realtime.removeChannel(channel) } }
            }
        }
    }
        // Live updates are a comfort: pull to refresh and coming back to the screen work without them.
        .catch { }
        .flowOn(Dispatchers.IO)

    private companion object {
        val WATCHED_TABLES = listOf("beasts", "district_eggs")
        const val CLOSE_MS = 2_000L
    }
}
