package uz.mahalla.beast.domain.usecase

import uz.mahalla.beast.domain.model.City
import uz.mahalla.beast.domain.model.Country
import uz.mahalla.beast.domain.model.District
import uz.mahalla.beast.domain.model.JoinDistrictResult
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.Region
import uz.mahalla.beast.domain.model.UserProfile
import uz.mahalla.beast.domain.repository.DistrictRepository
import uz.mahalla.beast.domain.repository.GeographyRepository
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.repository.UserRepository
import javax.inject.Inject

class GetCountriesUseCase @Inject constructor(private val repository: GeographyRepository) {
    suspend operator fun invoke(): Result<List<Country>> = repository.getCountries()
}

class GetRegionsUseCase @Inject constructor(private val repository: GeographyRepository) {
    suspend operator fun invoke(countryId: String): Result<List<Region>> = repository.getRegions(countryId)
}

class GetCitiesUseCase @Inject constructor(private val repository: GeographyRepository) {
    suspend operator fun invoke(countryId: String, regionId: String? = null): Result<List<City>> =
        repository.getCities(countryId, regionId)
}

class GetDistrictsUseCase @Inject constructor(private val repository: GeographyRepository) {
    suspend operator fun invoke(cityId: String): Result<List<District>> = repository.getDistricts(cityId)
}

class SearchDistrictsUseCase @Inject constructor(private val repository: GeographyRepository) {
    suspend operator fun invoke(query: String): Result<List<District>> = repository.searchDistricts(query)
}

class AddMahallaUseCase @Inject constructor(private val repository: GeographyRepository) {
    suspend operator fun invoke(cityId: String, name: String): Result<District> = repository.addMahalla(cityId, name.trim())
}

class GetCachedContextUseCase @Inject constructor(private val repository: UserRepository) {
    suspend operator fun invoke(): MyContext? = repository.getCachedContext()
}

class GetMyContextUseCase @Inject constructor(private val repository: UserRepository) {
    suspend operator fun invoke(): Result<MyContext> = repository.getMyContext()
}

class UpdateProfileUseCase @Inject constructor(private val repository: UserRepository) {
    suspend operator fun invoke(
        username: String? = null,
        displayName: String? = null,
        avatarUrl: String? = null,
        isProfilePublic: Boolean? = null,
    ): Result<UserProfile> = repository.updateProfile(username, displayName, avatarUrl, isProfilePublic)
}

class JoinDistrictUseCase @Inject constructor(
    private val districtRepository: DistrictRepository,
    private val preferencesRepository: PreferencesRepository,
) {
    suspend operator fun invoke(districtId: String): Result<JoinDistrictResult> {
        val result = districtRepository.joinDistrict(districtId)
        result.onSuccess { preferencesRepository.setLastDistrictId(it.district.id) }
        return result
    }
}
