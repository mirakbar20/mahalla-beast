package uz.mahalla.beast.data.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.RankingBoardDto
import uz.mahalla.beast.core.network.dto.TournamentDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingMetric
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.Tournament
import uz.mahalla.beast.domain.repository.RankingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RankingRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
) : RankingRepository {

    override suspend fun getRankings(
        period: RankingPeriod,
        limit: Int,
        offset: Int,
        districtId: String?,
        metric: RankingMetric,
    ): Result<RankingBoard> = safeSupabaseCall {
        val params = buildJsonObject {
            // Only people have an open ranking: the points of cities are secret, they play the tournament.
            put("p_scope", "users")
            put("p_period", period.wire)
            put("p_limit", limit)
            put("p_offset", offset)
            districtId?.let { put("p_district_id", it) }
            // A server without this argument refuses the whole call, so the usual ranking does not mention it.
            if (metric != RankingMetric.XP) put("p_metric", metric.wire)
        }
        val raw = gateway.rpcRaw("get_rankings", params)
        json.decodeFromString<RankingBoardDto>(raw).toDomain()
    }

    override suspend fun getTournament(): Result<Tournament> = safeSupabaseCall {
        val raw = gateway.rpcRaw("get_tournament", buildJsonObject { })
        json.decodeFromString<TournamentDto>(raw).toDomain()
    }
}
