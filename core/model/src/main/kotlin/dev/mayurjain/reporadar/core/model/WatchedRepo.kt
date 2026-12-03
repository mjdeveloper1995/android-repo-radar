package dev.mayurjain.reporadar.core.model

import java.time.Instant

/** A repo on the user's radar, with the newest release we know about. */
data class WatchedRepo(
    val repo: Repo,
    val addedAt: Instant,
    val latestRelease: Release?,
    val hasUnseenRelease: Boolean,
    val lastCheckedAt: Instant?,
)
