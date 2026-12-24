package io.github.kifcmp.core.fakes

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** Controllable time source. Pass it where the screen reads the current time. */
public class KifTestClock(start: Instant = Instant.fromEpochMilliseconds(DEFAULT_START_MILLIS)) : Clock {
    private var current: Instant = start

    override fun now(): Instant = current

    public fun advanceBy(duration: Duration) {
        require(!duration.isNegative()) { "Time cannot go back" }
        current += duration
    }

    public fun setTo(instant: Instant) {
        current = instant
    }

    public companion object {
        /** 2024-01-01T00:00:00Z: fixed so that date formatting in tests is reproducible. */
        public const val DEFAULT_START_MILLIS: Long = 1_704_067_200_000L
    }
}
