package io.github.kifcmp.core

import io.github.kifcmp.contract.KifId
import kotlin.time.Duration

/**
 * Platform-independent set of actions and checks. Implementations:
 * `KifComposeDriver` (Compose Multiplatform, Jetpack Compose) and `KifEspressoDriver`
 * (Android View). The Swift `KifUIKitDriver` implements the same contract for UIKit and SwiftUI.
 *
 * Every call follows [KifWait]: actions wait for a displayed element, checks are retried until
 * they pass or the timeout expires.
 */
public interface KifDriver {
    public val wait: KifWait

    /** Waits until exactly one displayed element has [id]. */
    public fun waitForVisible(id: KifId, timeout: Duration = wait.timeout)

    /** Waits until no displayed element has [id]. */
    public fun waitForAbsent(id: KifId, timeout: Duration = wait.timeout)

    /** Waits for an arbitrary condition, for example a recorded navigation event. */
    public fun waitUntil(description: String, timeout: Duration = wait.timeout, condition: () -> Boolean)

    /** Taps the center of the displayed element. */
    public fun tap(id: KifId)

    /** Focuses the text field and types [text] after its current content. */
    public fun typeText(id: KifId, text: String)

    /** Replaces the whole content of the text field. */
    public fun replaceText(id: KifId, text: String)

    public fun clearText(id: KifId)

    public fun assertVisible(id: KifId) {
        waitForVisible(id)
    }

    public fun assertNotVisible(id: KifId) {
        waitForAbsent(id)
    }

    /** The element text (or text field value) equals [text]. */
    public fun assertTextEquals(id: KifId, text: String)

    public fun assertTextContains(id: KifId, text: String)

    public fun assertEnabled(id: KifId, enabled: Boolean = true)

    /** Toggle state of a switch, checkbox or other two-state element. */
    public fun assertChecked(id: KifId, checked: Boolean = true)

    /** Frame of the displayed element, in points on iOS and dp on Android. */
    public fun frame(id: KifId): KifFrame

    /** Width and height match [width] and [height] within [tolerance]. */
    public fun assertSize(id: KifId, width: Float, height: Float, tolerance: Float = 1f) {
        waitUntil("'$id' to be ${width}x$height") {
            val frame = frame(id)
            frame.width.near(width, tolerance) && frame.height.near(height, tolerance)
        }
    }

    /** Top-left corner matches [x] and [y] within [tolerance]. */
    public fun assertPosition(id: KifId, x: Float, y: Float, tolerance: Float = 1f) {
        waitUntil("'$id' to be at ($x, $y)") {
            val frame = frame(id)
            frame.x.near(x, tolerance) && frame.y.near(y, tolerance)
        }
    }

    /**
     * Waits until [id] is displayed and returns how long that took.
     * The clock is wall time, including the waits the driver already does.
     */
    public fun measureAppearance(id: KifId, timeout: Duration = wait.timeout): Duration {
        val start = kotlin.time.TimeSource.Monotonic.markNow()
        waitForVisible(id, timeout)
        return start.elapsedNow()
    }

    /**
     * Fails when [id] is not displayed within [limit]. Returns the time until it appeared.
     */
    public fun assertAppearsWithin(id: KifId, limit: Duration): Duration =
        measureAppearance(id, timeout = limit)
}

private fun Float.near(expected: Float, tolerance: Float): Boolean =
    kotlin.math.abs(this - expected) <= tolerance
