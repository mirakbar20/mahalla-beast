package uz.mahalla.beast.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        DashboardCacheEntity::class,
        TaskFeedCacheEntity::class,
        PendingSubmissionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MahallaBeastDatabase : RoomDatabase() {
    abstract fun dashboardDao(): DashboardDao
    abstract fun taskFeedDao(): TaskFeedDao
    abstract fun pendingSubmissionDao(): PendingSubmissionDao
}
