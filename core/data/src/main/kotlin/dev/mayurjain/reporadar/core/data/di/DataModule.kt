package dev.mayurjain.reporadar.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.mayurjain.reporadar.core.data.repository.DataStorePreferencesRepository
import dev.mayurjain.reporadar.core.data.repository.DefaultRadarRepository
import dev.mayurjain.reporadar.core.data.repository.DefaultRepoDetailsRepository
import dev.mayurjain.reporadar.core.data.search.OfflineFirstSearchRepository
import dev.mayurjain.reporadar.core.domain.repository.PreferencesRepository
import dev.mayurjain.reporadar.core.domain.repository.RadarRepository
import dev.mayurjain.reporadar.core.domain.repository.RepoDetailsRepository
import dev.mayurjain.reporadar.core.domain.repository.SearchRepository
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds internal abstract fun search(impl: OfflineFirstSearchRepository): SearchRepository
    @Binds internal abstract fun details(impl: DefaultRepoDetailsRepository): RepoDetailsRepository
    @Binds @Singleton internal abstract fun radar(impl: DefaultRadarRepository): RadarRepository
    @Binds @Singleton internal abstract fun preferences(impl: DataStorePreferencesRepository): PreferencesRepository

    companion object {
        @Provides
        @Singleton
        fun clock(): Clock = Clock.systemUTC()

        @Provides
        @Singleton
        fun dataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
    }
}
