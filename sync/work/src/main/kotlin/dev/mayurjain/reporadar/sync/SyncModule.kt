package dev.mayurjain.reporadar.sync

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.mayurjain.reporadar.core.domain.repository.SyncScheduler

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SyncModule {
    @Binds abstract fun scheduler(impl: WorkManagerSyncScheduler): SyncScheduler
}
