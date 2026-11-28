package pk.edu.nust.nusthealth.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

private const val DEFAULT_TIMEOUT_MS = 15_000L
private const val FAIL_FAST_MS = 30_000L

/** Until this time (millis), calls skip waiting: the connection just timed out. */
@Volatile
private var failFastUntil = 0L

private class Boxed<T>(val value: T)

/**
 * Runs [block] and returns its result, or null if it fails or takes longer
 * than [timeoutMs] (for example, a connection that exists but doesn't work).
 * Used where a missing piece of data should leave the screen partly empty
 * rather than crash it or leave it loading forever.
 *
 * After one timeout, later calls return null immediately for 30 seconds, so
 * a screen with many reads waits once instead of once per read.
 * Cancellation is rethrown so closed screens still stop their work.
 */
suspend fun <T> safely(timeoutMs: Long = DEFAULT_TIMEOUT_MS, block: suspend () -> T): T? {
    if (System.currentTimeMillis() < failFastUntil) return null

    return try {
        // Wrapped in Boxed so a block that legitimately returns null isn't
        // mistaken for a timeout.
        val boxed = withTimeoutOrNull(timeoutMs) { Boxed(block()) }
        if (boxed == null) {
            failFastUntil = System.currentTimeMillis() + FAIL_FAST_MS
            null
        } else {
            boxed.value
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}