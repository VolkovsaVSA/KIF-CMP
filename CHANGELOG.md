# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions follow [SemVer](https://semver.org/).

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
