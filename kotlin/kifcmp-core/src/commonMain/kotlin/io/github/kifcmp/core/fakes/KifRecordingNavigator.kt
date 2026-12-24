package io.github.kifcmp.core.fakes

/**
 * Records navigation requests instead of performing them.
 *
 * Implement the app's navigator interface by delegating to [record]; check the result with
 * `driver.waitUntil("opened Home") { navigator.last == Home }` or [assertEvents].
 */
public class KifRecordingNavigator<T> {
    private val recorded = mutableListOf<T>()

    public val events: List<T> get() = recorded.toList()
    public val last: T? get() = recorded.lastOrNull()

    public fun record(event: T) {
        recorded += event
    }

    public fun clear() {
        recorded.clear()
    }

    public fun assertEvents(vararg expected: T) {
        val actual = events
        if (actual != expected.toList()) {
            throw AssertionError("Expected navigation ${expected.toList()}, but was $actual")
        }
    }
}
