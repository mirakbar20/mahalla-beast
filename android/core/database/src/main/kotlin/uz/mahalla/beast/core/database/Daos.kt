package uz.mahalla.beast.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DashboardDao {
    @Query("SELECT * FROM dashboard_cache WHERE districtId = :districtId")
    suspend fun get(districtId: String): DashboardCacheEntity?

    @Query("SELECT * FROM dashboard_cache WHERE districtId = :districtId")
    fun observe(districtId: String): Flow<DashboardCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DashboardCacheEntity)
}

@Dao
interface TaskFeedDao {
    @Query("SELECT * FROM task_feed_cache WHERE districtId = :districtId")
    suspend fun get(districtId: String): TaskFeedCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TaskFeedCacheEntity)
}

@Dao
interface PendingSubmissionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PendingSubmissionEntity): Long

    @Query("SELECT * FROM pending_submissions ORDER BY createdAt ASC")
    suspend fun getAll(): List<PendingSubmissionEntity>

    @Query("SELECT COUNT(*) FROM pending_submissions")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM pending_submissions WHERE localId = :localId")
    suspend fun delete(localId: Long)

    @Query("UPDATE pending_submissions SET attempts = attempts + 1, lastError = :error WHERE localId = :localId")
    suspend fun markFailed(localId: Long, error: String?)
}
