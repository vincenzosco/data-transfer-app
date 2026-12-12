# Flutter Migration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (inline). Steps use checkbox syntax for tracking.

**Goal:** Replace Copia Dati's Jetpack Compose launcher experience with Flutter while preserving all existing Android transfer, storage, permission, and received-log behavior.

**Architecture:** A standard Flutter Android app owns all screens and navigation. A typed MethodChannel/EventChannel adapter in the FlutterFragmentActivity delegates to the existing Android AppViewModel and native repositories; the binary transfer protocol and Android-specific APIs remain unchanged. Existing native Gradle module is relocated under Flutter's `android/` directory and old Compose screens are removed after the Flutter app is verified.

**Tech Stack:** Flutter 3.47.9 / Dart 3.13.7, Android Gradle Plugin/Kotlin versions already used by the app, Jetpack lifecycle for the native ViewModel, MethodChannel/EventChannel, existing Room/ZXing/native managers.

**Spec:** `docs/superpowers/specs/2026-04-24-flutter-migration-design.md`

## Global Constraints

- Keep `applicationId`/namespace `com.vincenzo.copiadati`, min SDK 30 and target SDK 36.
- Preserve packet framing, ports, payloads, pairing rules, destinations, permissions, and offline-only behavior.
- Keep existing API-specific native code behind a small, validated platform contract; do not duplicate transport or MTP logic in Dart.
- Flutter owns every visible app screen; no Compose activity/screen remains the launcher UI.
- Keep Italian and English, light and dark themes, 48dp minimum touch targets, and existing visual identity.
- No unrequested third-party backend/service; use Flutter SDK and existing native dependencies.
- Commit messages are short human English without AI trailers; push only fast-forward to `origin/main`.

## Review Focus

- A delayed transfer/discovery update after navigation must not resurrect an old screen — test state parsing/action navigation and guard native snapshot lifecycle.
- Empty media/data/USB lists and denied permissions must show truthful empty/error states — cover widget state selection and permission refresh.
- Large gallery collections must not be serialized with thumbnail blobs in every state tick — load thumbnails on demand and test paginated/limited state payload if implemented.
- Pairing codes must remain six digits and show expiry/regeneration accurately — test countdown and code payload validation.
- A running transfer's actual terminal outcome must survive cancel/back actions — test status mapping and retain existing protocol tests.

---

### Task 1: Flutter Android project and native module layout

**Files:**
- Create: `pubspec.yaml`, `lib/main.dart`, `test/`, Flutter Android host files under `android/` (from installed Flutter template).
- Move: current Android Gradle project files (`app`, root Gradle files, `gradle/`, wrapper) under `android/`, keeping source/resource/test paths in the app module.
- Modify: `.gitignore`, `README.md`, `README.it.md`.

**Interfaces:**
- Produces Flutter Android launcher `com.vincenzo.copiadati.MainActivity` (a `FlutterFragmentActivity`) and a debug APK buildable by Flutter.
- Retains native code/tests unchanged until bridge integration is complete.

- [x] Generate a temporary Flutter Android project with the installed Flutter SDK; inspect its Gradle plugin scaffold and confirm it is compatible with repository AGP/Kotlin/toolchain.
- [x] Move the existing Android app into `android/`, merge its native sources/resources/tests into the Flutter host, then remove the obsolete root Compose project after verification.
- [x] Add the Flutter app entry point and verify `flutter build apk --debug` plus `cd android && ./gradlew testDebugUnitTest`.
- [x] Confirm APK application ID and merged permissions.

### Task 2: Native platform bridge

**Files:**
- Modify: `android/app/src/main/kotlin/com/vincenzo/copiadati/MainActivity.kt` (or generated Kotlin activity path).
- Create: `android/app/src/main/kotlin/com/vincenzo/copiadati/FlutterAppBridge.kt`.
- Modify only if required for direct DTO conversion: existing AppViewModel/model files.
- Test: native bridge snapshot/serialization unit tests where feasible.

**Interfaces:**
- Method channel `com.vincenzo.copiadati/app`; event channel `com.vincenzo.copiadati/state`.
- `FlutterAppBridge` owns a lifecycle-scoped `AppViewModel`, routes typed actions, and emits complete snapshots on main thread while subscribed.
- Snapshot fields follow the design spec and omit file bytes/thumbnails; a separate method returns one requested thumbnail.
- Native system operations include runtime permission dialog, all-files settings intent, QR photo selection/decoding, QR image generation, and USB permission requests.

- [x] Add serialization helpers for screens, peers, categories/stats, scopes/albums/media, transfer state/summary, USB state, language, permissions, and received SMS/calls.
- [x] Add the validated action dispatcher with method names, required-argument checks, explicit `notImplemented`, and channel errors; delegate actions to current AppViewModel.
- [x] Publish snapshots while subscribed; clear native snapshot observation when detached.
- [x] Implement QR creation/scan-photo and MediaStore thumbnail loading as on-demand native method calls; do not put binary image data into periodic snapshots.
- [x] Verify Kotlin compile and existing protocol test suite.

### Task 3: Flutter state client and core navigation

**Files:**
- Create: `lib/platform/app_bridge.dart`, `lib/state/app_state.dart`, `lib/state/app_controller.dart`, `lib/l10n/strings.dart`.
- Modify: `lib/main.dart`.
- Test: `test/state/app_state_test.dart`, `test/state/app_controller_test.dart`.

**Interfaces:**
- `AppBridge` wraps methods/events and can be injected with a fake transport for unit tests.
- `AppState.fromMap(Map<Object?, Object?>)` is tolerant of nullable/missing optional fields, rejects malformed enum/IDs safely, and represents screen/transfer/USB states as Dart enums/sealed models.
- Controller exposes the latest immutable snapshot and named asynchronous action methods.

- [x] Add parsing/validation tests for default, malformed, null, and normal snapshots.
- [x] Implement bridge method wrappers and event-stream cancellation/disposal.
- [x] Implement immutable state snapshots and localization (`it` / `en`) plus formatters for byte sizes and countdowns; test boundary values.
- [x] Connect Flutter root to controller events and load native state at launch and after returning from Android settings.

### Task 4: Flutter UI screens and faithful flows

**Files:**
- Create: `lib/theme/app_theme.dart`, `lib/screens/home_screen.dart`, `connect_screen.dart`, `select_content_screen.dart`, `transfer_screen.dart`, `usb_connect_screen.dart`, `usb_select_screen.dart`, `received_screen.dart`, and small shared widgets under `lib/widgets/`.
- Test: `test/screens/` widget tests.

**Interfaces:**
- Root selects the screen from native `AppState`; local form state (entered pairing code, received-log tab, cancel confirmation) remains in Flutter.
- Each screen emits only the typed bridge actions from Task 3.

- [x] Implement app theme in warm paper/ink/teal/amber palette, system dark mode, typography fallback, safe area and shared widgets.
- [x] Implement Home and Send/Receive connect screens: permissions, discovery and refresh, code entry, QR, status/errors and back navigation.
- [x] Implement content browser: volume/album/music/document/data scopes, on-demand thumbnails, per-item and bulk selection, sorting, loading/empty/error/file-access states, summary and send action.
- [x] Implement transfer progress/terminal/cancel states, USB detection/permission/direction/selection/progress, and received SMS/call tabs/clear.
- [x] Add widget tests for home routing, empty content, running transfer progress and empty received log.
- [x] Run `dart format`, `flutter analyze`, `flutter test`, Android compilation and native tests; fix issues at their source.

### Task 5: Remove Compose UI, document, device-verify, commit, and push

**Files:**
- Delete after Flutter equivalence is verified: `android/app/src/main/java/com/vincenzo/copiadati/ui/Components.kt`, `ui/Format.kt`, `ui/Theme.kt` and screen/theme Compose packages; remove unused Compose UI dependencies and Compose build feature while retaining only native runtime/lifecycle dependencies still needed by AppViewModel.
- Modify: `README.md`, `README.it.md`, `.gitignore`.

- [x] Remove Compose screens and UI dependencies from the Android host; keep native state, data/transfer code and protocol tests.
- [x] Run clean `flutter analyze`, `flutter test`, `flutter build apk --debug`, and `cd android && ./gradlew clean testDebugUnitTest`.
- [ ] Install/launch APK on an Android 11+ device and exercise native flows. Deferred: no Android device is currently connected; APK package ID and manifest permissions were verified locally.
- [x] Update install, build, test, use, and architecture documentation in English and Italian; verify README links and document the native bridge accurately.
- [ ] Inspect the full diff and secret/status checks; create concise English commit(s) without trailers and push to `origin main` only if it is a fast-forward.
