package io.github.kifcmp.koin

import io.github.kifcmp.core.KifOverrides
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.context.unloadKoinModules
import org.koin.core.module.Module
import org.koin.mp.KoinPlatformTools

/**
 * Provides the screen's dependencies through Koin for the duration of the test.
 *
 * - No Koin running: starts Koin with [modules] and stops it after the test. This is the
 *   recommended mode: declare the screen's real module plus test modules with fakes.
 * - Koin already running (a hosted app started it): loads [modules] over the existing
 *   definitions and unloads them after the test. Koin cannot bring back definitions that an
 *   override replaced, so later tests in the same process see neither the fake nor the original.
 */
public fun KifOverrides.koin(vararg modules: Module) {
    var startedHere = false
    override(
        name = "koin(${modules.size} modules)",
        install = {
            if (KoinPlatformTools.defaultContext().getOrNull() == null) {
                startKoin { modules(modules.toList()) }
                startedHere = true
            } else {
                loadKoinModules(modules.toList())
            }
        },
        restore = {
            if (startedHere) stopKoin() else unloadKoinModules(modules.toList())
        },
    )
}
