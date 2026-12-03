package dev.mayurjain.reporadar.core.data.repository

import androidx.room.withTransaction
import dev.mayurjain.reporadar.core.data.suspendRunCatching
import dev.mayurjain.reporadar.core.database.RepoRadarDatabase
import dev.mayurjain.reporadar.core.database.entity.WatchedRepoEntity
import dev.mayurjain.reporadar.core.database.entity.toEntity
import dev.mayurjain.reporadar.core.database.entity.toModel
import dev.mayurjain.reporadar.core.domain.radar.ReleaseDiff
import dev.mayurjain.reporadar.core.domain.repository.RadarRepository
import dev.mayurjain.reporadar.core.model.RadarError
import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.WatchedRepo
import dev.mayurjain.reporadar.core.network.GitHubDataSource
import dev.mayurjain.reporadar.core.network.LatestReleaseResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

internal class DefaultRadarRepository @Inject constructor(
    private val network: GitHubDataSource,
    private val db: RepoRadarDatabase,
    private val clock: Clock,
) : RadarRepository {

    private val watchDao = db.watchDao()
    private val releaseDao = db.releaseDao()

    /** Unseen releases first, then the most recent releases. */
    override fun observeWatched(): Flow<List<WatchedRepo>> = watchDao.observeAll().map { rows ->
        rows.mapNotNull { it.toModel() }.sortedWith(
            compareByDescending<WatchedRepo> { it.hasUnseenRelease }
                .thenByDescending { it.latestRelease?.publishedAt }
                .thenBy { it.repo.fullName.lowercase() },
        )
    }

    override fun observeIsWatched(fullName: String): Flow<Boolean> = watchDao.observeIsWatched(fullName)

    override suspend fun follow(repo: Repo) {
        val now = clock.instant()
        db.withTransaction {
            db.repoDao().upsertAll(listOf(repo.toEntity(now)))
            watchDao.upsert(
                WatchedRepoEntity(
                    fullName = repo.fullName,
                    repoId = repo.id,
                    addedAtMillis = now.toEpochMilli(),
                    latestReleaseId = null,
                    etag = null,
                    hasUnseenRelease = false,
                    lastCheckedAtMillis = null,
                ),
            )
        }
        // Record today's latest release as the baseline. If we're offline, the next check does it.
        suspendRunCatching { checkOne(watchDao.getAll().first { it.fullName == repo.fullName }) }
    }

    override suspend fun unfollow(fullName: String) = watchDao.delete(fullName)

    override suspend fun markSeen(fullName: String) = watchDao.markSeen(fullName)

    override suspend fun checkForNewReleases(): Result<List<Release>> = suspendRunCatching {
        val found = mutableListOf<Release>()
        for (watched in watchDao.getAll()) {
            try {
                checkOne(watched)?.let(found::add)
            } catch (e: RadarError.NotFound) {
                // Repo was deleted or made private; keep it so the user can decide.
            } catch (e: RadarError.Server) {
                // One flaky repo shouldn't stop the rest.
            } catch (e: RadarError) {
                // Offline or rate limited: stop, but keep what we already found.
                if (found.isEmpty()) throw e else break
            }
        }
        found
    }

    /** Returns the release if it's new since the last check. */
    private suspend fun checkOne(watched: WatchedRepoEntity): Release? {
        val now = clock.millis()
        return when (val result = network.latestRelease(watched.fullName, watched.etag)) {
            LatestReleaseResult.NotModified -> {
                watchDao.upsert(watched.copy(lastCheckedAtMillis = now))
                null
            }
            is LatestReleaseResult.Updated -> {
                val known = watched.latestReleaseId?.let { releaseDao.get(it) }?.toModel()
                val latest = result.release
                val isNew = ReleaseDiff.isNew(known, latest)
                db.withTransaction {
                    latest?.let { releaseDao.upsertAll(listOf(it.toEntity())) }
                    watchDao.upsert(
                        watched.copy(
                            latestReleaseId = latest?.id ?: watched.latestReleaseId,
                            etag = result.etag,
                            hasUnseenRelease = watched.hasUnseenRelease || isNew,
                            lastCheckedAtMillis = now,
                        ),
                    )
                }
                latest.takeIf { isNew }
            }
        }
    }
}
