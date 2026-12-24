package uz.mahalla.beast.data.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.GuestDistrictDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.GuestDistrict
import uz.mahalla.beast.domain.repository.GuestRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GuestRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
) : GuestRepository {

    override suspend fun getGuestDistrict(districtId: String): Result<GuestDistrict> = safeSupabaseCall {
        val raw = gateway.rpcRaw(
            "get_guest_district",
            buildJsonObject { put("p_district_id", districtId) },
        )
        json.decodeFromString<GuestDistrictDto>(raw).toDomain()
    }
}
