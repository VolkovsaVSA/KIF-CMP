package io.github.kifcmp.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Waiting rules shared by every driver on every platform:
 * - each action first waits until its element is displayed;
 * - each check is retried until it passes;
 * - both give up after [timeout] and fail with [KifTimeoutException];
 * - the state is re-read every [pollInterval]; fixed sleeps are never needed in tests.
 *
 * The Swift `KifWait` uses the same defaults.
 */
public data class KifWait(
    val timeout: Duration = DEFAULT_TIMEOUT,
    val pollInterval: Duration = DEFAULT_POLL_INTERVAL,
) {
    init {
        require(timeout.isPositive()) { "timeout must be positive" }
        require(pollInterval.isPositive()) { "pollInterval must be positive" }
    }

    public companion object {
        public val DEFAULT_TIMEOUT: Duration = 5.seconds
        public val DEFAULT_POLL_INTERVAL: Duration = 50.milliseconds
    }
}

/** Thrown when an action or a check did not succeed within [KifWait.timeout]. */
public class KifTimeoutException(message: String, cause: Throwable? = null) : AssertionError(message, cause)

/**
 * Polls [probe] until it returns a non-null value.
 *
 * [idle] lets the platform make progress between attempts: run the main looper, advance the
 * Compose clock or spin the run loop. Exceptions thrown by [probe] count as "not yet" and the
 * last one becomes the cause of the timeout.
 */
public fun <T : Any> KifWait.until(
    description: String,
    timeout: Duration = this.timeout,
    idle: (Duration) -> Unit,
    probe: () -> T?,
): T {
    val start = TimeSource.Monotonic.markNow()
    var lastError: Throwable? = null
    while (true) {
        val result = try {
            probe()
        } catch (e: KifTimeoutException) {
            throw e
        } catch (e: Throwable) {
            lastError = e
            null
        }
        if (result != null) return result
        if (start.elapsedNow() >= timeout) {
            val reason = lastError?.message?.let { "\nLast failure: $it" }.orEmpty()
            throw KifTimeoutException("Timed out after $timeout waiting for $description$reason", lastError)
        }
        idle(pollInterval)
    }
}
