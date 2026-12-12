# Copia Dati Flutter migration

## Intent
Move the app's complete user-facing experience from Jetpack Compose to Flutter without dropping the Android-only capabilities that make Copia Dati useful. The Flutter app remains an Android app (API 30+, same application ID); both phones must continue to speak the existing transfer protocol so a migration does not strand an older installed copy.

## Goals
- Make Flutter/Dart the launcher UI and the owner of navigation, screen state presentation, localized copy, and visual theme.
- Preserve send, receive, pairing code/QR, Wi-Fi Direct, same-network mDNS fallback, per-file/media/data selection, progress/cancel/result, received SMS/call log, and USB/MTP copy flows.
- Keep privileged Android work behind a small, explicit platform-channel contract. Reuse the existing Kotlin repositories, protocol, importers, discovery, MTP, and orchestration rather than reimplementing opaque Android APIs in Dart.
- Keep the existing warm-paper, ink, teal, pairing-amber, and Sora design direction; no generic SaaS restyle.
- Preserve Android 11+ permission behavior, app ID `com.vincenzo.copiadati`, MIT license, and English/Italian language choice.

## Non-goals
- Rewriting Android Wi-Fi Direct, NSD, USB MTP, MediaStore, contacts/SMS/call import, or the binary transfer protocol in Dart.
- Changing packet format, ports, pairing semantics, storage destinations, or permission scope.
- Adding iOS/desktop support in this migration.
- Removing the legacy Kotlin engine until an independent Dart/native integration proves all device flows compatible.

## Architecture
A standard Flutter app is the Android launcher. Its Dart layer owns screen composition, route transitions, form state, accessible controls, and language/theme presentation. A single Android platform bridge exposes explicit methods and a state event stream; its implementation delegates to the current `AppViewModel` and native repositories/engines. The legacy application module is converted/hosted as an Android library used by the Flutter host, not shipped as a second launcher. Snapshot events serialize only UI-facing state and content DTOs; callbacks return on the main thread. Existing TCP framing and JSON payloads remain byte-for-byte compatible.

## User-facing flows
1. Home: Send, Receive, USB, received log, language selection, and permission prompt.
2. Send: peer discovery (Wi-Fi Direct plus mDNS), refresh, pairing-code entry and QR image scan, then content browser and transfer.
3. Receive: expiring six-digit code/QR, regenerate code, listening/discovery status, then receive progress/result.
4. Content selection: all/internal/SD/album, music, documents, contacts/SMS/calls; per-file selection, select-all, sort, loading/error/empty states, and destination summary.
5. USB: detect MTP device, request permission, pull or push, select categories, show progress/cancel/result; file-only limitation stays explicit.
6. Received log: SMS and calls tabs, timestamps/types, empty states, clear action.
7. Transfer: preparing/waiting/running/done/cancelled/failed states, item/byte progress and truthful outcome.

## Platform bridge contract
Channel name: `com.vincenzo.copiadati/app`; event channel: `com.vincenzo.copiadati/state`.

Dart methods and payloads:
- `getState`, `startSend`, `startReceive`, `openUsbMode`, `openReceived`, `goHome`, `refreshDiscovery`, `regeneratePairingCode`, `refreshPermissions`, `requestPermissions`, `openAllFilesSettings`, `refreshAllFilesAccess`, `requestUsbPermission`, `refreshUsb`, `startTransfer`, `startUsbTransfer`, `cancelTransfer`, `toggleAllInScope`, `clearReceivedSms`, `clearReceivedCalls`.
- `connectToPeer({name,address,port,code})`; `chooseUsbDirection({direction})`; `toggleCategory({category,enabled})`; `selectScope({type,volume,bucketId,name})`; `toggleMediaItem({uri})`; `changeSortOrder({order})`; `changeLanguage({language})`.
- Every event is a complete immutable state snapshot. It includes route/mode/language/device name, peer list and errors, pairing code/expiry, permission state, USB link/direction/loading, category stats/selection, volumes/albums/drawer stats/current scope/media items, sort/loading/error, transfer state/progress/summary, and received SMS/calls.
- Every action validates arguments and reports platform errors through the standard channel error envelope; unknown methods return `notImplemented`.

## Visual and interaction direction
Use Material 3 in Flutter with the existing warm paper surfaces, near-black ink, restrained teal, and amber only for pairing. Use Sora where available through existing project assets, otherwise a native system sans fallback; use tabular/monospace numerals for codes, counts, bytes, and progress. Keep quiet list rows, clear section labels, restrained borders, no decorative gradients/glows, vector icons only, 48dp minimum interactive targets, safe-area-aware scrollable screens, and explicit loading/empty/error states. Support system light/dark mode and in-app Italian/English.

## Constraints
- Flutter stable/Dart version already installed at migration start: Flutter 3.47.9, Dart 3.13.7.
- Android min SDK 30, target SDK 36, package `com.vincenzo.copiadati`.
- Never alter the transfer protocol or silently remove an existing flow to get a green build.
- The application remains offline-first; do not add accounts, analytics, backend, or cloud services.
- Keep README install/use instructions accurate for Flutter and include native Android build prerequisites.
- Commits are short, natural English, with no AI trailers; push only a normal fast-forward to `origin/main`.

## Verification
- Dart unit/widget tests cover state parsing, formatting/localization, screen selection and meaningful empty/progress states.
- `flutter analyze` and `flutter test` pass.
- `flutter build apk --debug` passes with the Android bridge and current native library included.
- Existing `./gradlew testDebugUnitTest` passes.
- Install/launch the Flutter APK on the available Android 11 device and confirm the Flutter Home is the launcher screen. Hardware-dependent Wi-Fi Direct and USB transfer require two phones/a cable; report clearly if those cannot be exercised in this environment.
- Confirm the generated APK retains the original package ID and merged permissions.

## Assumptions and risks
- `just-do-it` authorizes resolving implementation details without a design approval pause.
- A hybrid bridge is the safe meaning of “rewrite with Flutter” for Android-only APIs; replacing Kotlin transport and device APIs in one pass would risk data loss and protocol incompatibility.
- The native state model uses Compose snapshot state, so the adapter must publish reliable state changes to Flutter and shut down its observer/flows when detached.
- Android's all-files access and USB permission dialogs are system-owned flows and must return to a refreshed Flutter snapshot.
- Flutter SDK platform scaffolding and Gradle plugin versions can change; use the installed stable tooling and generated templates rather than guessed plugin versions.
