# Writing KIF tests

English | [Русский](WRITING_TESTS.ru.md)

A guide for test authors. Installation and run commands are in the [README](../README.md).
The recipes of section 8 run as real tests:
[`CookbookTest.kt`](../samples/kotlin/sample-shared/src/commonTest/kotlin/io/github/kifcmp/sample/login/CookbookTest.kt) and
[`CookbookTests.swift`](../samples/ios/KifSampleAppTests/CookbookTests.swift).

1. [Anatomy of a test](#1-anatomy-of-a-test)
2. [Identifiers](#2-identifiers)
3. [Showing a screen](#3-showing-a-screen)
4. [All driver commands](#4-all-driver-commands)
5. [Waiting](#5-waiting)
6. [Replacing dependencies](#6-replacing-dependencies)
7. [Robots: shared steps](#7-robots-shared-steps)
8. [Recipes](#8-recipes)
9. [What to check and how](#9-what-to-check-and-how)
10. [When a test fails](#10-when-a-test-fails)

## 1. Anatomy of a test

Every test has four steps: **replace** dependencies, **show** the screen, **act**, **check** the result.

Kotlin (Compose Multiplatform and Android Compose):

```kotlin
class LoginScreenTest : KifTestCase() {
    @Test
    fun wrongPasswordShowsError() = runKifComposeTest {
        val fixture = LoginTestFixture()                          // 1. replace: network and storage
        setContent { LoginScreen(fixture.dependencies) }          // 2. show

        driver.typeText(LoginContract.email, "ann@example.test")  // 3. act
        driver.typeText(LoginContract.password, "wrong")
        driver.tap(LoginContract.submit)

        driver.assertTextEquals(LoginContract.error, "Wrong email or password")  // 4. check
    }
}
```

Swift (SwiftUI and UIKit):

```swift
import KIFCMPSwiftUI
import XCTest

final class LoginTests: KifTestCase {
    private typealias Ids = KifContracts.LoginContract

    func testWrongPasswordShowsError() throws {
        let fixture = LoginFixture()                                        // 1. replace
        try show(SwiftUILoginView(dependencies: fixture.dependencies))      // 2. show

        try driver.typeText("ann@example.test", into: Ids.email)            // 3. act
        try driver.typeText("wrong", into: Ids.password)
        try driver.tap(Ids.submit)

        try driver.assertTextEquals(Ids.error, "Wrong email or password")   // 4. check
    }
}
```

`LoginTestFixture` and `LoginFixture` are plain classes from `samples/` that hold the fakes.

## 2. Identifiers

A test finds an element by its identifier. If the element has none, mark it on the screen first.

| Screen | How to mark |
| --- | --- |
| Compose | `Modifier.testTag(LoginContract.submit.value)` |
| Android View | `view.tag = LoginContract.submit.value` or `android:id="@+id/..."` |
| SwiftUI, UIKit | `.accessibilityIdentifier(...)` / `view.accessibilityIdentifier = ...` |

Identifiers are declared once, in Kotlin:

```kotlin
object LoginContract : KifScreenContract("login") {
    val submit = id("submit")        // "login.submit"
    val title = exactId("TITLE")     // "TITLE", if the app already has this identifier
}
```

A test can also create a single identifier: `KifId("login.submit")`. In Swift a string is enough:
`let submit: KifId = "login.submit"`.

Rules:

- An identifier is **unique** among displayed elements. With two such elements the command fails.
- Mark **the element itself**: the button, field or switch, not the container around it.
- Build row identifiers from the data id, `KifId("cameras.row.${camera.id}")`, not from the row number.
- Screens marked for Appium with `contentDescription` need no changes:
  `runKifComposeTest(idMatcher = KifComposeDriver.byTestTagOrContentDescription) { ... }`.

## 3. Showing a screen

| What to show | How |
| --- | --- |
| Compose, a screen or a part of it | `runKifComposeTest { setContent { Screen() } ... }` |
| Android Activity | `runKifViewTest<LoginActivity> { ... }` |
| SwiftUI | `try show(MyView())` |
| UIKit | `try show(MyViewController())` |
| iOS inside a `UINavigationController` | `try show(screen, embedInNavigationController: true)` |

- Call `setContent` or `show` once per test.
- Test class: extend `KifTestCase` in shared code and in Swift. Android tests may use
  `@RunWith(AndroidJUnit4::class)` instead.
- A part of a screen looks bare, without the padding and background of its parent. That is fine.
- To check navigation, show the navigation graph and replace the next screen with a stub that has an identifier.

## 4. All driver commands

`driver` is available in the test once the screen is shown. Commands are the same in Kotlin and Swift. In Swift
each one needs `try`.

### Actions

| What it does | Kotlin | Swift |
| --- | --- | --- |
| Tap | `tap(id)` | `tap(id)` |
| Type into a field | `typeText(id, "text")` | `typeText("text", into: id)` |
| Replace the whole text | `replaceText(id, "text")` | `replaceText("text", in: id)` |
| Clear a field | `clearText(id)` | `clearText(in: id)` |

There is no need to tap a field before `typeText`. Use `tap` to change a switch.

### Checks

| What it checks | Kotlin | Swift |
| --- | --- | --- |
| Displayed | `assertVisible(id)` | `assertVisible(id)` |
| Not displayed | `assertNotVisible(id)` | `assertNotVisible(id)` |
| Text equals | `assertTextEquals(id, "text")` | `assertTextEquals(id, "text")` |
| Text contains | `assertTextContains(id, "text")` | `assertTextContains(id, "text")` |
| Enabled | `assertEnabled(id)` | `assertEnabled(id)` |
| Disabled | `assertEnabled(id, enabled = false)` | `assertEnabled(id, false)` |
| Switched on | `assertChecked(id)` | `assertChecked(id)` |
| Switched off | `assertChecked(id, checked = false)` | `assertChecked(id, false)` |

### Waiting

| What it waits for | Kotlin | Swift |
| --- | --- | --- |
| Element appeared | `waitForVisible(id, timeout = 10.seconds)` | `waitForVisible(id, timeout: 10)` |
| Element disappeared | `waitForAbsent(id, timeout = 10.seconds)` | `waitForAbsent(id, timeout: 10)` |
| Any condition | `waitUntil("saved") { store.saved }` | `waitUntil("saved") { store.saved }` |

`waitForVisible` does the same as `assertVisible`, but accepts a timeout.

### iOS only

| What it does | Swift |
| --- | --- |
| Named accessibility action (swipe, menu) | `performAccessibilityAction(named: "Delete", on: id)` |
| Drag with a finger (not verified on SwiftUI) | `drag(id, by: CGVector(dx: 0, dy: -200))` |
| Displayed identifiers, for debugging | `print(driver.displayedIdentifiers())` |

### Compose only

Everything `driver` lacks is in the standard Compose UI test API, available as `composeTest`. The test needs
`@OptIn(ExperimentalTestApi::class)`. See the [recipes](#8-recipes).

## 5. Waiting

**Do not add `sleep` or `delay`.** Every command waits by itself:

- an action waits until its element appears;
- a check is retried until it passes;
- after 5 seconds the test fails and says what it was waiting for.

To change the time:

```kotlin
runKifComposeTest(wait = KifWait(timeout = 10.seconds)) { ... }   // whole test
driver.waitForVisible(id, timeout = 10.seconds)                   // one command
```

```swift
override var wait: KifWait { KifWait(timeout: 10) }               // whole class
try driver.waitForVisible(id, timeout: 10)                        // one command
```

**Careful with `assertNotVisible`:** it passes at once when the element is *not there yet*. First wait for what
must appear, then check what must not:

```kotlin
driver.assertVisible(Ids.home)       // the result has arrived
driver.assertNotVisible(Ids.error)   // now this check means something
```

Plain `assertEquals` / `XCTAssertEqual` does not wait. If the data changes later, call `waitUntil` first.

## 6. Replacing dependencies

A test must not reach a real server. Choose the simplest way that fits the screen.

**The screen takes dependencies as parameters** — pass the fakes:

```kotlin
setContent { LoginScreen(fixture.dependencies) }
```

**Dependencies come from Koin:**

```kotlin
runKifComposeTest(overrides = { koin(loginModule, module { single<Api> { FakeApi() } }) }) { ... }
```

If the app has already started Koin (Android tests of the application module), use a separate instance so that
the shared one stays intact: `KoinIsolatedContext(koinApplication { modules(...) }) { Screen() }` in `setContent`.

**A shared object or setting** — replace it for the duration of the test. The previous value comes back by
itself, even if the test fails:

```kotlin
runKifComposeTest(overrides = {
    replace("clock", get = { Services.clock }, set = { Services.clock = it }, value = KifTestClock())
}) { ... }
```

```swift
overrides.replace(\.isEnabled, on: settings, with: true)   // before show(...)
try show(MyView())
```

### Ready-made fakes

| Purpose | Class | Example |
| --- | --- | --- |
| Network | `KifNetworkStub` | `stub.on("POST", "/api/login") { KifNetworkStub.Response(status = 401) }` |
| Storage | `KifInMemoryStore` | `store["token"]` |
| Time | `KifTestClock` | `clock.advanceBy(5.minutes)`, in Swift `clock.advance(by: 300)` |
| Navigation | `KifRecordingNavigator` | `navigator.record("home")`, then `navigator.last` |

The path in `on` is a regular expression; the last added matching route wins. A request without a route gets
status 599 and never leaves for the internet. `stub.requests` lists the requests.

To connect the network: `HttpClient(stub.asMockEngine())` in Ktor; in Swift `overrides.network(stub)` for
`URLSession.shared` or `URLSession(configuration: stub.sessionConfiguration())`.

## 7. Robots: shared steps

When several tests repeat the same steps, move them to a class. The test then reads like a scenario:

```kotlin
class LoginRobot(driver: KifDriver) : KifRobot<LoginContract>(driver, LoginContract) {
    fun signIn(email: String, password: String) = apply {
        driver.typeText(screen.email, email)
        driver.typeText(screen.password, password)
        driver.tap(screen.submit)
    }

    fun assertError(text: String) = apply { driver.assertTextEquals(screen.error, text) }
}

LoginRobot(driver).signIn("ann@example.test", "wrong").assertError("Wrong email or password")
```

```swift
final class LoginRobot: KifRobot {
    private typealias Ids = KifContracts.LoginContract

    @discardableResult
    func signIn(email: String, password: String) throws -> Self {
        try driver.typeText(email, into: Ids.email)
        try driver.typeText(password, into: Ids.password)
        try driver.tap(Ids.submit)
        return self
    }
}

try LoginRobot(driver: driver).signIn(email: "ann@example.test", password: "wrong")
```

One or two tests do not need a robot.

## 8. Recipes

### Scroll to an element

There is no automatic scrolling: an element outside the screen counts as not displayed.

```kotlin
composeTest.onNodeWithTag(Ids.save.value).performScrollTo()                           // plain Column
composeTest.onNodeWithTag(Ids.list.value).performScrollToNode(hasTestTag("row.80"))   // LazyColumn
driver.tap(Ids.save)
```

In Swift scroll the `UIScrollView` of the screen: `CookbookTests.swift` has a ready `scroll(until:)` function.

### Long press and swipe

```kotlin
composeTest.onNodeWithTag(Ids.card.value).performTouchInput { longClick() }
composeTest.onNodeWithTag(Ids.card.value).performTouchInput { swipeLeft() }
```

In SwiftUI add `.accessibilityAction(named: "Delete") { ... }` to the element (VoiceOver users benefit too) and
call `try driver.performAccessibilityAction(named: "Delete", on: id)`.

### Dialog or sheet

No special commands: its elements are found like the rest of the screen.

```kotlin
driver.tap(Ids.delete)
driver.assertVisible(Ids.dialogTitle)
driver.tap(Ids.dialogConfirm)
driver.assertNotVisible(Ids.dialogTitle)
```

### Loading state

Slow the server down and check the screen before and after the response:

```kotlin
stub.on("POST", "/api/login") { KifNetworkStub.Response(body = json, delay = 700.milliseconds) }

driver.tap(Ids.submit)
driver.assertEnabled(Ids.submit, enabled = false)      // loading
driver.assertTextEquals(Ids.greeting, "Welcome, Ann")  // the response has arrived
```

### Navigation to another screen

```kotlin
driver.waitUntil("home opened") { navigator.last == "home" }
```

### Element without an identifier

```kotlin
composeTest.onNodeWithText("Open").performClick()
```

A fallback: the test breaks when the text or the language changes. Prefer adding an identifier.

### Password field

In Compose a text check sees bullets, not the password. Check what the server stub received.

## 9. What to check and how

- **One test, one scenario.** Name the expected result: `wrongPasswordShowsError`.
- **Check what the user sees:** text, enabled buttons, a screen that opened. Then what went out: the request, the
  saved value, the navigation.
- **Tests do not depend on each other.** Create the fakes anew in every test.
- **Make sure the test can fail.** Break the screen for a minute or change the expected value: a test that never
  failed may check nothing.
- **Do not write a KIF test where a unit test is enough.** Calculations and ViewModel logic are faster to check
  without a screen.
- **Leave to regular UI tests** system permissions, backgrounding the app and links from other apps.

Where to start with a new screen: the successful scenario, a server error, empty or invalid input.

## 10. When a test fails

| Message | What to check |
| --- | --- |
| `waiting for 'x' to be displayed` | Is the identifier set on the element; is it on screen; did the fake return data; are there two elements with this id. On iOS the message lists the displayed identifiers. |
| `waiting for 'x' to be text '...'` | The text differs or is in another language. Take the string from the app resources. |
| `waiting for 'x' to be enabled` | Are all fields filled in, has the loading finished. |
| `2 displayed elements have id 'x'` | The identifier is not unique. |
| The tap succeeds but nothing happens (Android 15+) | The element is under a system bar. Add a padding in `setContent`. |
| `Call show(_:) before using the driver` | `show(...)` is missing in a Swift test. |
| A Koin error | The test module lacks a dependency of the screen. |
