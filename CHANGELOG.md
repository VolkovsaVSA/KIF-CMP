# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions follow [SemVer](https://semver.org/).

## [0.3.0] - 2026-12-28

### Added

- `frame`, `assertSize` and `assertPosition`: element bounds in iOS points or Android dp.
- `measureAppearance` and `assertAppearsWithin`: time until an element is displayed, and a failure when it is late.

## [0.2.0] - 2026-12-26

### Removed

- Gradle plugin `io.github.volkovsavsa.kifcmp.contracts`. A list of identifiers in common Kotlin code is already
  visible from Swift through the KMP framework of the app: use `KifId(LoginTags.shared.SUBMIT)`. Version 0.1.2 of the
  plugin stays on Maven Central. The API of the Kotlin modules and the Swift package is unchanged.

### Changed

- Guide: what a driver and a robot are, identifiers for Swift-only and Kotlin Multiplatform projects.
- The iOS sample declares its identifiers in Swift.

## [0.1.2] - 2026-12-26

### Added

- The Kotlin modules and the Gradle plugin are published to Maven Central.

## [0.1.1] - 2026-12-26

### Added

- Guide to writing tests, in English and Russian: `docs/WRITING_TESTS.md`, `docs/WRITING_TESTS.ru.md`.
- `CookbookTest.kt` and `CookbookTests.swift` in the samples: the recipes of the guide as real tests.

### Fixed

- `KIFCMPUIKit`: `tap` and `drag` were lost while a sheet or a navigation push was animating. The driver now
  waits until the transition ends.
- `kifcmp-compose`: Android tests failed on API 37 with `NoSuchMethodException: InputManager.getInstance`.
  The module now requires Espresso 3.7.0 instead of 3.5.0 that Compose ui-test brings.
- Android View sample: the form no longer hides under the system bars on Android 15+.

## [0.1.0] - 2026-12-24

### Added

- `kifcmp-contract`: `KifId` and `KifScreenContract`, the only artifact allowed in release builds.
- `kifcmp-core`: `KifDriver`, `KifWait` (shared waiting rules), `KifRobot`, `KifOverrides`,
  fakes for time (`KifTestClock`), navigation (`KifRecordingNavigator`), storage (`KifInMemoryStore`)
  and network (`KifNetworkStub`).
- `kifcmp-compose`: `KifComposeDriver` and `runKifComposeTest` for Compose Multiplatform 1.9+
  (iOS simulator, Android device, Android Robolectric); `KifTestCase` base class for `commonTest`;
  iOS host owners (LifecycleOwner, ViewModelStoreOwner); `byTestTagOrContentDescription` matching.
- `kifcmp-espresso`: `KifEspressoDriver`, `withKifId` and `runKifViewTest` for Android Views.
- `kifcmp-koin`: `KifOverrides.koin(...)`.
- `kifcmp-ktor`: `KifNetworkStub.asMockEngine()`.
- Gradle plugin `io.github.volkovsavsa.kifcmp.contracts`: generates Swift `KifId` (tests) or `String`
  (app code) constants from Kotlin contracts and from objects with `const val` identifiers.
- Swift package `KIFCMP`: `KIFCMPCore`, `KIFCMPUIKit` (`KifUIKitDriver`, `KifScreenHost`, `KifTestCase`
  on top of KIF 4.2) and `KIFCMPSwiftUI`.
- Samples: one login scenario implemented with Compose Multiplatform, Android Views, UIKit and SwiftUI,
  driven by one contract and one robot per language.
