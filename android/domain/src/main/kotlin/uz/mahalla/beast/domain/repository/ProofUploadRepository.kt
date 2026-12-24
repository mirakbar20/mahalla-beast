package uz.mahalla.beast.domain.repository

import uz.mahalla.beast.domain.model.Wallet

interface ProofUploadRepository {
    suspend fun uploadTaskProof(jpegBytes: ByteArray): Result<String>
}

interface BillingRepository {
    suspend fun verifyPurchase(productId: String, purchaseToken: String): Result<Wallet>
}
