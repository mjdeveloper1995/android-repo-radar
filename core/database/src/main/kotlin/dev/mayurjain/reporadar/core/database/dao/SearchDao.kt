package dev.mayurjain.reporadar.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import dev.mayurjain.reporadar.core.database.entity.SearchMetaEntity
import dev.mayurjain.reporadar.core.database.entity.SearchResultEntity

@Dao
interface SearchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResults(results: List<SearchResultEntity>)

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM search_results WHERE queryKey = :queryKey")
    suspend fun nextPosition(queryKey: String): Int

    @Query("SELECT repoId FROM search_results WHERE queryKey = :queryKey")
    suspend fun repoIds(queryKey: String): List<Long>

    @Query("DELETE FROM search_results WHERE queryKey = :queryKey")
    suspend fun clearResults(queryKey: String)

    @Upsert
    suspend fun upsertMeta(meta: SearchMetaEntity)

    @Query("SELECT * FROM search_meta WHERE queryKey = :queryKey")
    suspend fun meta(queryKey: String): SearchMetaEntity?
}
