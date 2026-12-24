package uz.mahalla.beast.data.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.EventsDto
import uz.mahalla.beast.core.network.dto.EventDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.repository.EventRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
) : EventRepository {

    override suspend fun getEvents(districtId: String): Result<List<EventItem>> = safeSupabaseCall {
        val raw = gateway.rpcRaw("get_events", buildJsonObject { put("p_district_id", districtId) })
        json.decodeFromString<EventsDto>(raw).events.map { it.toDomain() }
    }

    override suspend fun joinEvent(eventId: String): Result<EventItem> = safeSupabaseCall {
        val raw = gateway.rpcRaw("join_event", buildJsonObject { put("p_event_id", eventId) })
        json.decodeFromString<EventDto>(raw).toDomain()
    }

    override suspend fun claimReward(eventId: String): Result<EventItem> = safeSupabaseCall {
        val raw = gateway.rpcRaw("claim_event_reward", buildJsonObject { put("p_event_id", eventId) })
        json.decodeFromString<EventDto>(raw).toDomain()
    }
}
