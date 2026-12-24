package uz.mahalla.beast.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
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
import uz.mahalla.beast.data.mapper.toDomain
import uz.mahalla.beast.data.sync.PendingSubmissionSyncWorker
import uz.mahalla.beast.domain.model.BeastStage
import uz.mahalla.beast.domain.model.PendingSubmission
import uz.mahalla.beast.domain.model.SubmissionStatus
import uz.mahalla.beast.domain.model.TaskFeed
import uz.mahalla.beast.domain.model.TaskSubmission
import uz.mahalla.beast.domain.model.TaskSubmitResult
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
    @ApplicationContext private val context: Context,
) : TaskRepository {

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
        val params = buildJsonObject {
            put("p_task_id", taskId)
            if (!proofUrl.isNullOrBlank()) put("p_proof_url", proofUrl)
            put("p_metadata", metadataJson)
            put("p_idempotency_key", key)
        }

        val network = safeSupabaseCall {
            val raw = gateway.rpcRaw("submit_task", params)
            json.decodeFromString<TaskSubmitResultDto>(raw).toDomain()
        }

        return network.fold(
            onSuccess = { Result.success(it) },
            onFailure = { error ->
                val appError = error as? AppError
                if (appError?.key == AppErrorKey.NETWORK || appError?.key == AppErrorKey.TIMEOUT) {
                    pendingDao.insert(
                        PendingSubmissionEntity(
                            taskId = taskId,
                            proofUrl = proofUrl,
                            metadataJson = metadataJson.toString(),
                            idempotencyKey = key,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    scheduleSync()
                    Result.success(
                        TaskSubmitResult(
                            submission = TaskSubmission(
                                id = "queued-$key",
                                taskId = taskId,
                                status = SubmissionStatus.PENDING,
                                proofUrl = proofUrl,
                                createdAt = Instant.now(),
                            ),
                            autoApproved = false,
                            pendingSync = true,
                        ),
                    )
                } else {
                    Result.failure(error)
                }
            },
        )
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

    override fun observePendingCount(): Flow<Int> = pendingDao.observeCount()

    override suspend fun pendingSubmissions(): List<PendingSubmission> = pendingDao.getAll().map { entity ->
        PendingSubmission(
            localId = entity.localId,
            taskId = entity.taskId,
            proofUrl = entity.proofUrl,
            metadataJson = entity.metadataJson,
            idempotencyKey = entity.idempotencyKey,
            createdAt = Instant.ofEpochMilli(entity.createdAt),
        )
    }

    override suspend fun syncPending(): Int {
        var synced = 0
        val items = pendingDao.getAll()
        for (item in items) {
            val metadata: JsonObject = runCatching { json.parseToJsonElement(item.metadataJson).jsonObject }
                .getOrElse { JsonObject(emptyMap()) }
            val params = buildJsonObject {
                put("p_task_id", item.taskId)
                item.proofUrl?.let { put("p_proof_url", it) }
                put("p_metadata", metadata)
                put("p_idempotency_key", item.idempotencyKey)
            }
            val result = safeSupabaseCall { gateway.rpcRaw("submit_task", params) }
            if (result.isSuccess) {
                pendingDao.delete(item.localId)
                synced++
                continue
            }
            val appError = result.exceptionOrNull() as? AppError
            when (appError?.key) {
                AppErrorKey.NETWORK, AppErrorKey.TIMEOUT -> return synced
                null, AppErrorKey.SERVER -> {
                    pendingDao.markFailed(item.localId, appError?.detail)
                    if (item.attempts >= MAX_ATTEMPTS) pendingDao.delete(item.localId)
                }

                else -> pendingDao.delete(item.localId)
            }
        }
        return synced
    }

    private fun decodeFeed(payload: String): TaskFeed? = runCatching {
        json.decodeFromString<TaskFeedDto>(payload).toDomain()
    }.getOrNull()

    private fun scheduleSync() {
        val request = OneTimeWorkRequestBuilder<PendingSubmissionSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            PendingSubmissionSyncWorker.WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    private companion object {
        const val MAX_ATTEMPTS = 5
    }
}
