package dev.mayurjain.reporadar.core.domain.repository

import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import kotlinx.coroutines.flow.Flow

interface RepoDetailsRepository {
    fun observeRepo(fullName: String): Flow<Repo?>
    fun observeReleases(fullName: String): Flow<List<Release>>

    /** Fetches the repo and its recent releases. Cached data stays on screen if this fails. */
    suspend fun refresh(fullName: String): Result<Unit>
}
