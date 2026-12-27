# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

(Provenance: captured without an interview from README.md, README.it.md and docs/superpowers/specs/2026-04-24-flutter-migration-design.md.)

People moving from an old Android phone to a new one, sitting with both phones in front of them, often without reliable internet. They need to move photos, videos, music, documents, contacts, SMS and the call log in one sitting and reach the other side confident that nothing was left behind.

## Product Purpose

Copia Dati moves a person's content directly from one Android phone to another over Wi-Fi Direct, the local Wi-Fi network, or a USB cable. Success is a completed transfer with a truthful, readable account of what moved and where it landed, without accounts, cloud or servers.

## Positioning

The two phones find each other and copy straight across, offline, with no account and no intermediary. Pairing uses a six-digit code plus QR that both sides verify and that expires after five minutes; the fallback chain (Wi-Fi Direct, then mDNS on shared Wi-Fi, then USB cable for files) is part of the same app with no settings to change.

## Operating Context

Two Android phones side by side during a phone migration. One shows a pairing code, the other discovers it and enters or scans the code. The user then picks per-file content (all, internal storage, SD card, album, music, documents, contacts/SMS/calls), watches progress and speed, and leaves both phones on the transfer screen until the last item finishes. Receiving phone: files land in Pictures/CopiaDati, Movies/CopiaDati, Music/CopiaDati, Documents/CopiaDati; contacts import into the contact list; SMS and calls are readable only in the in-app Received log. Interface language is Italian or English; light and dark system themes both ship.

## Capabilities and Constraints

- Android 8+ (minSdk 26, targetSdk 36), package `com.vincenzo.copiadati`, MIT license.
- Offline only: no accounts, analytics, backend or cloud.
- Flutter/Dart owns all screens, navigation, copy and theme; a Kotlin platform channel exposes native transfer, discovery, MediaStore, USB host (MTP), permissions, QR and received-log data through complete state snapshots plus on-demand thumbnail/QR calls.
- Transfer protocol, pairing semantics, ports, packet framing, storage destinations and permissions are fixed and must not change.
- USB cable route copies files only; SMS and calls cannot be written back into Android system apps.
- All controls meet 48dp minimum touch targets; layout must survive large text scale, narrow screens, safe areas and empty/error/loading states.
- Italian and English copy are both first-class.

## Brand Commitments

- Name: Copia Dati.
- Voice: plain, concrete Italian and English; state what is happening, what it means and what to do next; no hype, no technical costume.
- No existing visual identity is pinned; the 2026-12 warm-paper/teal/Sora Flutter look is evidence of the incumbent and is being replaced at the user's request ("rifai l'interfaccia dell'app, rendila meno slop ai").

## Evidence on Hand

- README.md / README.it.md: user-facing workflows, destinations, permissions table, troubleshooting.
- docs/superpowers/specs/2026-04-24-flutter-migration-design.md: architecture, flows, platform bridge contract.
- screenshots/: legacy Compose screenshots (outdated relative to the current Flutter UI).
- lib/: current Flutter implementation; android/: native Kotlin bridge and transfer engine.

## Product Principles

1. Nothing leaves the phones: trust is the feature.
2. State is truth: code, countdown, selection counts, progress and outcome are always visible and accurate.
3. The other phone is never a mystery: both sides say what they are doing and how the two connect.
4. Selection is transparent: real thumbnails, per-file control, counts and sizes, clear destinations.
5. Recover without fear: expiry, errors and cancel always name the problem and the way forward.

## Accessibility & Inclusion

48dp minimum touch targets, Material 3 semantics, light and dark appearance, system font scale (checked at 1.3x and narrow 360dp width), bilingual Italian/English, no color-only state.
