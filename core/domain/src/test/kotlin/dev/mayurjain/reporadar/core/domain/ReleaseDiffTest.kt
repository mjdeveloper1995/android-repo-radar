package dev.mayurjain.reporadar.core.domain

import dev.mayurjain.reporadar.core.domain.radar.ReleaseDiff
import dev.mayurjain.reporadar.core.model.Release
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ReleaseDiffTest {
    private fun release(id: Long, date: String) =
        Release(id, "a/b", "v$id", null, null, Instant.parse(date), "https://github.com/a/b", false)

    private val old = release(1, "2026-11-01T00:00:00Z")
    private val newer = release(2, "2026-12-01T00:00:00Z")

    @Test fun `first check only records a baseline`() = assertFalse(ReleaseDiff.isNew(known = null, latest = newer))

    @Test fun `a later release is new`() = assertTrue(ReleaseDiff.isNew(old, newer))

    @Test fun `the same release is not new`() = assertFalse(ReleaseDiff.isNew(old, old))

    @Test fun `an older release becoming latest (deleted newer one) is not new`() = assertFalse(ReleaseDiff.isNew(newer, old))

    @Test fun `a repo with no releases is not new`() = assertFalse(ReleaseDiff.isNew(old, null))
}
