package dev.mayurjain.reporadar.core.model

import java.time.Instant

data class Release(
    val id: Long,
    val repoFullName: String,
    val tagName: String,
    val name: String?,
    val body: String?,
    val publishedAt: Instant,
    val htmlUrl: String,
    val isPrerelease: Boolean,
) {
    /** Release titles are often empty or just repeat the tag. */
    val title: String get() = name?.takeIf { it.isNotBlank() } ?: tagName
}
