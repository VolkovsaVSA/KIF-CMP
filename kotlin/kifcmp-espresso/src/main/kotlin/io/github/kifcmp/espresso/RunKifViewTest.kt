package io.github.kifcmp.espresso

import android.app.Activity
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import io.github.kifcmp.core.KifOverrides
import io.github.kifcmp.core.KifWait
import io.github.kifcmp.core.withKifOverrides

/** Receiver of [runKifViewTest]: the launched activity and the driver. */
public class KifViewScope<A : Activity> internal constructor(
    public val scenario: ActivityScenario<A>,
    public val driver: KifEspressoDriver,
)

/**
 * Launches [activityClass] in the test process and runs [block] against it.
 *
 * Overrides are installed before the activity is created and restored after it is closed.
 * The activity must be declared in a manifest merged into the test APK (the app under test, a
 * debug source set or the `androidTest` manifest).
 */
public fun <A : Activity> runKifViewTest(
    activityClass: Class<A>,
    intent: Intent? = null,
    wait: KifWait = KifWait(),
    overrides: KifOverrides.() -> Unit = {},
    block: KifViewScope<A>.() -> Unit,
) {
    withKifOverrides(overrides) {
        val scenario = if (intent != null) ActivityScenario.launch<A>(intent) else ActivityScenario.launch(activityClass)
        scenario.use { KifViewScope(it, KifEspressoDriver(wait)).block() }
    }
}

public inline fun <reified A : Activity> runKifViewTest(
    wait: KifWait = KifWait(),
    noinline overrides: KifOverrides.() -> Unit = {},
    noinline block: KifViewScope<A>.() -> Unit,
) {
    runKifViewTest(A::class.java, intent = null, wait = wait, overrides = overrides, block = block)
}
