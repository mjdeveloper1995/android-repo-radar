package dev.mayurjain.reporadar.core.model

import java.time.Instant

/** A GitHub repository as the app shows it. Counts are exact; formatting happens in the UI. */
data class Repo(
    val id: Long,
    val fullName: String,
    val ownerLogin: String,
    val ownerAvatarUrl: String,
    val description: String?,
    val language: String?,
    val stars: Int,
    val forks: Int,
    val openIssues: Int,
    val license: String?,
    val topics: List<String>,
    val htmlUrl: String,
    val pushedAt: Instant?,
) {
    val name: String get() = fullName.substringAfter('/')
}
