package dev.mayurjain.reporadar.core.data

import kotlinx.coroutines.CancellationException

/** Like [runCatching], but never swallows coroutine cancellation. */
internal suspend inline fun <T> suspendRunCatching(crossinline block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
