# Copia Dati

[![GitHub stars](https://img.shields.io/github/stars/vincenzosco/data-transfer-app?style=flat-square&label=stars&color=0E7A68)](https://github.com/vincenzosco/data-transfer-app/stargazers)
[![GitHub forks](https://img.shields.io/github/forks/vincenzosco/data-transfer-app?style=flat-square&label=forks&color=0E7A68)](https://github.com/vincenzosco/data-transfer-app/forks)
[![Android](https://img.shields.io/badge/Android-API%2030%2B-3DDC84?style=flat-square)](https://developer.android.com/about/versions/11)

**Italiano** | [**English**](#)

**Direct, offline transfer of photos, videos, music, documents, contacts, SMS and call logs between two Android phones.**

---

## Screenshots

| Home | Pairing (receiver) | Gallery browse | Transfer in progress | Received log |
|:---:|:---:|:---:|:---:|:---:|
| ![Home](screenshots/home.png) | ![Pairing](screenshots/receive.png) | ![Gallery](screenshots/gallery.png) | ![Transfer](screenshots/transfer.png) | ![Received log](screenshots/received.png) |

Dark mode:

| Home | Pairing (receiver) | Gallery browse | Transfer in progress | Received log |
|:---:|:---:|:---:|:---:|:---:|
| ![Home dark](screenshots/home-dark.png) | ![Pairing dark](screenshots/receive-dark.png) | ![Gallery dark](screenshots/gallery-dark.png) | ![Transfer dark](screenshots/transfer-dark.png) | ![Received log dark](screenshots/received-dark.png) |

---

## Features

- **Peer-to-peer over Wi-Fi Direct** — the two phones talk directly over TCP, with no internet, no cloud, no server and no account. When Wi-Fi Direct is unavailable, the app falls back to **automatic discovery over the shared Wi-Fi network** (mDNS): both phones find each other as long as they are connected to the same router.
- **Secure pairing** — the receiver shows a six-digit code and a QR code that **expire after five minutes**; the sender types the code in or scans it, and the handshake validates it on both sides, so a stale code is always rejected.
- **Full gallery coverage** — every photo and video on all volumes: internal storage, SD card, and every album, browsed from a navigation drawer with live counts and sizes.
- **Per-file selection** — real thumbnails, sort by date or size, and a running summary that groups the selection by destination folder.
- **Documents included** — PDF, Word, Excel, PowerPoint, text and more, read from every volume and saved into `Documents/CopiaDati`.
- **Contacts, SMS and call log** — exported as structured data and imported on the new phone; received SMS and calls are kept in an in-app log.
- **USB cable mode** — when Wi-Fi is not available, connect the two phones with a cable (MTP) and copy photos, videos, music and documents in either direction.
- **Bilingual UI** — Italian and English, switchable from the home screen.

---

## How it works

1. Open the app on both phones and choose a role: **Send data** or **Receive data**.
2. The receiver shows a six-digit code and its QR code; both expire after five minutes and can be regenerated at any time.
3. The sender finds the device, enters the code (or scans the QR), and the devices pair over Wi-Fi Direct.
4. The sender picks content from the gallery, albums, SD card, music, documents or data categories, then starts the transfer.
5. Files stream over a direct TCP connection; the receiver saves them into the MediaStore (`Pictures/CopiaDati`, `Movies/CopiaDati`, `Music/CopiaDati`, `Documents/CopiaDati`). Contacts, SMS and call logs are imported as data.

For the cable path: plug the phones together (OTG adapter if needed), choose **USB cable** on the host phone, pick a direction, and copy.

---

## Requirements

- **Android 11 or newer (API 30+)** on both phones.
- **Wi-Fi** (and location services) for Wi-Fi Direct discovery.
- A **USB-OTG-capable phone** is the host for cable transfers.

---

## Permissions

| Permission | Why |
| --- | --- |
| Location | Wi-Fi Direct device discovery |
| Photos and media | Read gallery, music and documents |
| Contacts, SMS, call log | Export data to the new phone |
| All files access | Read documents (PDF, Word...) on every volume |
| Camera | Scan the pairing QR code |
| USB access | Read the phone connected by cable |

---

## Building

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Open the project in Android Studio (latest stable) and run it on a device, or build from the command line as above. Unit tests cover the transfer protocol over loopback TCP sockets, including byte-exact integrity for many files, cancellation and the pairing handshake.

```bash
./gradlew testDebugUnitTest
```

---

## Tech stack

- Kotlin, Jetpack Compose (Material 3)
- Wi-Fi Direct (P2P) + a binary TCP protocol over loopback sockets
- MediaStore queries across all volumes and albums
- ZXing core for QR generation and decoding
- Room for the received SMS/call log database
- USB host API for MTP transfers over cable
