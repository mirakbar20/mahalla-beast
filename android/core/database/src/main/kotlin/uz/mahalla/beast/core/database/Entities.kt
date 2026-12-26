package uz.mahalla.beast.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Last known profile, settings and district of an account, so that the app opens without a connection. */
@Entity(tableName = "account_context_cache")
data class AccountContextEntity(
    @PrimaryKey val userId: String,
    val payload: String,
    val updatedAt: Long,
)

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
    /** Account that did the task. A queued submission is never sent on behalf of another account. */
    val userId: String,
    val taskId: String,
    val proofUrl: String? = null,
    /** Local photo that still has to be uploaded; null once [proofUrl] is known. */
    val proofFile: String? = null,
    val metadataJson: String = "{}",
    val idempotencyKey: String,
    val createdAt: Long,
    val attempts: Int = 0,
    val lastError: String? = null,
    /** The server refused the submission for good. Kept until the user has seen it. */
    @ColumnInfo(defaultValue = "0") val rejected: Boolean = false,
)
