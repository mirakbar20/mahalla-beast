package uz.mahalla.beast.domain.repository

import uz.mahalla.beast.domain.model.GuestDistrict

interface GuestRepository {
    suspend fun getGuestDistrict(districtId: String): Result<GuestDistrict>
}
