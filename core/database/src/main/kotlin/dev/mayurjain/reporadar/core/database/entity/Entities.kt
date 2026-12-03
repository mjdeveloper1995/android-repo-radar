package dev.mayurjain.reporadar.core.database.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "repos", indices = [Index(value = ["fullName"], unique = true)])
data class RepoEntity(
    @PrimaryKey val id: Long,
    val fullName: String,
    val ownerLogin: String,
    val ownerAvatarUrl: String,
    val description: String?,
    val language: String?,
    val stars: Int,
    val forks: Int,
    val openIssues: Int,
    val license: String?,
    /** Comma-separated; GitHub topics can't contain commas. */
    val topics: String,
    val htmlUrl: String,
    val pushedAtMillis: Long?,
    val fetchedAtMillis: Long,
)

/** One row per result position, so a cached search replays in the same order offline. */
@Entity(
    tableName = "search_results",
    primaryKeys = ["queryKey", "position"],
    indices = [Index("repoId")],
)
data class SearchResultEntity(
    val queryKey: String,
    val position: Int,
    val repoId: Long,
)

/** Paging bookkeeping for one cached search. */
@Entity(tableName = "search_meta")
data class SearchMetaEntity(
    @PrimaryKey val queryKey: String,
    /** Null once GitHub has no more pages (or we hit its 1,000-result cap). */
    val nextPage: Int?,
    val totalCount: Int,
    val updatedAtMillis: Long,
)

@Entity(tableName = "watched_repos")
data class WatchedRepoEntity(
    @PrimaryKey val fullName: String,
    val repoId: Long,
    val addedAtMillis: Long,
    val latestReleaseId: Long?,
    /** Last ETag from /releases/latest, sent back as If-None-Match. */
    val etag: String?,
    val hasUnseenRelease: Boolean,
    val lastCheckedAtMillis: Long?,
)

@Entity(tableName = "releases", indices = [Index("repoFullName")])
data class ReleaseEntity(
    @PrimaryKey val id: Long,
    val repoFullName: String,
    val tagName: String,
    val name: String?,
    val body: String?,
    val publishedAtMillis: Long,
    val htmlUrl: String,
    val isPrerelease: Boolean,
)

data class WatchedWithDetails(
    @Embedded val watched: WatchedRepoEntity,
    @Relation(parentColumn = "repoId", entityColumn = "id")
    val repo: RepoEntity?,
    @Relation(parentColumn = "latestReleaseId", entityColumn = "id")
    val latestRelease: ReleaseEntity?,
)
