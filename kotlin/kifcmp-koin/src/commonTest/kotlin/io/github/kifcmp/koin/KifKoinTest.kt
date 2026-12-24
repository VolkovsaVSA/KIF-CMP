package io.github.kifcmp.koin

import io.github.kifcmp.core.withKifOverrides
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KifKoinTest {
    private interface Greeter {
        fun greet(): String
    }

    @Test
    fun startsAndStopsKoinAroundTest() {
        val fake = module { single<Greeter> { object : Greeter { override fun greet() = "fake" } } }

        withKifOverrides({ koin(fake) }) {
            val greeter = KoinPlatformTools.defaultContext().get().get<Greeter>()
            assertEquals("fake", greeter.greet())
        }

        assertNull(KoinPlatformTools.defaultContext().getOrNull())
    }
}
