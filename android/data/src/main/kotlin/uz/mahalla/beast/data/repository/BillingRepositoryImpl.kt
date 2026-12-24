package uz.mahalla.beast.data.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.VerifyPurchaseResponseDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.domain.model.Wallet
import uz.mahalla.beast.domain.repository.BillingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BillingRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
) : BillingRepository {

    override suspend fun verifyPurchase(productId: String, purchaseToken: String): Result<Wallet> = safeSupabaseCall {
        val raw = gateway.invokeFunctionRaw(
            "verify-play-purchase",
            buildJsonObject {
                put("product_id", productId)
                put("purchase_token", purchaseToken)
            },
        )
        val dto = json.decodeFromString<VerifyPurchaseResponseDto>(raw)
        dto.wallet.toDomain()
    }
}
