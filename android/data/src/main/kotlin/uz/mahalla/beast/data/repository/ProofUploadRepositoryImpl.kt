package uz.mahalla.beast.data.repository

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.storage.storage
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.domain.repository.ProofUploadRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProofUploadRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
) : ProofUploadRepository {

    override suspend fun uploadTaskProof(jpegBytes: ByteArray): Result<String> = safeSupabaseCall {
        if (jpegBytes.isEmpty()) {
            throw AppError(AppErrorKey.VALIDATION, "proof image is empty")
        }
        val client = gateway.requireClient()
        val userId = client.auth.currentUserOrNull()?.id
            ?: throw AppError(AppErrorKey.UNAUTHORIZED, "not authenticated")
        val path = "$userId/${UUID.randomUUID()}.jpg"
        client.storage.from(BUCKET).upload(path = path, data = jpegBytes, upsert = false)
        path
    }

    private companion object {
        const val BUCKET = "task-proofs"
    }
}
