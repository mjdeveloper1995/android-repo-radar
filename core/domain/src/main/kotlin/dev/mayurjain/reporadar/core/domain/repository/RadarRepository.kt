package dev.mayurjain.reporadar.core.domain.repository

import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.WatchedRepo
import kotlinx.coroutines.flow.Flow

/** Repos the user follows for new releases. */
interface RadarRepository {
    fun observeWatched(): Flow<List<WatchedRepo>>
    fun observeIsWatched(fullName: String): Flow<Boolean>

    suspend fun follow(repo: Repo)
    suspend fun unfollow(fullName: String)
    suspend fun markSeen(fullName: String)

    /**
     * Asks GitHub for the latest release of every followed repo, using ETags so unchanged
     * repos cost nothing against the rate limit. Returns the releases that are new.
     */
    suspend fun checkForNewReleases(): Result<List<Release>>
}
