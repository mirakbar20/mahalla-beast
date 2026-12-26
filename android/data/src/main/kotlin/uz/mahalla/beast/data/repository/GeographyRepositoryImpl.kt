package uz.mahalla.beast.data.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.CityDto
import uz.mahalla.beast.core.network.dto.CountryDto
import uz.mahalla.beast.core.network.dto.DistrictDto
import uz.mahalla.beast.core.network.dto.RegionDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.core.network.toAppError
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.Region
import uz.mahalla.beast.domain.repository.GeographyRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeographyRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
) : GeographyRepository {

    override suspend fun getCountries(): Result<List<Country>> = safeSupabaseCall {
        val raw = gateway.tableSelectRaw("countries") {
            filter { eq("is_active", true) }
        }
        json.decodeFromString<List<CountryDto>>(raw)
            .map { it.toDomain() }
            .sortedBy { it.names.ru }
    }

    override suspend fun getRegions(countryId: String): Result<List<Region>> = safeSupabaseCall {
        val raw = safeSupabaseCall {
            gateway.tableSelectRaw("regions") {
                filter {
                    eq("country_id", countryId)
                    eq("is_active", true)
                }
            }
        }.getOrElse { error ->
            // A server that has not been updated yet knows no regions: its cities are listed right away.
            if (error.toAppError().key != AppErrorKey.NOT_FOUND) throw error
            return@safeSupabaseCall emptyList()
        }
        json.decodeFromString<List<RegionDto>>(raw)
            .map { it.toDomain() }
            .sortedBy { it.names.ru }
    }

    override suspend fun getCities(countryId: String, regionId: String?): Result<List<City>> = safeSupabaseCall {
        val raw = gateway.tableSelectRaw("cities") {
            filter {
                eq("country_id", countryId)
                if (regionId != null) eq("region_id", regionId)
                eq("is_active", true)
            }
        }
        json.decodeFromString<List<CityDto>>(raw)
            .map { it.toDomain() }
            .sortedWith(compareBy({ it.kind }, { it.names.ru }))
    }

    override suspend fun getDistricts(cityId: String): Result<List<District>> = safeSupabaseCall {
        val raw = gateway.tableSelectRaw("districts") {
            filter {
                eq("city_id", cityId)
                eq("is_active", true)
            }
        }
        json.decodeFromString<List<DistrictDto>>(raw)
            .map { it.toDomain() }
            .sortedBy { it.names.ru }
    }

    override suspend fun searchDistricts(query: String): Result<List<District>> = safeSupabaseCall {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@safeSupabaseCall emptyList()
        val raw = gateway.rpcRaw(
            "search_districts",
            buildJsonObject { put("p_query", trimmed) },
        )
        json.decodeFromString<List<DistrictDto>>(raw).map { it.toDomain() }
    }

    override suspend fun addMahalla(cityId: String, name: String): Result<District> = safeSupabaseCall {
        val raw = gateway.rpcRaw(
            "add_mahalla",
            buildJsonObject {
                put("p_city_id", cityId)
                put("p_name", name)
            },
        )
        json.decodeFromString<DistrictDto>(raw).toDomain()
    }

    override suspend fun getDistrict(districtId: String): Result<District> = safeSupabaseCall {
        val raw = gateway.tableSelectRaw("districts") {
            filter { eq("id", districtId) }
            limit(1)
        }
        json.decodeFromString<List<DistrictDto>>(raw).firstOrNull()?.toDomain()
            ?: throw AppError(AppErrorKey.NOT_FOUND)
    }
}
