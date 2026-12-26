package uz.mahalla.beast.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountContextDao {
    @Query("SELECT * FROM account_context_cache WHERE userId = :userId")
    suspend fun get(userId: String): AccountContextEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AccountContextEntity)

    @Query("DELETE FROM account_context_cache")
    suspend fun clear()
}

@Dao
interface DashboardDao {
    @Query("SELECT * FROM dashboard_cache WHERE districtId = :districtId")
    suspend fun get(districtId: String): DashboardCacheEntity?

    @Query("SELECT * FROM dashboard_cache WHERE districtId = :districtId")
    fun observe(districtId: String): Flow<DashboardCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DashboardCacheEntity)

    @Query("DELETE FROM dashboard_cache")
    suspend fun clear()
}

@Dao
interface TaskFeedDao {
    @Query("SELECT * FROM task_feed_cache WHERE districtId = :districtId")
    suspend fun get(districtId: String): TaskFeedCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TaskFeedCacheEntity)

    @Query("DELETE FROM task_feed_cache")
    suspend fun clear()
}

@Dao
interface PendingSubmissionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PendingSubmissionEntity): Long

    @Query("SELECT * FROM pending_submissions WHERE userId = :userId AND rejected = 0 ORDER BY createdAt ASC")
    suspend fun getPending(userId: String): List<PendingSubmissionEntity>

    @Query("SELECT COUNT(*) FROM pending_submissions WHERE userId = :userId AND rejected = 0")
    fun observePendingCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_submissions WHERE userId = :userId AND rejected = 1")
    fun observeRejectedCount(userId: String): Flow<Int>

    @Query("UPDATE pending_submissions SET proofUrl = :proofUrl, proofFile = NULL WHERE localId = :localId")
    suspend fun setUploadedProof(localId: Long, proofUrl: String)

    @Query("UPDATE pending_submissions SET attempts = attempts + 1, lastError = :error WHERE localId = :localId")
    suspend fun markFailed(localId: Long, error: String?)

    @Query("UPDATE pending_submissions SET rejected = 1, proofFile = NULL, lastError = :error WHERE localId = :localId")
    suspend fun markRejected(localId: Long, error: String?)

    @Query("DELETE FROM pending_submissions WHERE localId = :localId")
    suspend fun delete(localId: Long)

    @Query("DELETE FROM pending_submissions WHERE userId = :userId AND rejected = 1")
    suspend fun deleteRejected(userId: String)
}
