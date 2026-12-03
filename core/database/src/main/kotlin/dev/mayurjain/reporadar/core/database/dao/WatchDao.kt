package dev.mayurjain.reporadar.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import dev.mayurjain.reporadar.core.database.entity.WatchedRepoEntity
import dev.mayurjain.reporadar.core.database.entity.WatchedWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchDao {
    @Transaction
    @Query("SELECT * FROM watched_repos ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<WatchedWithDetails>>

    @Query("SELECT * FROM watched_repos")
    suspend fun getAll(): List<WatchedRepoEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM watched_repos WHERE fullName = :fullName COLLATE NOCASE)")
    fun observeIsWatched(fullName: String): Flow<Boolean>

    @Upsert
    suspend fun upsert(entity: WatchedRepoEntity)

    @Query("DELETE FROM watched_repos WHERE fullName = :fullName COLLATE NOCASE")
    suspend fun delete(fullName: String)

    @Query("UPDATE watched_repos SET hasUnseenRelease = 0 WHERE fullName = :fullName COLLATE NOCASE")
    suspend fun markSeen(fullName: String)
}
