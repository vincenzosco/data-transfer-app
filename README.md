<h1 align="center">Copia Dati</h1>

<p align="center">
  <strong>Move photos, videos, music, documents, contacts, SMS and the call log to a new Android phone.</strong><br>
  The two phones connect to each other directly: Wi-Fi Direct, the Wi-Fi network you already have, or a USB cable.
</p>

<p align="center">
  <a href="#screenshots">Screenshots</a> ·
  <a href="#install">Install</a> ·
  <a href="#use-it">Use it</a> ·
  <a href="#troubleshooting">Troubleshooting</a> ·
  <a href="README.it.md">Italiano</a>
</p>

<p align="center">
  <a href="https://developer.android.com/about/versions/11"><img src="https://img.shields.io/badge/Android-API%2030%2B-3DDC84?style=flat-square" alt="Android 11 and newer"></a>
  <img src="https://img.shields.io/badge/link-Wi--Fi%20Direct%20%C2%B7%20Wi--Fi%20%C2%B7%20USB-1D4E80?style=flat-square" alt="Connects over Wi-Fi Direct, the shared Wi-Fi network or a USB cable">
  <img src="https://img.shields.io/badge/UI-Italiano%20%C2%B7%20English-1D4E80?style=flat-square" alt="Interface in Italian and English">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-1D4E80?style=flat-square" alt="MIT license"></a>
</p>

<p align="center">
  <img src="screenshots/transfer.png" width="600" alt="The transfer screen while a batch of files is being copied, with the current file and the overall progress">
  <br>
  <sub>A transfer in progress. Both phones stay on this screen until the last file is done.</sub>
</p>

Copia Dati runs on Android 11 and newer and moves your content from the old phone to the new one in one sitting. There is no account, no cloud and no server: the phones find each other and the data goes straight from one to the other. The interface is in Italian and English.

## Screenshots

| Home | Pairing (receiver) | Gallery browse | Transfer in progress | Received log |
|:---:|:---:|:---:|:---:|:---:|
| ![Home screen with the send and receive actions, USB cable and received log](screenshots/home.png) | ![Receive screen with a six-digit pairing code and its QR code](screenshots/receive.png) | ![Gallery browser with albums and item counts](screenshots/gallery.png) | ![Transfer screen with the current file and progress](screenshots/transfer.png) | ![Received log listing imported SMS](screenshots/received.png) |

<details>
<summary><strong>Dark mode</strong> The same screens with the dark theme.</summary>
<br>

| Home | Pairing (receiver) | Gallery browse | Transfer in progress | Received log |
|:---:|:---:|:---:|:---:|:---:|
| ![Home screen in dark mode](screenshots/home-dark.png) | ![Receive screen in dark mode](screenshots/receive-dark.png) | ![Gallery browser in dark mode](screenshots/gallery-dark.png) | ![Transfer screen in dark mode](screenshots/transfer-dark.png) | ![Received log in dark mode](screenshots/received-dark.png) |

</details>

## How it helps

- **Good for:** moving to a new Android phone: photos, videos, music, documents, contacts, SMS and the call log, in one go, without internet.
- **Not for:** iPhones or computers (both phones must run Android), and not for putting SMS and calls back into the system apps. Android doesn't allow writing them there, so they land in the app's Received log instead. Contacts do go into your contact list. The USB cable copies files only.

A few things that matter when you are moving gigabytes of stuff:

- The receiver shows a six-digit code and a QR code that expire after five minutes. The handshake checks the code on both sides, so an old code is always rejected.
- The whole connection is encrypted: an ephemeral ECDH handshake bound to the pairing code sets up AES-256-GCM authenticated streams, and the code itself never travels in clear.
- When Wi-Fi Direct is not available, the app looks for the other phone on the shared Wi-Fi network (mDNS) and connects there. Same app, no setting to change.
- If the link drops mid-transfer, both phones reconnect automatically and resume from the bytes already saved instead of starting the files over. Screens stay awake while a transfer is connecting or running.
- Selection is per file: real thumbnails, sort by date or size, live counts and sizes for every album, and a summary grouped by destination folder.
- Documents are read from every volume (internal storage, SD card) and saved into `Documents/CopiaDati`.
- Photos and videos are picked from every album on every volume, internal storage and SD card included.

## Install

There is no published APK yet, so you build it yourself. The same APK works on both phones.

**Requirements:** Flutter (Dart 3.13.7 or newer), JDK 21 and Android SDK for API 36.

```
flutter pub get
flutter build apk --debug
adb install build/app/outputs/flutter-apk/app-debug.apk
```

For local checks, run the Flutter analyzer and widget/model tests, followed by the Android transfer-engine unit tests:

```
flutter analyze
flutter test
cd android && ./gradlew testDebugUnitTest
```

The tests cover Flutter snapshot parsing, formatting and key screens, as well as the native transfer protocol over loopback TCP sockets.

## Use it

1. Install the app on both phones and allow what it asks for (Wi-Fi and location to find the other phone, media for the gallery, contacts and messages for the data categories).
2. On the receiving phone tap *Receive data*. It shows a six-digit code and a QR code. Both expire after five minutes; tap *New code* whenever you want fresh ones.
3. On the sending phone tap *Send data*, tap the other device in the list, then type the code or scan the QR with the camera.
4. Pick what to move: photos and videos (all of them, or by album, or from the SD card), music, documents, or the data categories (contacts, SMS, calls). Then tap *Send*.
5. Leave both phones on the transfer screen until it says the transfer is complete. Received files are saved as they arrive.

Where things end up on the new phone:

```
Pictures/CopiaDati    photos
Movies/CopiaDati      videos
Music/CopiaDati       music
Documents/CopiaDati   documents
```

Contacts are imported straight into the contact list. SMS and calls land in the *Received log* inside the app.

Tips:

- Both phones on the same Wi-Fi network? Discovery works there too, even where Wi-Fi Direct doesn't.
- Sorting by largest first is the fastest way to check that your big videos made it across.
- For the cable route, plug the phones together (an OTG adapter if needed), pick *Connect via USB cable* on the phone with the host port, choose a direction, and copy. Only files travel this way.

## Troubleshooting

<details>
<summary><strong>It says "0 devices found"</strong></summary>
<br>

Keep the *Receive* screen open on the other phone, and make sure Wi-Fi and location are on. If Wi-Fi Direct is unavailable on one of the phones, connect both to the same Wi-Fi network: the device will show up automatically. Then tap *Search again*.

</details>

<details>
<summary><strong>The pairing code expired</strong></summary>
<br>

Codes live five minutes on purpose, so a code left on a screen can't be used later. Tap *New code* on the receiving phone and enter or scan the new one. Nothing else resets: the phones just wait.

</details>

<details>
<summary><strong>My documents don't show up in the list</strong></summary>
<br>

Reading documents (PDF, Word, Excel...) from anywhere on the storage needs *All files access*, which is a special Android permission. The app shows a *Grant file access* button that takes you straight to the system setting. Turn it on and come back to the list.

</details>

<details>
<summary><strong>USB cable: "No device detected"</strong></summary>
<br>

The phone that drives the copy is this one, so it needs the host (OTG) port. Plug the cable and tap the button again. On the other phone, pull down the USB notification and choose *File transfer* (MTP), otherwise its storage stays locked. Contacts, SMS and calls never travel over the cable, only files do.

</details>

<details>
<summary><strong>The QR code is not recognized</strong></summary>
<br>

Hold the phone steady and give it another try, or just type the six digits by hand. If the camera permission was denied, the code field is the way in: the QR is only a shortcut.

</details>

<details>
<summary><strong>I can't find the received SMS in my messaging app</strong></summary>
<br>

That is Android being strict: third-party apps can't write SMS and calls into the system. They are kept in the *Received log* inside Copia Dati, with sender, date and content, ready to consult.

</details>

## Good to know

- **Nothing leaves the phones.** No account, no server, no analytics: content only moves over the direct link between the two devices.
- **Permissions** are all tied to a concrete job:

| Permission | Why |
| --- | --- |
| Location | Wi-Fi Direct device discovery |
| Photos and media | Read gallery, music and documents |
| Contacts, SMS, call log | Export data to the new phone |
| All files access | Read documents (PDF, Word...) on every volume |
| Camera | Scan the pairing QR code |
| USB access | Read the phone connected by cable |

- Stopping a transfer midway keeps what already arrived; you can run another transfer for the rest.
- Wi-Fi Direct discovery needs location services on (Android asks for it), and both phones must be in range like any Wi-Fi device.

## More

- [Italian version](README.it.md)
- License: MIT, see [`LICENSE`](LICENSE).
- Built with Flutter and Dart for the interface, with a Kotlin Android bridge that reuses the existing transfer engine, Wi-Fi Direct, TCP protocol, MediaStore browsing, QR generation, Room database and USB host (MTP) support.
- Source layout: `lib/` for the Flutter screens and state; `android/app/src/main/java/com/vincenzo/copiadati` for the platform bridge and native transfer engine.