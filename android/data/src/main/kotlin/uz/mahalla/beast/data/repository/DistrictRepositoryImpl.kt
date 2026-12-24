package uz.mahalla.beast.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.database.DashboardCacheEntity
import uz.mahalla.beast.core.database.DashboardDao
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.HomeDashboardDto
import uz.mahalla.beast.core.network.dto.JoinDistrictResultDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.CachedValue
import uz.mahalla.beast.domain.model.HomeDashboard
import uz.mahalla.beast.domain.model.JoinDistrictResult
import uz.mahalla.beast.domain.repository.DistrictRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DistrictRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
    private val dashboardDao: DashboardDao,
) : DistrictRepository {

    override suspend fun joinDistrict(districtId: String): Result<JoinDistrictResult> = safeSupabaseCall {
        val raw = gateway.rpcRaw(
            "join_district",
            buildJsonObject { put("p_district_id", districtId) },
        )
        json.decodeFromString<JoinDistrictResultDto>(raw).toDomain()
    }

    override suspend fun getHomeDashboard(districtId: String, forceRefresh: Boolean): Result<CachedValue<HomeDashboard>> {
        val cached = dashboardDao.get(districtId)
        if (!forceRefresh && cached != null) {
            decodeCached(cached)?.let { dashboard ->
                return Result.success(
                    CachedValue(
                        value = dashboard,
                        fromCache = true,
                        updatedAt = Instant.ofEpochMilli(cached.updatedAt),
                    ),
                )
            }
        }

        val network = safeSupabaseCall {
            val raw = gateway.rpcRaw(
                "get_home_dashboard",
                buildJsonObject { put("p_district_id", districtId) },
            )
            val dto = json.decodeFromString<HomeDashboardDto>(raw)
            dashboardDao.upsert(
                DashboardCacheEntity(
                    districtId = districtId,
                    payload = raw,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            dto.toDomain()
        }

        return network.fold(
            onSuccess = { dashboard ->
                Result.success(CachedValue(value = dashboard, fromCache = false, updatedAt = Instant.now()))
            },
            onFailure = { error ->
                val fallback = cached?.let { decodeCached(it) }
                if (fallback != null) {
                    Result.success(CachedValue(value = fallback, fromCache = true, updatedAt = Instant.ofEpochMilli(cached.updatedAt)))
                } else {
                    Result.failure(error)
                }
            },
        )
    }

    override fun observeCachedDashboard(districtId: String): Flow<HomeDashboard?> =
        dashboardDao.observe(districtId).map { entity -> entity?.let { decodeCached(it) } }

    private fun decodeCached(entity: DashboardCacheEntity): HomeDashboard? = runCatching {
        json.decodeFromString<HomeDashboardDto>(entity.payload).toDomain()
    }.getOrNull()
}
