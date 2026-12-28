package io.github.kifcmp.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.kifcmp.contract.KifId
import io.github.kifcmp.contract.KifScreenContract
import io.github.kifcmp.core.KifTimeoutException
import io.github.kifcmp.core.KifWait
import kotlinx.coroutines.delay
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private object Form : KifScreenContract("form") {
    val name = id("name")
    val submit = id("submit")
    val greeting = id("greeting")
    val agree = id("agree")
    val delayed = id("delayed")
}

@Composable
private fun FormScreen() {
    var name by remember { mutableStateOf("") }
    var greeting by remember { mutableStateOf<String?>(null) }
    var agreed by remember { mutableStateOf(false) }
    var showDelayed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(300)
        showDelayed = true
    }
    // Android 15+ draws the test activity edge to edge: touches under the status bar are lost.
    Column(modifier = Modifier.padding(top = 64.dp)) {
        BasicTextField(value = name, onValueChange = { name = it }, modifier = Modifier.testTag(Form.name.value))
        BasicText(
            text = "Submit",
            modifier = Modifier.testTag(Form.submit.value).clickable(enabled = name.isNotBlank()) {
                greeting = "Hello, $name"
            },
        )
        BasicText(
            text = if (agreed) "Agreed" else "Not agreed",
            modifier = Modifier.size(100.dp, 40.dp).testTag(Form.agree.value)
                .toggleable(value = agreed, onValueChange = { agreed = it }),
        )
        greeting?.let { BasicText(it, Modifier.testTag(Form.greeting.value)) }
        if (showDelayed) BasicText("Loaded", Modifier.testTag(Form.delayed.value))
    }
}

class KifComposeDriverTest : KifTestCase() {
    @Test
    fun typesTapsAndChecksVisibleResult() = runKifComposeTest {
        setContent { FormScreen() }

        driver.assertEnabled(Form.submit, enabled = false)
        driver.typeText(Form.name, "Ann")
        driver.assertTextEquals(Form.name, "Ann")
        driver.assertEnabled(Form.submit)
        driver.tap(Form.submit)
        driver.assertTextEquals(Form.greeting, "Hello, Ann")

        driver.replaceText(Form.name, "Bob")
        driver.tap(Form.submit)
        driver.assertTextContains(Form.greeting, "Bob")
    }

    @Test
    fun togglesAndWaitsForDelayedContent() = runKifComposeTest {
        setContent { FormScreen() }

        driver.assertChecked(Form.agree, checked = false)
        driver.tap(Form.agree)
        driver.assertChecked(Form.agree)

        driver.waitForVisible(Form.delayed)
        driver.assertNotVisible(Form.greeting)
    }

    @Test
    fun readsSizeAndAppearanceTime() = runKifComposeTest {
        setContent { FormScreen() }

        driver.assertSize(Form.agree, width = 100f, height = 40f)
        val frame = driver.frame(Form.agree)
        driver.assertPosition(Form.agree, x = frame.x, y = frame.y)

        val elapsed = driver.assertAppearsWithin(Form.delayed, limit = 2.seconds)
        assertTrue(elapsed.isPositive() || elapsed == kotlin.time.Duration.ZERO)
    }

    @Test
    fun missingElementFailsWithTimeout() = runKifComposeTest(wait = KifWait(timeout = 200.milliseconds)) {
        setContent { FormScreen() }

        val error = assertFailsWith<KifTimeoutException> { driver.tap(KifId("form.missing")) }
        assertTrue(error.message!!.contains("form.missing"))
    }
}
