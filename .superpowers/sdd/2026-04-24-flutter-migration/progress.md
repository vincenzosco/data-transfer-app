# SDD ledger — plan: docs/superpowers/plans/2026-04-24-flutter-migration.md

## Setup
- Spec: `docs/superpowers/specs/2026-04-24-flutter-migration-design.md` read; plan: `docs/superpowers/plans/2026-04-24-flutter-migration.md` read.
- Workspace: this checkout is `main`; user explicitly directed commit and push to GitHub. This authorizes working on the requested branch; no force push/reset.
- TDD skill: `superpowers:test-driven-development` is not installed in the available skills list; will use the same red-green discipline inline (write/run a failing Flutter test before implementation, then run tests after each step).
- Pre-flight shared interfaces: Task 2 bridge must emit the exact maps consumed by Task 3 `AppState.fromMap`; Task 3 controller methods are consumed by Task 4 screens; Task 1 package/application ID and Flutter Activity are consumed by Task 2. Will pin bridge keys in shared constants/spec and tests.
- Baseline: `./gradlew testDebugUnitTest --console=plain` → BUILD SUCCESSFUL (6 test methods). Flutter 3.47.9 / Dart 3.13.7 installed.

## Implementation and verification
- Flutter host, Kotlin bridge, native engine, manifest/resources and protocol tests now live under `android/`; the obsolete root Compose project and its launcher/screens have been removed.
- Flutter UI/state: `lib/`; Dart tests: `test/`; native bridge: `android/app/src/main/java/com/vincenzo/copiadati/MainActivity.kt`.
- Verified: `flutter analyze` → no issues; `flutter test` → 8 passed; `cd android && ./gradlew clean testDebugUnitTest --console=plain` → BUILD SUCCESSFUL; `flutter build apk --debug` → success.
- APK metadata verified with `aapt`: application ID `com.vincenzo.copiadati`, min SDK 30, target SDK 36; merged manifest contains the existing network, media, contacts, SMS, call-log and all-files permissions.
- Device launch could not be verified: `adb devices -l` returned no Android devices (only macOS and one wireless iPhone visible to Flutter).
- Kotlin 2.2.20 and legacy Kotlin Gradle plugin warnings remain from the current Flutter/Gradle setup; builds pass.
