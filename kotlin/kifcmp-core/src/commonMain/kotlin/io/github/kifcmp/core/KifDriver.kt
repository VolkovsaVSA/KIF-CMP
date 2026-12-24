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
}
