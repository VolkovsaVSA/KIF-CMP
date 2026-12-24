package io.github.kifcmp.espresso

import android.content.res.Resources
import android.view.View
import io.github.kifcmp.contract.KifId
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.TypeSafeMatcher

/**
 * Matches a View whose tag equals the identifier (`android:tag="login.email"` or
 * `view.tag = LoginContract.email.value`) or whose resource entry name equals it
 * (`android:id="@+id/login_email"` for `KifId("login_email")`).
 */
public fun withKifId(id: KifId): Matcher<View> = object : TypeSafeMatcher<View>() {
    override fun describeTo(description: Description) {
        description.appendText("view with tag or resource name '${id.value}'")
    }

    override fun matchesSafely(view: View): Boolean {
        if (view.tag == id.value) return true
        if (view.id == View.NO_ID) return false
        return try {
            view.resources.getResourceEntryName(view.id) == id.value
        } catch (_: Resources.NotFoundException) {
            false
        }
    }
}
