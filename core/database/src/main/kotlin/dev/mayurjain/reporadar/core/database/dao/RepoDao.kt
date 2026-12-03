package dev.mayurjain.reporadar.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.mayurjain.reporadar.core.database.entity.RepoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RepoDao {
    @Upsert
    suspend fun upsertAll(repos: List<RepoEntity>)

    @Query("SELECT * FROM repos WHERE fullName = :fullName COLLATE NOCASE")
    fun observe(fullName: String): Flow<RepoEntity?>

    @Query("SELECT * FROM repos WHERE fullName = :fullName COLLATE NOCASE")
    suspend fun get(fullName: String): RepoEntity?

    /** Room invalidates this source whenever `repos` or `search_results` change. */
    @Query(
        """
        SELECT repos.* FROM search_results
        INNER JOIN repos ON repos.id = search_results.repoId
        WHERE search_results.queryKey = :queryKey
        ORDER BY search_results.position
        """,
    )
    fun pagingSource(queryKey: String): PagingSource<Int, RepoEntity>

    /** Drops repos no cached search or radar entry points to any more. */
    @Query(
        """
        DELETE FROM repos WHERE fetchedAtMillis < :olderThanMillis
        AND id NOT IN (SELECT repoId FROM search_results)
        AND id NOT IN (SELECT repoId FROM watched_repos)
        """,
    )
    suspend fun deleteOrphans(olderThanMillis: Long): Int
}
