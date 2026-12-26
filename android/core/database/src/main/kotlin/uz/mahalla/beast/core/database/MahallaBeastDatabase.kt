package uz.mahalla.beast.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AccountContextEntity::class,
        DashboardCacheEntity::class,
        TaskFeedCacheEntity::class,
        PendingSubmissionEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class MahallaBeastDatabase : RoomDatabase() {
    abstract fun accountContextDao(): AccountContextDao
    abstract fun dashboardDao(): DashboardDao
    abstract fun taskFeedDao(): TaskFeedDao
    abstract fun pendingSubmissionDao(): PendingSubmissionDao
}

/**
 * Queued submissions get an owner and a local photo. Rows of version 1 have no known owner, so they cannot be
 * sent safely, and the cached payloads may belong to another account: both are dropped.
 */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE pending_submissions")
        db.execSQL(
            """
            CREATE TABLE pending_submissions (
                localId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                userId TEXT NOT NULL,
                taskId TEXT NOT NULL,
                proofUrl TEXT,
                proofFile TEXT,
                metadataJson TEXT NOT NULL,
                idempotencyKey TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                attempts INTEGER NOT NULL,
                lastError TEXT,
                rejected INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL("DELETE FROM dashboard_cache")
        db.execSQL("DELETE FROM task_feed_cache")
    }
}

internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE account_context_cache (
                userId TEXT NOT NULL PRIMARY KEY,
                payload TEXT NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}
