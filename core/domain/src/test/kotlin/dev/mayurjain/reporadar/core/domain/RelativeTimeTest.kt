package dev.mayurjain.reporadar.core.domain

import dev.mayurjain.reporadar.core.domain.format.RelativeTime
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class RelativeTimeTest {
    private val now = Instant.parse("2026-12-03T16:00:00Z")
    private fun ago(d: Duration) = RelativeTime.format(now.minus(d), now)

    @Test fun `recent times`() {
        assertEquals("just now", ago(Duration.ofSeconds(30)))
        assertEquals("12m ago", ago(Duration.ofMinutes(12)))
        assertEquals("5h ago", ago(Duration.ofHours(5)))
        assertEquals("yesterday", ago(Duration.ofHours(31)))
    }

    @Test fun `older times`() {
        assertEquals("8d ago", ago(Duration.ofDays(8)))
        assertEquals("3w ago", ago(Duration.ofDays(23)))
        assertEquals("6mo ago", ago(Duration.ofDays(200)))
        assertEquals("2y ago", ago(Duration.ofDays(800)))
    }

    @Test fun `times in the future (clock skew) read as just now`() {
        assertEquals("just now", RelativeTime.format(now.plusSeconds(90), now))
    }
}
