# Copia Dati

[![GitHub stars](https://img.shields.io/github/stars/vincenzosco/copia-dati?style=flat-square&label=stars&color=4F46E5)](https://github.com/vincenzosco/copia-dati/stargazers)
[![GitHub forks](https://img.shields.io/github/forks/vincenzosco/copia-dati?style=flat-square&label=forks&color=4F46E5)](https://github.com/vincenzosco/copia-dati/forks)
[![Android](https://img.shields.io/badge/Android-API%2030%2B-3DDC84?style=flat-square)](https://developer.android.com/about/versions/11)

**Direct, offline transfer of photos, videos, music, documents, contacts, SMS and call logs between two Android phones.**

**Trasferimento diretto e offline di foto, video, musica, documenti, contatti, SMS e registro chiamate tra due telefoni Android.**

---

## Screenshots / Schermate

| Home | Pairing (receiver) | Gallery browse | Received log |
|:---:|:---:|:---:|:---:|
| ![Home](screenshots/home.png) | ![Pairing](screenshots/receive.png) | ![Gallery](screenshots/gallery.png) | ![Received log](screenshots/received.png) |

---

## Features / Funzionalità

**English**

- **Peer-to-peer over Wi-Fi Direct** — the two phones talk directly over TCP, with no internet, no cloud, no server and no account.
- **Secure pairing** — the receiver shows a six-digit code and a QR code; the sender types it in or scans it, and the handshake validates it on both sides.
- **Full gallery coverage** — every photo and video on all volumes: internal storage, SD card, and every album, browsed from a navigation drawer with live counts and sizes.
- **Per-file selection** — real thumbnails, sort by date or size, and a running summary that groups the selection by destination folder.
- **Documents included** — PDF, Word, Excel, PowerPoint, text and more, read from every volume and saved into `Documents/CopiaDati`.
- **Contacts, SMS and call log** — exported as structured data and imported on the new phone; received SMS and calls are kept in an in-app log.
- **USB cable mode** — when Wi-Fi is not available, connect the two phones with a cable (MTP) and copy photos, videos, music and documents in either direction.
- **Bilingual UI** — Italian and English, switchable from the home screen.

**Italiano**

- **Peer-to-peer via Wi-Fi Direct** — i due telefoni comunicano direttamente su TCP, senza internet, senza cloud, senza server e senza account.
- **Abbinamento sicuro** — il ricevente mostra un codice a sei cifre e un QR code; il mittente lo digita o lo scansiona e l'handshake lo verifica su entrambi i lati.
- **Copertura completa della galleria** — tutte le foto e i video su ogni volume: memoria interna, scheda SD e ogni raccolta, esplorabili da un drawer con conteggi e dimensioni aggiornati.
- **Selezione per singolo file** — miniature reali, ordinamento per data o dimensione e un riepilogo che raggruppa la selezione per cartella di destinazione.
- **Documenti inclusi** — PDF, Word, Excel, PowerPoint, testo e altro, letti da ogni volume e salvati in `Documents/CopiaDati`.
- **Contatti, SMS e registro chiamate** — esportati come dati strutturati e importati sul telefono nuovo; SMS e chiamate ricevuti restano in un registro interno all'app.
- **Modalità via cavo USB** — quando il Wi-Fi non è disponibile, collega i due telefoni con un cavo (MTP) e copia foto, video, musica e documenti in entrambe le direzioni.
- **Interfaccia bilingue** — italiano e inglese, selezionabili dalla schermata iniziale.

---

## How it works / Come funziona

**English**

1. Open the app on both phones and choose a role: **Send data** or **Receive data**.
2. The receiver shows a six-digit code and its QR code.
3. The sender finds the device, enters the code (or scans the QR), and the devices pair over Wi-Fi Direct.
4. The sender picks content from the gallery, albums, SD card, music, documents or data categories, then starts the transfer.
5. Files stream over a direct TCP connection; the receiver saves them into the MediaStore (`Pictures/CopiaDati`, `Movies/CopiaDati`, `Music/CopiaDati`, `Documents/CopiaDati`). Contacts, SMS and call logs are imported as data.

For the cable path: plug the phones together (OTG adapter if needed), choose **USB cable** on the host phone, pick a direction, and copy.

**Italiano**

1. Apri l'app su entrambi i telefoni e scegli un ruolo: **Invia dati** o **Ricevi dati**.
2. Il ricevente mostra un codice a sei cifre e il suo QR code.
3. Il mittente trova il dispositivo, inserisce il codice (o scansiona il QR) e i dispositivi si abbinano via Wi-Fi Direct.
4. Il mittente sceglie i contenuti tra galleria, raccolte, scheda SD, musica, documenti o categorie di dati, poi avvia il trasferimento.
5. I file scorrono su una connessione TCP diretta; il ricevente li salva nel MediaStore (`Pictures/CopiaDati`, `Movies/CopiaDati`, `Music/CopiaDati`, `Documents/CopiaDati`). Contatti, SMS e registro chiamate vengono importati come dati.

Per la via del cavo: collega i due telefoni (adattatore OTG se serve), scegli **Collega via cavo USB** sul telefono host, seleziona una direzione e copia.

---

## Requirements / Requisiti

- **Android 11 or newer (API 30+)** on both phones.
- **Wi-Fi** (and location services) for Wi-Fi Direct discovery.
- A **USB-OTG-capable phone** is the host for cable transfers.
- **Android 11 o successivo (API 30+)** su entrambi i telefoni.
- **Wi-Fi** (e servizi di localizzazione) per la ricerca Wi-Fi Direct.
- Per il trasferimento via cavo serve un telefono **host con supporto USB-OTG**.

---

## Permissions / Permessi

| Permission | Why / Perché |
| --- | --- |
| Location / Posizione | Wi-Fi Direct device discovery / Ricerca dispositivi Wi-Fi Direct |
| Photos and media / Foto e contenuti multimediali | Read gallery, music and documents / Lettura di galleria, musica e documenti |
| Contacts, SMS, call log / Contatti, SMS, registro chiamate | Export data to the new phone / Esportazione dati sul telefono nuovo |
| All files access / Accesso a tutti i file | Read documents (PDF, Word...) on every volume / Lettura documenti (PDF, Word...) su ogni volume |
| Camera / Fotocamera | Scan the pairing QR code / Scansione del QR code di abbinamento |
| USB access / Accesso USB | Read the phone connected by cable / Lettura del telefono collegato via cavo |

---

## Building / Compilazione

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Open the project in Android Studio (latest stable) and run it on a device, or build from the command line as above. Unit tests cover the transfer protocol over loopback TCP sockets, including byte-exact integrity for many files, cancellation and the pairing handshake.

```bash
./gradlew testDebugUnitTest
```

---

## Tech stack / Tecnologie

- Kotlin, Jetpack Compose (Material 3)
- Wi-Fi Direct (P2P) + a binary TCP protocol over loopback sockets
- MediaStore queries across all volumes and albums
- ZXing core for QR generation and decoding
- Room for the received SMS/call log database
- USB host API for MTP transfers over cable
