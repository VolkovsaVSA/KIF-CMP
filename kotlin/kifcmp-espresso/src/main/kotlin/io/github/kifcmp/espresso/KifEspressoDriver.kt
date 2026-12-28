package io.github.kifcmp.espresso

import android.os.SystemClock
import android.view.View
import androidx.test.espresso.Espresso.onIdle
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.NoMatchingViewException
import androidx.test.espresso.ViewInteraction
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.withText
import io.github.kifcmp.contract.KifId
import io.github.kifcmp.core.KifDriver
import io.github.kifcmp.core.KifFrame
import io.github.kifcmp.core.KifWait
import io.github.kifcmp.core.until
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import kotlin.time.Duration

/**
 * [KifDriver] for Android Views, built on Espresso.
 *
 * Works in instrumented tests on a device and in local tests under Robolectric. Elements are
 * matched with [withKifId]. Between attempts the driver lets the main looper run and, under
 * Robolectric, advances the virtual clock by [KifWait.pollInterval].
 */
public class KifEspressoDriver(override val wait: KifWait = KifWait()) : KifDriver {

    override fun waitForVisible(id: KifId, timeout: Duration) {
        wait.until("'$id' to be displayed", timeout, ::idle) {
            onView(withKifId(id)).check(matches(isDisplayed()))
        }
    }

    override fun waitForAbsent(id: KifId, timeout: Duration) {
        wait.until("'$id' to disappear", timeout, ::idle) {
            try {
                onView(allOf(withKifId(id), isDisplayed())).check { _, noView ->
                    if (noView !is NoMatchingViewException) throw AssertionError("'$id' is still displayed")
                }
                Unit
            } catch (e: NoMatchingViewException) {
                Unit
            }
        }
    }

    override fun waitUntil(description: String, timeout: Duration, condition: () -> Boolean) {
        wait.until(description, timeout, ::idle) { condition().takeIf { it } }
    }

    override fun tap(id: KifId) {
        visible(id).perform(click())
    }

    override fun typeText(id: KifId, text: String) {
        visible(id).perform(click(), typeText(text), closeSoftKeyboard())
    }

    override fun replaceText(id: KifId, text: String) {
        visible(id).perform(replaceText(text), closeSoftKeyboard())
    }

    override fun clearText(id: KifId) {
        visible(id).perform(clearText(), closeSoftKeyboard())
    }

    override fun assertTextEquals(id: KifId, text: String) {
        awaitMatch(id, withText(text), "text '$text'")
    }

    override fun assertTextContains(id: KifId, text: String) {
        awaitMatch(id, withText(containsString(text)), "text containing '$text'")
    }

    override fun assertEnabled(id: KifId, enabled: Boolean) {
        awaitMatch(id, if (enabled) isEnabled() else not(isEnabled()), if (enabled) "enabled" else "disabled")
    }

    override fun assertChecked(id: KifId, checked: Boolean) {
        awaitMatch(id, if (checked) isChecked() else isNotChecked(), if (checked) "checked" else "unchecked")
    }

    override fun frame(id: KifId): KifFrame {
        waitForVisible(id)
        var frame: KifFrame? = null
        onView(withKifId(id)).check { view, missing ->
            if (view == null) throw AssertionError("'$id' is not displayed", missing)
            val location = IntArray(2)
            view.getLocationOnScreen(location)
            val density = view.resources.displayMetrics.density
            frame = KifFrame(
                x = location[0] / density,
                y = location[1] / density,
                width = view.width / density,
                height = view.height / density,
            )
        }
        return checkNotNull(frame)
    }

    private fun visible(id: KifId): ViewInteraction {
        waitForVisible(id)
        return onView(withKifId(id))
    }

    private fun awaitMatch(id: KifId, matcher: Matcher<View>, what: String) {
        wait.until("'$id' to be $what", wait.timeout, ::idle) {
            onView(withKifId(id)).check(matches(allOf(isDisplayed(), matcher)))
        }
    }

    private fun idle(interval: Duration) {
        // On a device this sleeps; under Robolectric it advances the virtual clock.
        SystemClock.sleep(interval.inWholeMilliseconds)
        onIdle()
    }
}
