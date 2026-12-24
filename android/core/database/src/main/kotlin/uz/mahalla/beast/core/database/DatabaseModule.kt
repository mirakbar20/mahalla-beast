package uz.mahalla.beast.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MahallaBeastDatabase =
        Room.databaseBuilder(context, MahallaBeastDatabase::class.java, "mahalla_beast.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideDashboardDao(database: MahallaBeastDatabase): DashboardDao = database.dashboardDao()

    @Provides
    fun provideTaskFeedDao(database: MahallaBeastDatabase): TaskFeedDao = database.taskFeedDao()

    @Provides
    fun providePendingSubmissionDao(database: MahallaBeastDatabase): PendingSubmissionDao = database.pendingSubmissionDao()
}
