package io.github.kifcmp.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.runComposeUiTest
import io.github.kifcmp.contract.KifId
import io.github.kifcmp.core.KifOverrides
import io.github.kifcmp.core.KifWait
import io.github.kifcmp.core.withKifOverrides

/** Receiver of [runKifComposeTest]: the screen host and the driver. */
@OptIn(ExperimentalTestApi::class)
public class KifComposeScope internal constructor(
    public val composeTest: ComposeUiTest,
    public val driver: KifComposeDriver,
) {
    /**
     * Puts the screen (or a part of it) on the test host. Call once per test. On iOS the content
     * also gets a resumed LifecycleOwner and a ViewModelStoreOwner, as in ComposeUIViewController.
     */
    public fun setContent(content: @Composable () -> Unit) {
        composeTest.setContent { KifHostOwners(content) }
    }
}

/**
 * Runs a Compose screen in the test process.
 *
 * Overrides are installed before the screen is created and restored afterwards, even when the
 * test fails. Uses the v1 `runComposeUiTest` (Compose Multiplatform 1.9+): effects run on the
 * test's main dispatcher eagerly. Projects on Compose 1.11+ may call
 * `androidx.compose.ui.test.v2.runComposeUiTest` directly and wrap it with [KifComposeDriver].
 */
@OptIn(ExperimentalTestApi::class)
public fun runKifComposeTest(
    wait: KifWait = KifWait(),
    overrides: KifOverrides.() -> Unit = {},
    idMatcher: (KifId) -> SemanticsMatcher = KifComposeDriver.byTestTag,
    block: KifComposeScope.() -> Unit,
) {
    withKifOverrides(overrides) {
        runComposeUiTest {
            KifComposeScope(this, KifComposeDriver(this, wait, idMatcher = idMatcher)).block()
        }
    }
}
