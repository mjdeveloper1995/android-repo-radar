package dev.mayurjain.reporadar.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import dev.mayurjain.reporadar.core.database.dao.ReleaseDao
import dev.mayurjain.reporadar.core.database.dao.RepoDao
import dev.mayurjain.reporadar.core.database.dao.SearchDao
import dev.mayurjain.reporadar.core.database.dao.WatchDao
import dev.mayurjain.reporadar.core.database.entity.ReleaseEntity
import dev.mayurjain.reporadar.core.database.entity.RepoEntity
import dev.mayurjain.reporadar.core.database.entity.SearchMetaEntity
import dev.mayurjain.reporadar.core.database.entity.SearchResultEntity
import dev.mayurjain.reporadar.core.database.entity.WatchedRepoEntity

@Database(
    entities = [
        RepoEntity::class,
        SearchResultEntity::class,
        SearchMetaEntity::class,
        WatchedRepoEntity::class,
        ReleaseEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class RepoRadarDatabase : RoomDatabase() {
    abstract fun repoDao(): RepoDao
    abstract fun searchDao(): SearchDao
    abstract fun watchDao(): WatchDao
    abstract fun releaseDao(): ReleaseDao
}
