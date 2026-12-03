package dev.mayurjain.reporadar.core.database.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.mayurjain.reporadar.core.database.RepoRadarDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): RepoRadarDatabase =
        Room.databaseBuilder(context, RepoRadarDatabase::class.java, "repo-radar.db").build()

    @Provides fun repoDao(db: RepoRadarDatabase) = db.repoDao()
    @Provides fun searchDao(db: RepoRadarDatabase) = db.searchDao()
    @Provides fun watchDao(db: RepoRadarDatabase) = db.watchDao()
    @Provides fun releaseDao(db: RepoRadarDatabase) = db.releaseDao()
}
