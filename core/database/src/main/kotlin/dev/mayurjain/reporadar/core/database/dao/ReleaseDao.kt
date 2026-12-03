package dev.mayurjain.reporadar.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.mayurjain.reporadar.core.database.entity.ReleaseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReleaseDao {
    @Upsert
    suspend fun upsertAll(releases: List<ReleaseEntity>)

    @Query("SELECT * FROM releases WHERE repoFullName = :fullName COLLATE NOCASE ORDER BY publishedAtMillis DESC LIMIT :limit")
    fun observeForRepo(fullName: String, limit: Int = 10): Flow<List<ReleaseEntity>>

    @Query("SELECT * FROM releases WHERE id = :id")
    suspend fun get(id: Long): ReleaseEntity?
}
