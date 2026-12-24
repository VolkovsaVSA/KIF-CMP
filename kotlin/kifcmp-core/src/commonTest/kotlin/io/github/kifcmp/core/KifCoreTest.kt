package io.github.kifcmp.core

import io.github.kifcmp.core.fakes.KifNetworkStub
import io.github.kifcmp.core.fakes.KifRecordingNavigator
import io.github.kifcmp.core.fakes.KifTestClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class KifCoreTest {
    @Test
    fun untilReturnsFirstNonNullValue() {
        var attempts = 0
        val result = KifWait().until("third attempt", idle = {}) {
            attempts++
            if (attempts == 3) "done" else null
        }
        assertEquals("done", result)
        assertEquals(3, attempts)
    }

    @Test
    fun untilTimesOutWithLastFailure() {
        val wait = KifWait(timeout = 30.milliseconds, pollInterval = 5.milliseconds)
        val error = assertFailsWith<KifTimeoutException> {
            wait.until<Unit>("never", idle = {}) { error("still loading") }
        }
        assertTrue(error.message!!.contains("never"))
        assertTrue(error.message!!.contains("still loading"))
    }

    @Test
    fun overridesRestoreInReverseOrderAfterFailure() {
        val log = mutableListOf<String>()
        var slot = "original"
        assertFailsWith<IllegalStateException> {
            withKifOverrides(
                configure = {
                    override("a", install = { log += "install a" }, restore = { log += "restore a" })
                    replace("slot", get = { slot }, set = { slot = it }, value = "fake")
                },
            ) {
                assertEquals("fake", slot)
                error("test failed")
            }
        }
        assertEquals("original", slot)
        assertEquals(listOf("install a", "restore a"), log)
    }

    @Test
    fun networkStubUsesLatestMatchingRoute() {
        val stub = KifNetworkStub()
        stub.on("GET", "/users/\\d+") { KifNetworkStub.Response(body = "default") }
        stub.on("get", "/users/42") { KifNetworkStub.Response(body = "override") }

        val matched = stub.handle(KifNetworkStub.Request("GET", "https://x/users/42", "/users/42"))
        val other = stub.handle(KifNetworkStub.Request("GET", "https://x/users/7", "/users/7"))
        val unmatched = stub.handle(KifNetworkStub.Request("POST", "https://x/login", "/login"))

        assertEquals("override", matched.body)
        assertEquals("default", other.body)
        assertEquals(599, unmatched.status)
        assertEquals(3, stub.requests.size)
    }

    @Test
    fun clockAndNavigator() {
        val clock = KifTestClock()
        val start = clock.now()
        clock.advanceBy(5.minutes)
        assertEquals(5.minutes, clock.now() - start)

        val navigator = KifRecordingNavigator<String>()
        navigator.record("home")
        navigator.assertEvents("home")
        assertFailsWith<AssertionError> { navigator.assertEvents("settings") }
    }
}
