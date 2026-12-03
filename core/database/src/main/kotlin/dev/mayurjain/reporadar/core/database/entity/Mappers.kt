package dev.mayurjain.reporadar.core.database.entity

import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.WatchedRepo
import java.time.Instant

fun Repo.toEntity(fetchedAt: Instant) = RepoEntity(
    id = id,
    fullName = fullName,
    ownerLogin = ownerLogin,
    ownerAvatarUrl = ownerAvatarUrl,
    description = description,
    language = language,
    stars = stars,
    forks = forks,
    openIssues = openIssues,
    license = license,
    topics = topics.joinToString(","),
    htmlUrl = htmlUrl,
    pushedAtMillis = pushedAt?.toEpochMilli(),
    fetchedAtMillis = fetchedAt.toEpochMilli(),
)

fun RepoEntity.toModel() = Repo(
    id = id,
    fullName = fullName,
    ownerLogin = ownerLogin,
    ownerAvatarUrl = ownerAvatarUrl,
    description = description,
    language = language,
    stars = stars,
    forks = forks,
    openIssues = openIssues,
    license = license,
    topics = topics.split(',').filter { it.isNotBlank() },
    htmlUrl = htmlUrl,
    pushedAt = pushedAtMillis?.let(Instant::ofEpochMilli),
)

fun Release.toEntity() = ReleaseEntity(
    id = id,
    repoFullName = repoFullName,
    tagName = tagName,
    name = name,
    body = body,
    publishedAtMillis = publishedAt.toEpochMilli(),
    htmlUrl = htmlUrl,
    isPrerelease = isPrerelease,
)

fun ReleaseEntity.toModel() = Release(
    id = id,
    repoFullName = repoFullName,
    tagName = tagName,
    name = name,
    body = body,
    publishedAt = Instant.ofEpochMilli(publishedAtMillis),
    htmlUrl = htmlUrl,
    isPrerelease = isPrerelease,
)

fun WatchedWithDetails.toModel(): WatchedRepo? = repo?.let {
    WatchedRepo(
        repo = it.toModel(),
        addedAt = Instant.ofEpochMilli(watched.addedAtMillis),
        latestRelease = latestRelease?.toModel(),
        hasUnseenRelease = watched.hasUnseenRelease,
        lastCheckedAt = watched.lastCheckedAtMillis?.let(Instant::ofEpochMilli),
    )
}
