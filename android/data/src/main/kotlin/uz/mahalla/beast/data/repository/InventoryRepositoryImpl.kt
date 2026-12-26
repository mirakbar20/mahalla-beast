package uz.mahalla.beast.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.datastore.UserPreferencesStore
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.InventoryListDto
import uz.mahalla.beast.core.network.dto.PurchaseResultDto
import uz.mahalla.beast.core.network.dto.ShopDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.PurchaseResult
import uz.mahalla.beast.domain.model.ShopData
import uz.mahalla.beast.domain.repository.InventoryRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InventoryRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
    private val preferencesStore: UserPreferencesStore,
) : InventoryRepository {

    override val outfit: Flow<Set<String>> = preferencesStore.preferences.map { it.outfit }

    private suspend fun rememberOutfit(inventory: List<InventoryItem>) =
        preferencesStore.setOutfit(inventory.filter { it.equipped }.map { it.item.previewKey ?: it.item.code }.toSet())

    override suspend fun getShop(): Result<ShopData> = safeSupabaseCall {
        val raw = gateway.rpcRaw("get_inventory")
        val dto = json.decodeFromString<ShopDto>(raw)
        ShopData(
            wallet = dto.wallet.toDomain(),
            inventory = dto.inventory.map { it.toDomain() }.also { rememberOutfit(it) },
            catalog = dto.catalog.map { it.toDomain() },
        )
    }

    override suspend fun buyItem(itemId: String, idempotencyKey: String): Result<PurchaseResult> = safeSupabaseCall {
        val raw = gateway.rpcRaw(
            "buy_item",
            buildJsonObject {
                put("p_item_id", itemId)
                put("p_idempotency_key", idempotencyKey)
            },
        )
        val dto = json.decodeFromString<PurchaseResultDto>(raw)
        PurchaseResult(
            itemId = dto.itemId,
            wallet = dto.wallet.toDomain(),
            inventoryItemId = dto.inventoryItemId,
        )
    }

    override suspend fun equipItem(inventoryId: String, slot: String?): Result<List<InventoryItem>> = safeSupabaseCall {
        val params = buildJsonObject {
            put("p_inventory_id", inventoryId)
            slot?.let { put("p_slot", it) }
        }
        val raw = gateway.rpcRaw("equip_item", params)
        json.decodeFromString<InventoryListDto>(raw).inventory.map { it.toDomain() }.also { rememberOutfit(it) }
    }

    override suspend fun unequipItem(inventoryId: String): Result<List<InventoryItem>> = safeSupabaseCall {
        val raw = gateway.rpcRaw("unequip_item", buildJsonObject { put("p_inventory_id", inventoryId) })
        json.decodeFromString<InventoryListDto>(raw).inventory.map { it.toDomain() }.also { rememberOutfit(it) }
    }
}
