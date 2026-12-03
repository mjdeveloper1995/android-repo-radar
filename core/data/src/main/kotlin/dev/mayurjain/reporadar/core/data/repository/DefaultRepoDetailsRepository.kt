package dev.mayurjain.reporadar.core.data.repository

import dev.mayurjain.reporadar.core.data.suspendRunCatching
import dev.mayurjain.reporadar.core.database.dao.ReleaseDao
import dev.mayurjain.reporadar.core.database.dao.RepoDao
import dev.mayurjain.reporadar.core.database.entity.toEntity
import dev.mayurjain.reporadar.core.database.entity.toModel
import dev.mayurjain.reporadar.core.domain.repository.RepoDetailsRepository
import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.network.GitHubDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

internal class DefaultRepoDetailsRepository @Inject constructor(
    private val network: GitHubDataSource,
    private val repoDao: RepoDao,
    private val releaseDao: ReleaseDao,
    private val clock: Clock,
) : RepoDetailsRepository {

    override fun observeRepo(fullName: String): Flow<Repo?> = repoDao.observe(fullName).map { it?.toModel() }

    override fun observeReleases(fullName: String): Flow<List<Release>> =
        releaseDao.observeForRepo(fullName).map { list -> list.map { it.toModel() } }

    override suspend fun refresh(fullName: String): Result<Unit> = suspendRunCatching {
        val repo = network.repository(fullName)
        repoDao.upsertAll(listOf(repo.toEntity(clock.instant())))
        // Use the canonical name GitHub returns, in case the repo was renamed or the case differs.
        releaseDao.upsertAll(network.releases(repo.fullName).map { it.toEntity() })
    }
}
