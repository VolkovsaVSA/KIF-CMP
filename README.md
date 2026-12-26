# KIF-CMP

Fast in-process UI tests for Compose Multiplatform, Android and iOS (UIKit and SwiftUI), in the spirit of
[KIF](https://github.com/kif-framework/KIF).

A KIF-CMP test runs **in the same process as the screen**. The test puts the screen (or a part of it) on a
host, finds elements by stable identifiers, taps, types and checks what is displayed. Dependencies
(network, storage, time, navigation) are replaced for the duration of the test. There is no second process,
no XCUITest, UI Automator, Maestro or Appium, so a test takes milliseconds to a few seconds.

Regular UI tests are still the right tool for system permission dialogs, backgrounding the app, deep links
from other apps and other scenarios that leave the process. KIF-CMP does not replace them.

## What is in the box

| Artifact | Platform | Purpose |
| --- | --- | --- |
| `kifcmp-contract` | KMP (JVM, iOS) | `KifId`, `KifScreenContract`. The only artifact allowed in release code. |
| `kifcmp-core` | KMP (JVM, iOS) | `KifDriver`, `KifWait`, `KifRobot`, `KifOverrides`, fakes. |
| `kifcmp-compose` | KMP (Android, iOS) | `KifComposeDriver`, `runKifComposeTest`, `KifTestCase`. |
| `kifcmp-espresso` | Android | `KifEspressoDriver`, `runKifViewTest` for Android Views. |
| `kifcmp-koin` | KMP (JVM, iOS) | `KifOverrides.koin(...)`. |
| `kifcmp-ktor` | KMP (JVM, iOS) | `KifNetworkStub.asMockEngine()`. |
| `io.github.volkovsavsa.kifcmp.contracts` | Gradle plugin | Generates Swift identifiers from Kotlin contracts. |
| `KIFCMPCore` | Swift (iOS) | Swift twin of `kifcmp-core`, plus `URLProtocol` network stub. |
| `KIFCMPUIKit` | Swift (iOS) | `KifUIKitDriver`, `KifScreenHost`, `KifTestCase` (uses KIF). |
| `KIFCMPSwiftUI` | Swift (iOS) | Hosting of SwiftUI views for `KifUIKitDriver`. |

Connect only what you need:

| Your tests | What to connect |
| --- | --- |
| Compose Multiplatform or Android Compose screens | `kifcmp-compose` |
| Android View screens | `kifcmp-espresso` |
| SwiftUI or UIKit screens | the Swift package |
| Swift tests, with identifiers declared in Kotlin | the Swift package and the Gradle plugin |
| Dependencies from Koin, network through Ktor | plus `kifcmp-koin`, `kifcmp-ktor` |

### Versions

The framework is built and tested with the versions below. Older versions are not verified, except where a
minimum is stated.

| | Tested with | Minimum |
| --- | --- | --- |
| Kotlin | 2.2.10 | not verified below 2.2.10 |
| Compose Multiplatform | 1.9.1 | not verified below 1.9.1 |
| Jetpack Compose (Android) | 1.9.3 | not verified below 1.9.3 |
| Android Gradle Plugin | 9.2.1 | not verified below 9.2.1 |
| Gradle | 9.6.1 | 9.x, required by AGP 9 |
| Android | emulators API 33 and 37, Robolectric SDK 35 | minSdk 24 |
| iOS | simulators 26.5 and 27.3 | deployment target 16.0 (older simulators not verified) |
| Xcode | 27.3 | Swift tools 5.9 |
| KIF | 4.2.0 | 4.2.0 |

The Android KMP modules use `com.android.library` next to `org.jetbrains.kotlin.multiplatform`. On AGP 9
this requires `android.builtInKotlin=false` and `android.newDsl=false` in `gradle.properties`.

## How to use it, step by step

**Writing tests: the full guide with all commands and recipes** —
[English](docs/WRITING_TESTS.md), [Русский](docs/WRITING_TESTS.ru.md). Below is a short version.

The idea is the same as in KIF: the test shows one screen by itself, finds elements by identifier, acts and
checks the result. There is no need to walk through the app to reach the screen.

| Screen | Test language | Where the test lives | What runs it |
| --- | --- | --- | --- |
| Shared Compose Multiplatform | Kotlin, one test for both platforms | `commonTest` | Gradle |
| Android Compose | Kotlin | `androidTest`, or `test` with Robolectric | Gradle |
| Android View | Kotlin | `androidTest`, or `test` with Robolectric | Gradle |
| UIKit, SwiftUI | Swift | hosted XCTest target | Xcode / `xcodebuild` |

1. **Connect the framework** to test configurations only, see [Installation](#installation).
2. **Give the element an identifier.** Declare it once in Kotlin and use it on the screen:

   ```kotlin
   object LoginContract : KifScreenContract("login") {
       val submit = id("submit")                      // "login.submit"
   }
   Button(modifier = Modifier.testTag(LoginContract.submit.value), ...)
   ```

   For Swift run `./gradlew generateKifSwiftContracts` and use the generated constant:
   `.accessibilityIdentifier(ScreenIds.LoginContract.submit)`.
3. **Replace dependencies** the screen needs (network, storage, time, navigation) with fakes. In Kotlin pass
   `overrides = { ... }`; in Swift call `overrides.replace(...)` **before** `show(...)`. If the screen takes
   its dependencies as parameters, just pass the fakes.
4. **Show the screen:** `setContent { Screen() }` in Kotlin, `try show(Screen())` in Swift.
5. **Act and check** with `driver`:

   | Purpose | Commands |
   | --- | --- |
   | Actions | `tap`, `typeText`, `replaceText`, `clearText` |
   | Checks | `assertVisible`, `assertNotVisible`, `assertTextEquals`, `assertTextContains`, `assertEnabled`, `assertChecked` |
   | Waiting | `waitForVisible`, `waitForAbsent`, `waitUntil("description") { condition }` |

   Do not add sleeps: every command waits by itself, 5 seconds by default.
6. **Run the test**, see [Running tests](#running-tests).
7. **Extract a robot** when several tests repeat the same steps:

   ```kotlin
   class LoginRobot(driver: KifDriver) : KifRobot<LoginContract>(driver, LoginContract) {
       fun submit() = apply { driver.tap(screen.submit) }
   }
   ```

Complete examples for each kind of screen are [below](#first-test-for-each-kind-of-screen) and in `samples/`.

### When a test fails

`Timed out after 5s waiting for 'login.submit' to be displayed` means that no displayed element has this
identifier. Check that the identifier is set on the element itself, that the element is on screen (there is
no automatic scrolling) and that the fakes returned the data the screen needs. The Swift driver also prints
the identifiers displayed at that moment.

## Architecture

```
            Kotlin contract (KifScreenContract / const val ids)
                 |                                  |
       testTag / view tag                 Gradle plugin -> Swift KifId constants
                 |                                  |
 Robot (Kotlin, KifRobot)                  Robot (Swift, KifRobot)
                 |                                  |
         KifDriver (Kotlin)                   KifDriver (Swift)
        /               \                           |
KifComposeDriver   KifEspressoDriver          KifUIKitDriver
 (CMP, Compose)     (Android Views)     (UIKit, SwiftUI, CMP on iOS*)
        \               /                           |
   KifWait: same timeout and poll interval   KifWait: same defaults
   KifOverrides: install before, restore after, in reverse order
```

`*` Compose Multiplatform screens on iOS are tested with `runKifComposeTest` in `iosSimulatorArm64Test`.
Driving a `ComposeUIViewController` through `KifUIKitDriver` is not verified yet.

Kotlin and Swift do not share source code, so the robot layer exists once per language. The identifiers
are shared: they are declared once in Kotlin and generated for Swift.

### Screen contract

```kotlin
object LoginContract : KifScreenContract("login") {
    val email = id("email")          // "login.email"
    val submit = id("submit")        // "login.submit"
    val title = exactId("TITLE")     // "TITLE", for identifiers that already exist
}
```

Screens use the identifiers: `Modifier.testTag(LoginContract.email.value)` in Compose,
`view.tag = LoginContract.email.value` (or `android:id="@+id/..."`) for Views,
`.accessibilityIdentifier(...)` in UIKit and SwiftUI.

Projects that already keep identifiers in Kotlin objects with `const val` (for Appium, for example) can use
them as they are: the Swift generator reads both styles.

### Waiting rules

Every action waits until its element is displayed; every check is retried until it passes. Both give up
after `KifWait.timeout` (5 s by default) and fail with a message that names the element, the last failure
and, on iOS, the identifiers displayed at that moment. The state is polled every 50 ms. Tests never need
fixed sleeps.

| Platform | How waiting makes progress |
| --- | --- |
| Compose (all platforms) | `ComposeUiTest.waitUntil`, which advances the Compose clock |
| Android Views | `SystemClock.sleep` + `Espresso.onIdle()` (virtual clock under Robolectric) |
| iOS | the main run loop runs between attempts |

### Dependency overrides

`KifOverrides` is the single way to replace dependencies, the same in Kotlin and Swift:

```kotlin
runKifComposeTest(overrides = {
    koin(screenModule, module { single<Api> { FakeApi() } })               // DI container
    replace("clock", get = { Services.clock }, set = { Services.clock = it }, value = KifTestClock())
    override("feature flag", install = { flags.enable("x") }, restore = { flags.reset() })
}) { ... }
```

Ready-made fakes for the four usual kinds of dependencies:

| Kind | Kotlin | Swift |
| --- | --- | --- |
| Network | `KifNetworkStub` + `asMockEngine()` (Ktor) | `KifNetworkStub` + `overrides.network(stub)` / `sessionConfiguration()` |
| Storage | `KifInMemoryStore` | `KifInMemoryStore` |
| Time | `KifTestClock` (`kotlin.time.Clock`) | `KifTestClock` |
| Navigation | `KifRecordingNavigator<T>` | `KifRecordingNavigator<T>` |

The framework knows nothing about the app's DI, navigation or network layer: adapt the app's interfaces to
the fakes (see the samples).

## Installation

| Part | Where it comes from |
| --- | --- |
| Kotlin modules and the Gradle plugin | Maven Central |
| Swift package | Swift Package Manager, by the Git URL |

### Gradle

Test dependencies:

```kotlin
kotlin {
    sourceSets {
        commonTest.dependencies {
            implementation("io.github.volkovsavsa.kifcmp:kifcmp-compose:0.1.2")
            implementation("io.github.volkovsavsa.kifcmp:kifcmp-koin:0.1.2")   // optional
        }
        androidUnitTest.dependencies {
            implementation("org.robolectric:robolectric:4.18.1")        // optional local mode
        }
    }
    // Run commonTest also as instrumented tests on a device:
    androidTarget { instrumentedTestVariant.sourceSetTree.set(KotlinSourceSetTree.test) }
}
android {
    testOptions.unitTests.isIncludeAndroidResources = true
}
```

For an Android module without Compose Multiplatform:
`androidTestImplementation("io.github.volkovsavsa.kifcmp:kifcmp-compose:0.1.2")`.

For Android Views: `androidTestImplementation("io.github.volkovsavsa.kifcmp:kifcmp-espresso:0.1.2")`.

The build needs `mavenCentral()` in `dependencyResolutionManagement`, and also in `pluginManagement` when it
uses the Swift identifiers generator.

To work with a checkout of the framework instead of the published version, add to `settings.gradle.kts`:

```kotlin
pluginManagement {
    includeBuild("../KIF-CMP/gradle-plugin")
}
includeBuild("../KIF-CMP/kotlin")               // substitutes io.github.volkovsavsa.kifcmp:*
```

### Swift Package Manager

Add the package `https://github.com/VolkovsaVSA/KIF-CMP` (version `0.1.2`) to the Xcode project and link
`KIFCMPSwiftUI` or `KIFCMPUIKit` **only to a unit test target that has a host application** (`TEST_HOST`).
Never link them to the app target: KIF uses private API and links XCTest.

### Swift identifiers

Optional. The Gradle plugin reads the identifiers declared in Kotlin and writes a Swift file with the same
constants, so that both platforms use one list. It is a build tool, similar to R.swift: tests never call it, and
it is published separately from the framework. Projects without Swift tests do not need it.

```kotlin
plugins { id("io.github.volkovsavsa.kifcmp.contracts") version "0.1.2" }

kifContracts {
    sources.from("src/commonMain/kotlin/com/example/LoginContract.kt")
    swift("tests") { file.set(rootProject.file("iosApp/AppTests/Generated/KifContracts.swift")) }
    swift("app") {                                  // optional: plain strings for app code
        file.set(rootProject.file("iosApp/App/Generated/ScreenIds.swift"))
        idType.set("String")
        rootName.set("ScreenIds")
    }
}
```

Run `./gradlew generateKifSwiftContracts` after changing the identifiers and add the generated file to the test
target once. Identifier values must be string literals.

## First test for each kind of screen

### Compose Multiplatform screen (`commonTest`: iOS simulator, Android device, Robolectric)

```kotlin
class LoginScreenTest : KifTestCase() {
    @Test
    fun signsIn() = runKifComposeTest(overrides = { koin(loginModule) }) {
        setContent { LoginScreen() }

        driver.typeText(LoginContract.email, "ann@example.test")
        driver.typeText(LoginContract.password, "secret")
        driver.tap(LoginContract.submit)
        driver.assertTextEquals(LoginContract.greeting, "Welcome, Ann")
    }
}
```

On iOS `setContent` also provides a resumed `LocalLifecycleOwner` and a `LocalViewModelStoreOwner`, which
`ComposeUIViewController` provides in the app. Screens marked with `semantics { contentDescription = id }`
instead of `testTag` can be tested without changes: `runKifComposeTest(idMatcher = KifComposeDriver.byTestTagOrContentDescription)`.

### Android Compose screen (`androidTest` or `test` with Robolectric)

The same API: `runKifComposeTest { setContent { ... } }` in a class annotated with
`@RunWith(AndroidJUnit4::class)`.

### Android View screen

```kotlin
@RunWith(AndroidJUnit4::class)
class LoginActivityTest {
    @Test
    fun signsIn() = runKifViewTest<LoginActivity>(
        overrides = { replace("api", get = { Services.api }, set = { Services.api = it }, value = FakeApi()) },
    ) {
        LoginRobot(driver).enterCredentials("ann@example.test", "secret").submit().assertGreeting("Ann")
    }
}
```

The same class runs on a device (`connectedDebugAndroidTest`) and under Robolectric (`testDebugUnitTest`)
when it is shared between `test` and `androidTest`.

### UIKit screen

```swift
final class LoginTests: KifTestCase {
    func testSignsIn() throws {
        overrides.network(stub)
        try show(LoginViewController())

        try driver.typeText("ann@example.test", into: KifContracts.LoginContract.email)
        try driver.tap(KifContracts.LoginContract.submit)
        try driver.assertTextEquals(KifContracts.LoginContract.greeting, "Welcome, Ann")
    }
}
```

### SwiftUI screen

```swift
import KIFCMPSwiftUI

final class SwiftUILoginTests: KifTestCase {
    func testSignsIn() throws {
        try show(LoginView(model: model))
        try driver.typeText("ann@example.test", into: KifContracts.LoginContract.email)
        try driver.tap(KifContracts.LoginContract.submit)
        try driver.assertTextEquals(KifContracts.LoginContract.greeting, "Welcome, Ann")
    }
}
```

## Running tests

### Tests of your project

Replace `:feature` with your module and `App` with your scheme.

| Tests | Command | Needs |
| --- | --- | --- |
| Compose Multiplatform on iOS | `./gradlew :feature:iosSimulatorArm64Test` | Mac with Xcode |
| Compose Multiplatform and Android on the JVM (Robolectric) | `./gradlew :feature:testDebugUnitTest` | nothing |
| Compose Multiplatform and Android on a device | `./gradlew :feature:connectedDebugAndroidTest` | running emulator or device |
| UIKit and SwiftUI | `xcodebuild test -scheme App -destination 'platform=iOS Simulator,name=iPhone 17' -only-testing:AppTests` | Mac with Xcode |

- One Kotlin test: add `--tests '*LoginScreenTest.signsIn*'` to the first two commands.
- One Swift test: `-only-testing:AppTests/LoginTests/testSignsIn`, or the diamond next to the test in Xcode.
- Gradle skips tests whose inputs did not change; add `--rerun` to run them anyway.
- With product flavors the task names include the flavor, for example `connectedProdDebugAndroidTest`.

### Running tests as a part of the build

Tests can run every time the app is assembled; a failed test then fails the build. For Android, in the
module `build.gradle.kts`:

```kotlin
tasks.matching { it.name == "assembleDebug" }.configureEach { dependsOn("testDebugUnitTest") }
```

Use the Robolectric or `iosSimulatorArm64Test` tasks for this, not `connected...` tasks: those fail when no
device is attached.

Swift tests cannot run inside an Xcode build phase: the test bundle needs the app that is still being built.
Run `xcodebuild test` before or after the build in a script or on CI.

Consider the cost first: any change in the module rebuilds and reruns its tests. A common setup is to run
them on CI for every pull request and locally on demand.

### Tests of the framework itself

| What | Command |
| --- | --- |
| Self-tests (JVM, iOS, Robolectric) | `./gradlew -p kotlin jvmTest iosSimulatorArm64Test :kifcmp-compose:testDebugUnitTest` |
| Self-tests on a device | `./gradlew -p kotlin :kifcmp-compose:connectedDebugAndroidTest` |
| Generator tests | `./gradlew -p gradle-plugin test` |
| Swift core tests | `xcodebuild test -scheme KIFCMP-Package -destination 'platform=iOS Simulator,name=iPhone 17'` |
| Compose sample on iOS | `./gradlew -p samples/kotlin :sample-shared:iosSimulatorArm64Test` |
| Compose sample, Robolectric | `./gradlew -p samples/kotlin :sample-shared:testDebugUnitTest` |
| Compose sample on a device | `./gradlew -p samples/kotlin :sample-shared:connectedDebugAndroidTest` |
| Android View sample | `./gradlew -p samples/kotlin :sample-android-views:connectedDebugAndroidTest` (or `testDebugUnitTest`) |
| UIKit and SwiftUI samples | `cd samples/ios && xcodebuild test -project KifSample.xcodeproj -scheme KifSampleApp -destination 'platform=iOS Simulator,name=iPhone 17'` |

Gradle builds need the Android SDK: set `ANDROID_HOME` or create `local.properties` with `sdk.dir` in
`kotlin/` and `samples/kotlin/`. After changing `samples/ios/project.yml` run `xcodegen generate`.

## Release safety

- Only `kifcmp-contract` (identifiers) may be used by app code. Everything else goes to test configurations:
  `commonTest`, `androidUnitTest`, `androidTest`, a hosted XCTest target.
- KIF and the private API it uses (touch synthesis, enabling accessibility) are linked only into the test
  bundle. Check it with `nm YourApp.app/YourApp | grep -c KIF` (expected `0`).

## Limitations

### SwiftUI

Verified on the iOS 26.5 and 27.3 simulators:

- elements with `.accessibilityIdentifier`: `Button`, `TextField`, `SecureField`, `Toggle`, `Text`;
- buttons inside `List` rows, rows that are on screen;
- sheets (`.sheet`) and `NavigationStack` pushes: touches wait until the transition ends;
- swipe actions through the documented hook: expose the action with `.accessibilityAction(named:)`
  and call `driver.performAccessibilityAction(named:on:)`.

Not supported or not verified:

- elements without an accessibility representation, custom `Canvas` drawing;
- gestures (`DragGesture`, long press menus, pinch) — `driver.drag(_:by:)` synthesizes touches, but it is not
  verified on SwiftUI; use `.accessibilityAction(named:)` as a test hook instead;
- off-screen rows of lazy containers: no automatic scrolling, see the [guide](docs/WRITING_TESTS.md#scroll-to-an-element);
- system alerts and full-screen covers;
- `ViewInspector` is not used: it inspects the view structure and cannot tap a rendered screen.

Other iOS details:

- `Toggle` and `UISwitch`: on the iOS 27.3 simulator a synthesized touch does not switch `UISwitch`. The driver then calls
  `accessibilityActivate()` and, if the state still did not change, `setOn(_:animated:)` +
  `.valueChanged` — the same fallback KIF uses. In the samples the fallback is what switches the control.
- Typing into a SwiftUI text field takes about 1 s: the keyboard is presented when the field becomes first
  responder. UIKit fields take about 0.1 s.
- Accessibility is enabled for the test process through KIF (`KIFEnableAccessibility`); without it SwiftUI
  exposes no accessibility tree.
- The screen is shown in its own window above the host app. The host app still launches normally.

### Compose Multiplatform

- `runKifComposeTest` uses the v1 `runComposeUiTest` because the v2 API
  (`androidx.compose.ui.test.v2`) exists only from Compose 1.11. `KifComposeDriver` works with both:
  on 1.11+ call `v2.runComposeUiTest { KifComposeDriver(this) }`.
- On iOS the first screen in a test process can take seconds to appear (fonts, resource bundles);
  the following tests take milliseconds.
- koin-compose caches the default root scope for the whole process. When each test starts its own Koin,
  provide the scope explicitly (`KoinContext { ... }`) in the test host.
- moko-resources copies resource bundles next to an iOS test binary only in modules that apply its plugin.
  Other modules need a step after `linkDebugTestIosSimulatorArm64` that copies the `.bundle` directories from
  `default/resources` of the dependency klibs next to `test.kexe`.

### Android

- Robolectric is a fast local mode, not a device check. Instrumented tests run in the app process on a
  device or emulator: faster than UI Automator, but not as fast as unit tests.
- Robolectric for SDK 37 needs Java 21; pin `sdk=35` in `robolectric.properties` when tests run on Java 17.
- Apps that target SDK 35+ draw edge to edge on Android 15+. An element under the status bar or another
  system bar counts as displayed but does not receive taps: the screen has to apply window insets. When a
  test shows a part of a screen without them, add a top padding in `setContent`.
- Fragments need `FragmentScenario` from the app; `runKifViewTest` launches activities.

## Samples

`samples/` implements one login scenario four times (Compose Multiplatform, Android Views, UIKit, SwiftUI)
with one Kotlin contract, one Kotlin robot and one Swift robot. The sample builds connect the framework
from the sources with `includeBuild`.

## License

Apache License 2.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).
