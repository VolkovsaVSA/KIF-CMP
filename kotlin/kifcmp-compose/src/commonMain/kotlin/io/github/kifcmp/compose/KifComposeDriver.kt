package io.github.kifcmp.compose

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import io.github.kifcmp.contract.KifId
import io.github.kifcmp.core.KifDriver
import io.github.kifcmp.core.KifFrame
import io.github.kifcmp.core.KifTimeoutException
import io.github.kifcmp.core.KifWait
import kotlin.time.Duration

/**
 * [KifDriver] for Compose Multiplatform and Jetpack Compose.
 *
 * Elements are found by `Modifier.testTag`. Taps are injected as pointer input at the center of
 * the node, text goes through the text input semantics of the focused field. Waiting uses
 * [ComposeUiTest.waitUntil], which advances the Compose clock between attempts.
 *
 * The driver depends only on [ComposeUiTest], so it works with both
 * `androidx.compose.ui.test.runComposeUiTest` and `androidx.compose.ui.test.v2.runComposeUiTest`.
 */
@OptIn(ExperimentalTestApi::class)
public class KifComposeDriver(
    public val composeTest: ComposeUiTest,
    override val wait: KifWait = KifWait(),
    /** Search the unmerged semantics tree, for tags placed inside merged clickable containers. */
    private val useUnmergedTree: Boolean = false,
    /** How an identifier is matched; see [byTestTag] and [byTestTagOrContentDescription]. */
    private val idMatcher: (KifId) -> SemanticsMatcher = byTestTag,
) : KifDriver {

    public companion object {
        /** `Modifier.testTag(id.value)`: the default and recommended way. */
        public val byTestTag: (KifId) -> SemanticsMatcher = { hasTestTag(it.value) }

        /**
         * Also accepts `Modifier.semantics { contentDescription = id.value }`, the way screens
         * prepared for Appium often mark elements. Lets such screens be tested without changes.
         */
        public val byTestTagOrContentDescription: (KifId) -> SemanticsMatcher = {
            hasTestTag(it.value) or hasContentDescription(it.value)
        }
    }

    override fun waitForVisible(id: KifId, timeout: Duration) {
        await("'$id' to be displayed", timeout) { displayedNode(id) != null }
    }

    override fun waitForAbsent(id: KifId, timeout: Duration) {
        await("'$id' to disappear", timeout) { displayedCount(id) == 0 }
    }

    override fun waitUntil(description: String, timeout: Duration, condition: () -> Boolean) {
        await(description, timeout, condition)
    }

    override fun tap(id: KifId) {
        visibleNode(id).performClick()
        composeTest.waitForIdle()
    }

    override fun typeText(id: KifId, text: String) {
        visibleNode(id).performTextInput(text)
        composeTest.waitForIdle()
    }

    override fun replaceText(id: KifId, text: String) {
        visibleNode(id).performTextReplacement(text)
        composeTest.waitForIdle()
    }

    override fun clearText(id: KifId) {
        visibleNode(id).performTextClearance()
        composeTest.waitForIdle()
    }

    override fun assertTextEquals(id: KifId, text: String) {
        awaitMatch(id, hasText(text, substring = false), "text '$text'")
    }

    override fun assertTextContains(id: KifId, text: String) {
        awaitMatch(id, hasText(text, substring = true), "text containing '$text'")
    }

    override fun assertEnabled(id: KifId, enabled: Boolean) {
        awaitMatch(id, if (enabled) isEnabled() else isNotEnabled(), if (enabled) "enabled" else "disabled")
    }

    override fun assertChecked(id: KifId, checked: Boolean) {
        awaitMatch(id, if (checked) isOn() else isOff(), if (checked) "checked" else "unchecked")
    }

    override fun frame(id: KifId): KifFrame {
        waitForVisible(id)
        val bounds = composeTest.onNode(idMatcher(id), useUnmergedTree).fetchSemanticsNode().boundsInRoot
        val density = composeTest.density
        return with(density) {
            KifFrame(
                x = bounds.left.toDp().value,
                y = bounds.top.toDp().value,
                width = bounds.width.toDp().value,
                height = bounds.height.toDp().value,
            )
        }
    }

    private fun visibleNode(id: KifId): SemanticsNodeInteraction {
        waitForVisible(id)
        return composeTest.onNode(idMatcher(id), useUnmergedTree)
    }

    private fun awaitMatch(id: KifId, matcher: SemanticsMatcher, what: String) {
        await("'$id' to be $what", wait.timeout) {
            composeTest.onAllNodes(idMatcher(id) and matcher, useUnmergedTree)
                .fetchSemanticsNodes(atLeastOneRootRequired = false)
                .size == 1 && displayedNode(id) != null
        }
    }

    private fun displayedNode(id: KifId): SemanticsNodeInteraction? {
        val node = composeTest.onNode(idMatcher(id), useUnmergedTree)
        return try {
            node.assertIsDisplayed()
            node
        } catch (_: AssertionError) {
            null
        }
    }

    private fun displayedCount(id: KifId): Int {
        val nodes = composeTest.onAllNodes(idMatcher(id), useUnmergedTree)
        val count = nodes.fetchSemanticsNodes(atLeastOneRootRequired = false).size
        return (0 until count).count { index ->
            try {
                nodes[index].assertIsDisplayed()
                true
            } catch (_: AssertionError) {
                false
            }
        }
    }

    private fun await(description: String, timeout: Duration, condition: () -> Boolean) {
        var lastError: Throwable? = null
        try {
            composeTest.waitUntil(timeoutMillis = timeout.inWholeMilliseconds) {
                try {
                    condition()
                } catch (e: AssertionError) {
                    lastError = e
                    false
                } catch (e: IllegalStateException) {
                    lastError = e
                    false
                }
            }
        } catch (e: ComposeTimeoutException) {
            val reason = lastError?.message?.let { "\nLast failure: $it" }.orEmpty()
            throw KifTimeoutException("Timed out after $timeout waiting for $description$reason", lastError ?: e)
        }
    }
}
