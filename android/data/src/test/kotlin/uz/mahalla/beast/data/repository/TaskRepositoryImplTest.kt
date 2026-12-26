package uz.mahalla.beast.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.database.PendingSubmissionDao
import uz.mahalla.beast.core.database.PendingSubmissionEntity
import uz.mahalla.beast.core.database.TaskFeedCacheEntity
import uz.mahalla.beast.core.database.TaskFeedDao
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.data.sync.PendingProofStore
import uz.mahalla.beast.data.sync.PendingSyncScheduler
import uz.mahalla.beast.domain.model.PendingSyncResult
import uz.mahalla.beast.domain.repository.ProofUploadRepository

@OptIn(ExperimentalSerializationApi::class)
class TaskRepositoryImplTest {

    private var currentUser: String? = "user-1"
    private var serverError: AppErrorKey? = null
    private var uploadError: AppErrorKey? = null
    private var scheduled = 0
    private val photo = byteArrayOf(1, 2, 3)

    private val gateway = mockk<SupabaseGateway> {
        coEvery { currentUserId() } answers { currentUser }
        coEvery { rpcRaw("submit_task", any()) } answers {
            serverError?.let { throw AppError(it) }
            """{"submission":{"id":"s1","task_id":"task-1","status":"approved"},"auto_approved":true}"""
        }
    }
    private val dao = FakePendingDao()
    private val proofs = FakeProofStore()
    private val feeds = object : TaskFeedDao {
        var row: TaskFeedCacheEntity? = null
        override suspend fun get(districtId: String) = row
        override suspend fun upsert(entity: TaskFeedCacheEntity) {
            row = entity
        }

        override suspend fun clear() {
            row = null
        }
    }
    private val upload = object : ProofUploadRepository {
        override suspend fun uploadTaskProof(jpegBytes: ByteArray): Result<String> =
            uploadError?.let { Result.failure(AppError(it)) } ?: Result.success("user-1/photo.jpg")
    }
    private val repository = TaskRepositoryImpl(
        gateway = gateway,
        json = Json {
            ignoreUnknownKeys = true
            namingStrategy = JsonNamingStrategy.SnakeCase
        },
        taskFeedDao = feeds,
        pendingDao = dao,
        proofUpload = upload,
        proofStore = proofs,
        syncScheduler = object : PendingSyncScheduler {
            override fun schedule() {
                scheduled++
            }
        },
    )

    private suspend fun submitOffline() {
        serverError = AppErrorKey.NETWORK
        assertTrue(repository.submitTask("task-1", null, emptyMap(), "key-1").getOrThrow().pendingSync)
    }

    @Test
    fun `saved tasks are marked as saved, and only they survive a lost connection`() = runTest {
        coEvery { gateway.rpcRaw("get_tasks_feed", any()) } answers {
            serverError?.let { throw AppError(it) }
            """{"tasks":[]}"""
        }
        serverError = AppErrorKey.NETWORK
        assertTrue(repository.getFeed("d1", forceRefresh = true).isFailure)

        serverError = null
        assertFalse(repository.getFeed("d1", forceRefresh = true).getOrThrow().fromCache)

        serverError = AppErrorKey.NETWORK
        assertTrue(repository.getFeed("d1", forceRefresh = true).getOrThrow().fromCache)
    }

    @Test
    fun `task done offline is queued for its owner and sent later`() = runTest {
        submitOffline()
        assertEquals("user-1", dao.rows.value.single().userId)
        assertEquals(1, scheduled)

        serverError = null
        assertEquals(PendingSyncResult(sent = 1), repository.syncPending())
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `another account neither sees nor sends the queue`() = runTest {
        submitOffline()
        currentUser = "user-2"
        serverError = null

        assertEquals(0, repository.observePendingCount().first())
        assertEquals(PendingSyncResult(), repository.syncPending())
        coVerify(exactly = 1) { gateway.rpcRaw("submit_task", any()) }

        currentUser = "user-1"
        assertEquals(1, repository.syncPending().sent)
    }

    @Test
    fun `connection, session and rate limit problems keep the task and ask for a retry`() = runTest {
        submitOffline()
        for (key in listOf(AppErrorKey.NETWORK, AppErrorKey.TIMEOUT, AppErrorKey.UNAUTHORIZED, AppErrorKey.RATE_LIMITED)) {
            serverError = key
            assertEquals(PendingSyncResult(retryLater = true), repository.syncPending())
            assertEquals(0, dao.rows.value.single().attempts)
        }
    }

    @Test
    fun `refused task stays visible until dismissed`() = runTest {
        submitOffline()
        serverError = AppErrorKey.NOT_FOUND

        assertEquals(PendingSyncResult(rejected = 1), repository.syncPending())
        assertEquals(0, repository.observePendingCount().first())
        assertEquals(1, repository.observeRejectedCount().first())

        repository.dismissRejected()
        assertEquals(0, repository.observeRejectedCount().first())
    }

    @Test
    fun `task already counted by the server leaves the queue silently`() = runTest {
        submitOffline()
        serverError = AppErrorKey.ALREADY_COMPLETED

        assertEquals(PendingSyncResult(), repository.syncPending())
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `server failure is retried a limited number of times`() = runTest {
        submitOffline()
        serverError = AppErrorKey.SERVER

        repeat(4) { assertTrue(repository.syncPending().retryLater) }
        assertEquals(PendingSyncResult(rejected = 1), repository.syncPending())
    }

    @Test
    fun `photo taken offline is stored, uploaded later and removed`() = runTest {
        uploadError = AppErrorKey.NETWORK
        assertTrue(repository.submitTaskWithPhoto("task-1", photo, "key-1").getOrThrow().pendingSync)
        assertArrayEquals(photo, proofs.files.values.single())

        uploadError = null
        assertEquals(PendingSyncResult(sent = 1), repository.syncPending())
        assertTrue(proofs.files.isEmpty())
    }

    @Test
    fun `uploaded photo is not uploaded again when the submission fails`() = runTest {
        uploadError = AppErrorKey.NETWORK
        repository.submitTaskWithPhoto("task-1", photo, "key-1")

        uploadError = null
        serverError = AppErrorKey.NETWORK
        assertTrue(repository.syncPending().retryLater)
        assertEquals("user-1/photo.jpg", dao.rows.value.single().proofUrl)
        assertNull(dao.rows.value.single().proofFile)

        uploadError = AppErrorKey.VALIDATION
        serverError = null
        assertEquals(1, repository.syncPending().sent)
    }

    @Test
    fun `refused online submission is reported, not queued`() = runTest {
        serverError = AppErrorKey.VALIDATION

        assertTrue(repository.submitTask("task-1", null, emptyMap(), "key-1").isFailure)
        assertTrue(dao.rows.value.isEmpty())
    }
}

private class FakeProofStore : PendingProofStore {
    val files = mutableMapOf<String, ByteArray>()

    override suspend fun save(name: String, bytes: ByteArray) {
        files[name] = bytes
    }

    override suspend fun read(name: String): ByteArray? = files[name]

    override suspend fun delete(name: String) {
        files.remove(name)
    }
}

private class FakePendingDao : PendingSubmissionDao {
    val rows = MutableStateFlow<List<PendingSubmissionEntity>>(emptyList())
    private var nextId = 1L

    private fun change(localId: Long, transform: (PendingSubmissionEntity) -> PendingSubmissionEntity) =
        rows.update { all -> all.map { if (it.localId == localId) transform(it) else it } }

    override suspend fun insert(entity: PendingSubmissionEntity): Long {
        val id = nextId++
        rows.update { it + entity.copy(localId = id) }
        return id
    }

    override suspend fun getPending(userId: String): List<PendingSubmissionEntity> =
        rows.value.filter { it.userId == userId && !it.rejected }

    override fun observePendingCount(userId: String): Flow<Int> =
        rows.map { all -> all.count { it.userId == userId && !it.rejected } }

    override fun observeRejectedCount(userId: String): Flow<Int> =
        rows.map { all -> all.count { it.userId == userId && it.rejected } }

    override suspend fun setUploadedProof(localId: Long, proofUrl: String) =
        change(localId) { it.copy(proofUrl = proofUrl, proofFile = null) }

    override suspend fun markFailed(localId: Long, error: String?) =
        change(localId) { it.copy(attempts = it.attempts + 1, lastError = error) }

    override suspend fun markRejected(localId: Long, error: String?) =
        change(localId) { it.copy(rejected = true, proofFile = null, lastError = error) }

    override suspend fun delete(localId: Long) = rows.update { all -> all.filterNot { it.localId == localId } }

    override suspend fun deleteRejected(userId: String) =
        rows.update { all -> all.filterNot { it.userId == userId && it.rejected } }
}
