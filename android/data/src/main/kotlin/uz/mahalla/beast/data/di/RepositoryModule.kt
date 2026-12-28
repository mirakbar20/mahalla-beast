package uz.mahalla.beast.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import uz.mahalla.beast.data.repository.BeastRepositoryImpl
import uz.mahalla.beast.data.repository.BillingRepositoryImpl
import uz.mahalla.beast.data.repository.DistrictRepositoryImpl
import uz.mahalla.beast.data.repository.EventRepositoryImpl
import uz.mahalla.beast.data.repository.GeographyRepositoryImpl
import uz.mahalla.beast.data.repository.GuestRepositoryImpl
import uz.mahalla.beast.data.repository.InventoryRepositoryImpl
import uz.mahalla.beast.data.repository.LiveUpdatesRepositoryImpl
import uz.mahalla.beast.data.repository.PreferencesRepositoryImpl
import uz.mahalla.beast.data.repository.ProofUploadRepositoryImpl
import uz.mahalla.beast.data.repository.PushRepositoryImpl
import uz.mahalla.beast.data.repository.RankingRepositoryImpl
import uz.mahalla.beast.data.repository.ReportRepositoryImpl
import uz.mahalla.beast.data.repository.SupabaseAuthRepository
import uz.mahalla.beast.data.repository.TaskRepositoryImpl
import uz.mahalla.beast.data.repository.UserRepositoryImpl
import uz.mahalla.beast.data.sync.FilePendingProofStore
import uz.mahalla.beast.data.sync.PendingProofStore
import uz.mahalla.beast.data.sync.PendingSyncScheduler
import uz.mahalla.beast.data.sync.WorkManagerPendingSyncScheduler
import uz.mahalla.beast.domain.repository.AuthRepository
import uz.mahalla.beast.domain.repository.BeastRepository
import uz.mahalla.beast.domain.repository.BillingRepository
import uz.mahalla.beast.domain.repository.DistrictRepository
import uz.mahalla.beast.domain.repository.EventRepository
import uz.mahalla.beast.domain.repository.GeographyRepository
import uz.mahalla.beast.domain.repository.GuestRepository
import uz.mahalla.beast.domain.repository.InventoryRepository
import uz.mahalla.beast.domain.repository.LiveUpdatesRepository
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.repository.ProofUploadRepository
import uz.mahalla.beast.domain.repository.PushRepository
import uz.mahalla.beast.domain.repository.RankingRepository
import uz.mahalla.beast.domain.repository.ReportRepository
import uz.mahalla.beast.domain.repository.TaskRepository
import uz.mahalla.beast.domain.repository.UserRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: SupabaseAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds
    @Singleton
    abstract fun bindGeographyRepository(impl: GeographyRepositoryImpl): GeographyRepository

    @Binds
    @Singleton
    abstract fun bindDistrictRepository(impl: DistrictRepositoryImpl): DistrictRepository

    @Binds
    @Singleton
    abstract fun bindBeastRepository(impl: BeastRepositoryImpl): BeastRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindRankingRepository(impl: RankingRepositoryImpl): RankingRepository

    @Binds
    @Singleton
    abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository

    @Binds
    @Singleton
    abstract fun bindInventoryRepository(impl: InventoryRepositoryImpl): InventoryRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindProofUploadRepository(impl: ProofUploadRepositoryImpl): ProofUploadRepository

    @Binds
    @Singleton
    abstract fun bindBillingRepository(impl: BillingRepositoryImpl): BillingRepository

    @Binds
    @Singleton
    abstract fun bindPushRepository(impl: PushRepositoryImpl): PushRepository

    @Binds
    @Singleton
    abstract fun bindGuestRepository(impl: GuestRepositoryImpl): GuestRepository

    @Binds
    @Singleton
    abstract fun bindReportRepository(impl: ReportRepositoryImpl): ReportRepository

    @Binds
    @Singleton
    abstract fun bindLiveUpdatesRepository(impl: LiveUpdatesRepositoryImpl): LiveUpdatesRepository

    @Binds
    abstract fun bindPendingProofStore(impl: FilePendingProofStore): PendingProofStore

    @Binds
    abstract fun bindPendingSyncScheduler(impl: WorkManagerPendingSyncScheduler): PendingSyncScheduler
}
