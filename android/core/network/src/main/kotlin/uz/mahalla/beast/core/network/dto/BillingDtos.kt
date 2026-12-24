package uz.mahalla.beast.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class VerifyPurchaseResponseDto(
    val status: String = "",
    val productId: String = "",
    val crystals: Int = 0,
    val wallet: WalletDto = WalletDto(),
)
