package uz.mahalla.beast.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dashboard_cache")
data class DashboardCacheEntity(
    @PrimaryKey val districtId: String,
    val payload: String,
    val updatedAt: Long,
)

@Entity(tableName = "task_feed_cache")
data class TaskFeedCacheEntity(
    @PrimaryKey val districtId: String,
    val payload: String,
    val updatedAt: Long,
)

@Entity(tableName = "pending_submissions")
data class PendingSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val taskId: String,
    val proofUrl: String? = null,
    val metadataJson: String = "{}",
    val idempotencyKey: String,
    val createdAt: Long,
    val attempts: Int = 0,
    val lastError: String? = null,
)
