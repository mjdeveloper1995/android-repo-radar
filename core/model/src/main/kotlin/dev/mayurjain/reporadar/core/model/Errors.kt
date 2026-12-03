package dev.mayurjain.reporadar.core.model

import java.time.Instant

/** Errors the UI explains in words, instead of showing a stack trace. */
sealed class RadarError(message: String) : Exception(message) {
    /** GitHub allows 60 unauthenticated requests an hour (10 a minute for search). */
    class RateLimited(val resetsAt: Instant?) : RadarError("GitHub rate limit reached")
    class Offline : RadarError("No connection")
    class NotFound(what: String) : RadarError("$what not found")
    class Server(val code: Int) : RadarError("GitHub returned $code")
}
