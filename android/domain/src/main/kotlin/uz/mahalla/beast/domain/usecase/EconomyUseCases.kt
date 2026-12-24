package uz.mahalla.beast.domain.usecase

import uz.mahalla.beast.domain.model.EventItem
import uz.mahalla.beast.domain.model.GuestDistrict
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.PurchaseResult
import uz.mahalla.beast.domain.model.ShopData
import uz.mahalla.beast.domain.model.Wallet
import uz.mahalla.beast.domain.repository.BillingRepository
import uz.mahalla.beast.domain.repository.EventRepository
import uz.mahalla.beast.domain.repository.GuestRepository
import uz.mahalla.beast.domain.repository.InventoryRepository
import uz.mahalla.beast.domain.repository.ProofUploadRepository
import javax.inject.Inject

class UploadTaskProofUseCase @Inject constructor(
    private val repository: ProofUploadRepository,
) {
    suspend operator fun invoke(jpegBytes: ByteArray): Result<String> = repository.uploadTaskProof(jpegBytes)
}

class GetEventsUseCase @Inject constructor(private val repository: EventRepository) {
    suspend operator fun invoke(districtId: String): Result<List<EventItem>> = repository.getEvents(districtId)
}

class JoinEventUseCase @Inject constructor(private val repository: EventRepository) {
    suspend operator fun invoke(eventId: String): Result<EventItem> = repository.joinEvent(eventId)
}

class ClaimEventRewardUseCase @Inject constructor(private val repository: EventRepository) {
    suspend operator fun invoke(eventId: String): Result<EventItem> = repository.claimReward(eventId)
}

class GetShopUseCase @Inject constructor(private val repository: InventoryRepository) {
    suspend operator fun invoke(): Result<ShopData> = repository.getShop()
}

class BuyItemUseCase @Inject constructor(private val repository: InventoryRepository) {
    suspend operator fun invoke(itemId: String, idempotencyKey: String): Result<PurchaseResult> =
        repository.buyItem(itemId, idempotencyKey)
}

class EquipItemUseCase @Inject constructor(private val repository: InventoryRepository) {
    suspend operator fun invoke(inventoryId: String, slot: String? = null): Result<List<InventoryItem>> =
        repository.equipItem(inventoryId, slot)
}

class UnequipItemUseCase @Inject constructor(private val repository: InventoryRepository) {
    suspend operator fun invoke(inventoryId: String): Result<List<InventoryItem>> =
        repository.unequipItem(inventoryId)
}

class VerifyPurchaseUseCase @Inject constructor(private val repository: BillingRepository) {
    suspend operator fun invoke(productId: String, purchaseToken: String): Result<Wallet> =
        repository.verifyPurchase(productId, purchaseToken)
}

class GetGuestDistrictUseCase @Inject constructor(private val repository: GuestRepository) {
    suspend operator fun invoke(districtId: String): Result<GuestDistrict> =
        repository.getGuestDistrict(districtId)
}
