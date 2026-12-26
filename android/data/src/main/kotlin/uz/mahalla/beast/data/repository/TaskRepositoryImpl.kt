package uz.mahalla.beast.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.database.PendingSubmissionDao
import uz.mahalla.beast.core.database.PendingSubmissionEntity
import uz.mahalla.beast.core.database.TaskFeedCacheEntity
import uz.mahalla.beast.core.database.TaskFeedDao
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.dto.SubmissionsPageDto
import uz.mahalla.beast.core.network.dto.TaskFeedDto
import uz.mahalla.beast.core.network.dto.TaskSubmitResultDto
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.core.network.toAppError
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.data.sync.PendingProofStore
import uz.mahalla.beast.data.sync.PendingSyncScheduler
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.PendingSyncResult
import uz.mahalla.beast.domain.model.SubmissionStatus
import uz.mahalla.beast.domain.model.TaskFeed
import uz.mahalla.beast.domain.model.TaskSubmission
import uz.mahalla.beast.domain.model.TaskSubmitResult
import uz.mahalla.beast.domain.repository.ProofUploadRepository
import uz.mahalla.beast.domain.repository.TaskRepository
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val gateway: SupabaseGateway,
    private val json: Json,
    private val taskFeedDao: TaskFeedDao,
    private val pendingDao: PendingSubmissionDao,
    private val proofUpload: ProofUploadRepository,
    private val proofStore: PendingProofStore,
    private val syncScheduler: PendingSyncScheduler,
) : TaskRepository {

    private val syncMutex = Mutex()

    override suspend fun getFeed(districtId: String, forceRefresh: Boolean): Result<TaskFeed> {
        val cached = taskFeedDao.get(districtId)
        if (!forceRefresh && cached != null) {
            decodeFeed(cached.payload)?.let { return Result.success(it) }
        }
        return safeSupabaseCall {
            val raw = gateway.rpcRaw(
                "get_tasks_feed",
                buildJsonObject { put("p_district_id", districtId) },
            )
            val feed = json.decodeFromString<TaskFeedDto>(raw).toDomain()
            taskFeedDao.upsert(
                TaskFeedCacheEntity(
                    districtId = districtId,
                    payload = raw,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            feed
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { error ->
                val fallback = cached?.let { decodeFeed(it.payload) }
                if (fallback != null) Result.success(fallback) else Result.failure(error)
            },
        )
    }

    override suspend fun submitTask(
        taskId: String,
        proofUrl: String?,
        metadata: Map<String, String>,
        idempotencyKey: String?,
    ): Result<TaskSubmitResult> {
        val key = idempotencyKey ?: UUID.randomUUID().toString()
        val metadataJson = buildJsonObject {
            metadata.forEach { (name, value) -> put(name, value) }
        }
        return safeSupabaseCall {
            val raw = gateway.rpcRaw("submit_task", submitParams(taskId, proofUrl, metadataJson, key))
            json.decodeFromString<TaskSubmitResultDto>(raw).toDomain()
        }.recoverOffline { userId ->
            enqueue(
                PendingSubmissionEntity(
                    userId = userId,
                    taskId = taskId,
                    proofUrl = proofUrl,
                    metadataJson = metadataJson.toString(),
                    idempotencyKey = key,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun submitTaskWithPhoto(
        taskId: String,
        jpegBytes: ByteArray,
        idempotencyKey: String,
    ): Result<TaskSubmitResult> = proofUpload.uploadTaskProof(jpegBytes).fold(
        onSuccess = { proofUrl -> submitTask(taskId, proofUrl, emptyMap(), idempotencyKey) },
        onFailure = { error ->
            Result.failure<TaskSubmitResult>(error).recoverOffline { userId ->
                val fileName = "$idempotencyKey.jpg"
                proofStore.save(fileName, jpegBytes)
                enqueue(
                    PendingSubmissionEntity(
                        userId = userId,
                        taskId = taskId,
                        proofFile = fileName,
                        idempotencyKey = idempotencyKey,
                        createdAt = System.currentTimeMillis(),
                    ),
                )
            }
        },
    )

    private suspend fun Result<TaskSubmitResult>.recoverOffline(
        queue: suspend (userId: String) -> TaskSubmitResult,
    ): Result<TaskSubmitResult> {
        val error = exceptionOrNull() ?: return this
        if (error.toAppError().key !in WAIT_FOR_CONNECTION) return this
        val userId = gateway.currentUserId() ?: return this
        return safeSupabaseCall { queue(userId) }
    }

    private suspend fun enqueue(entity: PendingSubmissionEntity): TaskSubmitResult {
        pendingDao.insert(entity)
        syncScheduler.schedule()
        return TaskSubmitResult(
            submission = TaskSubmission(
                id = "queued-${entity.idempotencyKey}",
                taskId = entity.taskId,
                status = SubmissionStatus.PENDING,
                proofUrl = entity.proofUrl,
                createdAt = Instant.now(),
            ),
            autoApproved = false,
            pendingSync = true,
        )
    }

    private fun submitParams(
        taskId: String,
        proofUrl: String?,
        metadata: JsonObject,
        idempotencyKey: String,
    ): JsonObject = buildJsonObject {
        put("p_task_id", taskId)
        if (!proofUrl.isNullOrBlank()) put("p_proof_url", proofUrl)
        put("p_metadata", metadata)
        put("p_idempotency_key", idempotencyKey)
    }

    override suspend fun getMySubmissions(limit: Int, offset: Int): Result<List<TaskSubmission>> = safeSupabaseCall {
        val raw = gateway.rpcRaw(
            "get_my_submissions",
            buildJsonObject {
                put("p_limit", limit)
                put("p_offset", offset)
            },
        )
        json.decodeFromString<SubmissionsPageDto>(raw).toDomain()
    }

    override fun observePendingCount(): Flow<Int> = countForCurrentUser(pendingDao::observePendingCount)

    override fun observeRejectedCount(): Flow<Int> = countForCurrentUser(pendingDao::observeRejectedCount)

    private fun countForCurrentUser(observe: (String) -> Flow<Int>): Flow<Int> = flow {
        val userId = gateway.currentUserId()
        if (userId == null) emit(0) else emitAll(observe(userId))
    }

    override suspend fun dismissRejected() {
        gateway.currentUserId()?.let { pendingDao.deleteRejected(it) }
    }

    override suspend fun syncPending(): PendingSyncResult = syncMutex.withLock {
        val userId = gateway.currentUserId() ?: return@withLock PendingSyncResult()
        var result = PendingSyncResult()
        for (item in pendingDao.getPending(userId)) {
            val error = send(item).exceptionOrNull()?.toAppError()
            when {
                error == null -> {
                    pendingDao.delete(item.localId)
                    result = result.copy(sent = result.sent + 1)
                }

                error.key in WAIT_FOR_CONNECTION || error.key == AppErrorKey.RATE_LIMITED ->
                    return@withLock result.copy(retryLater = true)

                // Already counted by the server for this period, so there is nothing to tell the user.
                error.key == AppErrorKey.ALREADY_COMPLETED -> remove(item)

                error.key in MAY_BE_TEMPORARY && item.attempts + 1 < MAX_ATTEMPTS -> {
                    pendingDao.markFailed(item.localId, error.key.name)
                    result = result.copy(retryLater = true)
                }

                else -> {
                    pendingDao.markRejected(item.localId, error.key.name)
                    item.proofFile?.let { proofStore.delete(it) }
                    result = result.copy(rejected = result.rejected + 1)
                }
            }
        }
        result
    }

    private suspend fun send(item: PendingSubmissionEntity): Result<Unit> = safeSupabaseCall {
        val proofUrl = item.proofUrl ?: item.proofFile?.let { uploadQueuedPhoto(item.localId, it) }
        val metadata = runCatching { json.parseToJsonElement(item.metadataJson).jsonObject }
            .getOrElse { JsonObject(emptyMap()) }
        gateway.rpcRaw("submit_task", submitParams(item.taskId, proofUrl, metadata, item.idempotencyKey))
        Unit
    }

    private suspend fun uploadQueuedPhoto(localId: Long, fileName: String): String {
        val bytes = proofStore.read(fileName)
            ?: throw AppError(AppErrorKey.VALIDATION, "queued photo is missing")
        val proofUrl = proofUpload.uploadTaskProof(bytes).getOrThrow()
        pendingDao.setUploadedProof(localId, proofUrl)
        proofStore.delete(fileName)
        return proofUrl
    }

    private suspend fun remove(item: PendingSubmissionEntity) {
        pendingDao.delete(item.localId)
        item.proofFile?.let { proofStore.delete(it) }
    }

    private fun decodeFeed(payload: String): TaskFeed? = runCatching {
        json.decodeFromString<TaskFeedDto>(payload).toDomain()
    }.getOrNull()

    private companion object {
        const val MAX_ATTEMPTS = 5

        /** UNAUTHORIZED is here because an offline device cannot refresh an expired token. */
        val WAIT_FOR_CONNECTION = setOf(AppErrorKey.NETWORK, AppErrorKey.TIMEOUT, AppErrorKey.UNAUTHORIZED)
        val MAY_BE_TEMPORARY = setOf(AppErrorKey.SERVER, AppErrorKey.UNKNOWN)
    }
}
