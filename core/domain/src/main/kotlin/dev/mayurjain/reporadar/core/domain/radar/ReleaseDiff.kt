package dev.mayurjain.reporadar.core.domain.radar

import dev.mayurjain.reporadar.core.model.Release

object ReleaseDiff {
    /**
     * A release is "new" only if we had a baseline and GitHub now reports a different,
     * later release. The first check after following a repo just records the baseline,
     * so following 10 repos doesn't fire 10 notifications.
     */
    fun isNew(known: Release?, latest: Release?): Boolean {
        if (known == null || latest == null) return false
        return latest.id != known.id && latest.publishedAt.isAfter(known.publishedAt)
    }
}
