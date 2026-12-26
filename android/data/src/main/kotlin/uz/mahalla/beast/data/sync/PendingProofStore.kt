package uz.mahalla.beast.data.sync

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import uz.mahalla.beast.core.common.AppDispatchers
import java.io.File
import javax.inject.Inject

/** Photos of queued submissions, kept in private app storage until they are uploaded. */
interface PendingProofStore {
    suspend fun save(name: String, bytes: ByteArray)
    suspend fun read(name: String): ByteArray?
    suspend fun delete(name: String)
}

class FilePendingProofStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : PendingProofStore {

    private fun file(name: String): File = File(File(context.filesDir, DIRECTORY).apply { mkdirs() }, name)

    override suspend fun save(name: String, bytes: ByteArray) = withContext(AppDispatchers.io) {
        file(name).writeBytes(bytes)
    }

    override suspend fun read(name: String): ByteArray? = withContext(AppDispatchers.io) {
        file(name).takeIf { it.isFile }?.readBytes()
    }

    override suspend fun delete(name: String) = withContext(AppDispatchers.io) {
        file(name).delete()
        Unit
    }

    private companion object {
        const val DIRECTORY = "pending_proofs"
    }
}
