package uz.mahalla.beast.data.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.RankingBoardDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.RankingBoard
import uz.mahalla.beast.domain.model.RankingPeriod
import uz.mahalla.beast.domain.model.RankingScope
import uz.mahalla.beast.domain.repository.RankingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RankingRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
) : RankingRepository {

    override suspend fun getRankings(
        scope: RankingScope,
        period: RankingPeriod,
        limit: Int,
        offset: Int,
        districtId: String?,
    ): Result<RankingBoard> = safeSupabaseCall {
        val params = buildJsonObject {
            put("p_scope", if (scope == RankingScope.USERS) "users" else "districts")
            put("p_period", period.wire)
            put("p_limit", limit)
            put("p_offset", offset)
            districtId?.let { put("p_district_id", it) }
        }
        val raw = gateway.rpcRaw("get_rankings", params)
        json.decodeFromString<RankingBoardDto>(raw).toDomain()
    }
}
