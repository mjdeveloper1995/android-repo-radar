package dev.mayurjain.reporadar.core.network.model

import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class SearchResponseDto(
    @SerialName("total_count") val totalCount: Int,
    @SerialName("incomplete_results") val incompleteResults: Boolean = false,
    val items: List<RepoDto>,
)

@Serializable
data class OwnerDto(
    val login: String,
    @SerialName("avatar_url") val avatarUrl: String,
)

@Serializable
data class LicenseDto(
    @SerialName("spdx_id") val spdxId: String? = null,
    val name: String? = null,
)

@Serializable
data class RepoDto(
    val id: Long,
    @SerialName("full_name") val fullName: String,
    val owner: OwnerDto,
    val description: String? = null,
    val language: String? = null,
    @SerialName("stargazers_count") val stars: Int = 0,
    @SerialName("forks_count") val forks: Int = 0,
    @SerialName("open_issues_count") val openIssues: Int = 0,
    val license: LicenseDto? = null,
    val topics: List<String> = emptyList(),
    @SerialName("html_url") val htmlUrl: String,
    @SerialName("pushed_at") val pushedAt: String? = null,
)

@Serializable
data class ReleaseDto(
    val id: Long,
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("html_url") val htmlUrl: String,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
)

fun RepoDto.toModel() = Repo(
    id = id,
    fullName = fullName,
    ownerLogin = owner.login,
    ownerAvatarUrl = owner.avatarUrl,
    description = description?.trim()?.takeIf { it.isNotEmpty() },
    language = language,
    stars = stars,
    forks = forks,
    openIssues = openIssues,
    // GitHub reports "NOASSERTION" for licenses it can't classify.
    license = license?.spdxId?.takeIf { it != "NOASSERTION" } ?: license?.name?.takeIf { it != "Other" },
    topics = topics,
    htmlUrl = htmlUrl,
    pushedAt = pushedAt?.let(Instant::parse),
)

fun ReleaseDto.toModel(repoFullName: String) = Release(
    id = id,
    repoFullName = repoFullName,
    tagName = tagName,
    name = name,
    body = body,
    publishedAt = Instant.parse(publishedAt ?: createdAt ?: "1970-01-01T00:00:00Z"),
    htmlUrl = htmlUrl,
    isPrerelease = prerelease,
)
