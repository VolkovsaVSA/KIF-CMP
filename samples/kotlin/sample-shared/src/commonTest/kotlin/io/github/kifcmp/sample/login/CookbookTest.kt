package io.github.kifcmp.sample.login

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import io.github.kifcmp.compose.KifTestCase
import io.github.kifcmp.compose.runKifComposeTest
import io.github.kifcmp.contract.KifId
import io.github.kifcmp.contract.KifScreenContract
import io.github.kifcmp.core.KifTimeoutException
import io.github.kifcmp.core.KifWait
import io.github.kifcmp.core.fakes.KifNetworkStub
import io.github.kifcmp.sample.contract.LoginContract
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private object Cookbook : KifScreenContract("cookbook") {
    val list = id("list")
    val bottomButton = id("bottomButton")
    val card = id("card")
    val result = id("result")
    val openDialog = id("openDialog")
    val dialogTitle = id("dialogTitle")
    val dialogConfirm = id("dialogConfirm")

    /** Identifier of a list row: build it from the item id, not from its position. */
    fun row(itemId: Int) = KifId("cookbook.row.$itemId")
}

/** Recipes of docs/WRITING_TESTS.md. Every snippet of the Compose part of the guide is run here. */
@OptIn(ExperimentalTestApi::class)
class CookbookTest : KifTestCase() {
    @Test
    fun scrollsToElementBelowTheFold() = runKifComposeTest {
        setContent { LongForm() }

        driver.assertNotVisible(Cookbook.bottomButton)
        composeTest.onNodeWithTag(Cookbook.bottomButton.value).performScrollTo()
        driver.tap(Cookbook.bottomButton)
        driver.assertTextEquals(Cookbook.bottomButton, "Pressed")
    }

    @Test
    fun scrollsLazyListToRow() = runKifComposeTest {
        setContent { LongList() }

        composeTest.onNodeWithTag(Cookbook.list.value).performScrollToNode(hasTestTag(Cookbook.row(80).value))
        driver.tap(Cookbook.row(80))
        driver.assertTextEquals(Cookbook.row(80), "Selected 80")
    }

    @Test
    fun longPressAndSwipe() = runKifComposeTest {
        setContent { GestureCard() }
        val card = composeTest.onNodeWithTag(Cookbook.card.value)

        card.performTouchInput { longClick() }
        driver.assertTextEquals(Cookbook.result, "Long press")

        card.performTouchInput { swipeLeft() }
        driver.assertTextEquals(Cookbook.result, "Swiped")
    }

    @Test
    fun dialogIsFoundLikeTheRestOfTheScreen() = runKifComposeTest {
        setContent { ScreenWithDialog() }

        driver.tap(Cookbook.openDialog)
        driver.assertTextEquals(Cookbook.dialogTitle, "Delete?")
        driver.tap(Cookbook.dialogConfirm)
        driver.assertNotVisible(Cookbook.dialogTitle)
        driver.assertTextEquals(Cookbook.result, "Deleted")
    }

    @Test
    fun findsByTextWhenThereIsNoIdentifier() = runKifComposeTest {
        setContent { ScreenWithDialog() }

        composeTest.onNodeWithText("Open").performClick()
        driver.assertVisible(Cookbook.dialogTitle)
    }

    @Test
    fun checksLoadingStateWithSlowNetwork() = runKifComposeTest {
        val fixture = LoginTestFixture()
        fixture.network.on("POST", "/api/login") {
            KifNetworkStub.Response(body = """{"name":"Ann","token":"t"}""", delay = 700.milliseconds)
        }
        setContent { LoginScreen(fixture.dependencies) }

        driver.typeText(LoginContract.email, "ann@example.test")
        driver.typeText(LoginContract.password, "secret")
        driver.tap(LoginContract.submit)

        driver.assertEnabled(LoginContract.submit, enabled = false)
        driver.assertTextEquals(LoginContract.greeting, "Welcome, Ann")
        driver.assertEnabled(LoginContract.submit)
    }

    @Test
    fun passwordTextIsMasked() = runKifComposeTest {
        setContent { LoginScreen(LoginTestFixture().dependencies) }

        driver.typeText(LoginContract.password, "secret")
        driver.assertTextEquals(LoginContract.password, "\u2022".repeat(6))
    }

    @Test
    fun measuresSizePositionAndAppearanceTime() = runKifComposeTest {
        setContent { LoginScreen(LoginTestFixture().dependencies) }

        val elapsed = driver.measureAppearance(LoginContract.submit)
        driver.assertAppearsWithin(LoginContract.submit, limit = 5.seconds)
        assertTrue(elapsed >= kotlin.time.Duration.ZERO)
        val frame = driver.frame(LoginContract.submit)
        driver.assertSize(LoginContract.submit, width = frame.width, height = frame.height)
        driver.assertPosition(LoginContract.submit, x = frame.x, y = frame.y)
    }

    @Test
    fun timeoutForWholeTestAndForOneCall() = runKifComposeTest(wait = KifWait(timeout = 300.milliseconds)) {
        setContent { GestureCard() }

        driver.waitForVisible(Cookbook.card, timeout = 10.seconds)
        assertFailsWith<KifTimeoutException> { driver.tap(Cookbook.bottomButton) }
    }
}

// The top padding keeps the content out of the status bar: Android 15+ draws edge to edge.
private val contentPadding = Modifier.padding(top = 64.dp)

@Composable
private fun LongForm() {
    var text by remember { mutableStateOf("Press") }
    Column(contentPadding.verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(3000.dp))
        Button(onClick = { text = "Pressed" }, modifier = Modifier.testTag(Cookbook.bottomButton.value)) { Text(text) }
    }
}

@Composable
private fun LongList() {
    var selected by remember { mutableStateOf<Int?>(null) }
    LazyColumn(contentPadding.fillMaxSize().testTag(Cookbook.list.value)) {
        items(100) { index ->
            TextButton(onClick = { selected = index }, modifier = Modifier.testTag(Cookbook.row(index).value)) {
                Text(if (selected == index) "Selected $index" else "Row $index")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GestureCard() {
    var result by remember { mutableStateOf("Nothing") }
    Column(contentPadding) {
        Box(
            Modifier
                .size(200.dp, 100.dp)
                .testTag(Cookbook.card.value)
                .pointerInput(Unit) { detectHorizontalDragGestures { _, amount -> if (amount < 0) result = "Swiped" } }
                .combinedClickable(onLongClick = { result = "Long press" }, onClick = { result = "Click" }),
        )
        Text(result, Modifier.testTag(Cookbook.result.value))
    }
}

@Composable
private fun ScreenWithDialog() {
    var isOpen by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("Nothing") }
    Column(contentPadding) {
        Button(onClick = { isOpen = true }, modifier = Modifier.testTag(Cookbook.openDialog.value)) { Text("Open") }
        Text(result, Modifier.testTag(Cookbook.result.value))
    }
    if (isOpen) {
        AlertDialog(
            onDismissRequest = { isOpen = false },
            title = { Text("Delete?", Modifier.testTag(Cookbook.dialogTitle.value)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isOpen = false
                        result = "Deleted"
                    },
                    modifier = Modifier.testTag(Cookbook.dialogConfirm.value),
                ) { Text("Delete") }
            },
        )
    }
}
