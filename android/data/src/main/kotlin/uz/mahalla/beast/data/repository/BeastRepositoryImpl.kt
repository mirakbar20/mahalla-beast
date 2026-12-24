package uz.mahalla.beast.data.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.BeastDetailDto
import uz.mahalla.beast.core.network.dto.BeastReactionDto
import uz.mahalla.beast.core.network.dto.DiaryPageDto
import uz.mahalla.beast.core.network.dto.VotingStateDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.BeastDetail
import uz.mahalla.beast.domain.model.BeastReaction
import uz.mahalla.beast.domain.model.DiaryPage
import uz.mahalla.beast.domain.model.VotingState
import uz.mahalla.beast.domain.repository.BeastRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BeastRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
) : BeastRepository {

    override suspend fun getBeast(districtId: String): Result<BeastDetail?> = safeSupabaseCall {
        val raw = gateway.rpcRaw("get_beast", buildJsonObject { put("p_district_id", districtId) })
        json.decodeFromString<BeastDetailDto>(raw).toDomain()
    }

    override suspend fun interact(beastId: String, action: String): Result<BeastReaction> = safeSupabaseCall {
        val raw = gateway.rpcRaw(
            "interact_with_beast",
            buildJsonObject {
                put("p_beast_id", beastId)
                put("p_action", action)
            },
        )
        json.decodeFromString<BeastReactionDto>(raw).toDomain()
    }

    override suspend fun getVoting(districtId: String): Result<VotingState> = safeSupabaseCall {
        val raw = gateway.rpcRaw("get_voting", buildJsonObject { put("p_district_id", districtId) })
        json.decodeFromString<VotingStateDto>(raw).toDomain()
    }

    override suspend fun ensureVotingSession(districtId: String): Result<VotingState> = safeSupabaseCall {
        val raw = gateway.rpcRaw("ensure_voting_session", buildJsonObject { put("p_district_id", districtId) })
        json.decodeFromString<VotingStateDto>(raw).toDomain()
    }

    override suspend fun castVote(sessionId: String, speciesId: String): Result<VotingState> = safeSupabaseCall {
        val raw = gateway.rpcRaw(
            "cast_vote",
            buildJsonObject {
                put("p_session_id", sessionId)
                put("p_species_id", speciesId)
            },
        )
        json.decodeFromString<VotingStateDto>(raw).toDomain()
    }

    override suspend fun getDiary(beastId: String, limit: Int, offset: Int): Result<DiaryPage> = safeSupabaseCall {
        val raw = gateway.rpcRaw(
            "get_beast_diary",
            buildJsonObject {
                put("p_beast_id", beastId)
                put("p_limit", limit)
                put("p_offset", offset)
            },
        )
        json.decodeFromString<DiaryPageDto>(raw).toDomain()
    }
}
