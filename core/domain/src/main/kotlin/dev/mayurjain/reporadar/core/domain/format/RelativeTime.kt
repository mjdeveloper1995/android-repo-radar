package dev.mayurjain.reporadar.core.domain.format

import java.time.Duration
import java.time.Instant

/** Short, GitHub-style relative times: "just now", "5m ago", "yesterday", "3w ago". */
object RelativeTime {
    fun format(then: Instant, now: Instant): String {
        val d = Duration.between(then, now).coerceAtLeast(Duration.ZERO)
        val days = d.toDays()
        return when {
            d.toMinutes() < 1 -> "just now"
            d.toHours() < 1 -> "${d.toMinutes()}m ago"
            d.toHours() < 24 -> "${d.toHours()}h ago"
            days < 2 -> "yesterday"
            days < 14 -> "${days}d ago"
            days < 60 -> "${days / 7}w ago"
            days < 365 -> "${days / 30}mo ago"
            else -> "${days / 365}y ago"
        }
    }
}
