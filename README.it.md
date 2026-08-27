# Copia Dati

[![GitHub stars](https://img.shields.io/github/stars/vincenzosco/data-transfer-app?style=flat-square&label=stars&color=0E7A68)](https://github.com/vincenzosco/data-transfer-app/stargazers)
[![GitHub forks](https://img.shields.io/github/forks/vincenzosco/data-transfer-app?style=flat-square&label=forks&color=0E7A68)](https://github.com/vincenzosco/data-transfer-app/forks)
[![Android](https://img.shields.io/badge/Android-API%2030%2B-3DDC84?style=flat-square)](https://developer.android.com/about/versions/11)

[**Italiano**](#) | [**English**](README.md)

**Trasferimento diretto e offline di foto, video, musica, documenti, contatti, SMS e registro chiamate tra due telefoni Android.**

---

## Schermate

| Home | Abbinamento (ricevente) | Esplora galleria | Trasferimento in corso | Registro ricevuto |
|:---:|:---:|:---:|:---:|:---:|
| ![Home](screenshots/home.png) | ![Abbinamento](screenshots/receive.png) | ![Galleria](screenshots/gallery.png) | ![Trasferimento](screenshots/transfer.png) | ![Registro ricevuto](screenshots/received.png) |

Modalità scura:

| Home | Abbinamento (ricevente) | Esplora galleria | Trasferimento in corso | Registro ricevuto |
|:---:|:---:|:---:|:---:|:---:|
| ![Home scura](screenshots/home-dark.png) | ![Abbinamento scuro](screenshots/receive-dark.png) | ![Galleria scura](screenshots/gallery-dark.png) | ![Trasferimento scuro](screenshots/transfer-dark.png) | ![Registro ricevuto scuro](screenshots/received-dark.png) |

---

## Funzionalità

- **Peer-to-peer via Wi-Fi Direct** — i due telefoni comunicano direttamente su TCP, senza internet, senza cloud, senza server e senza account. Se Wi-Fi Direct non è disponibile, l'app ripiega sul **rilevamento automatico sulla rete Wi-Fi condivisa** (mDNS): i due telefoni si trovano finché sono connessi allo stesso router.
- **Abbinamento sicuro** — il ricevente mostra un codice a sei cifre e un QR code che **scadono dopo cinque minuti**; il mittente lo digita o lo scansiona e l'handshake lo verifica su entrambi i lati, quindi un codice vecchio viene sempre rifiutato.
- **Copertura completa della galleria** — tutte le foto e i video su ogni volume: memoria interna, scheda SD e ogni raccolta, esplorabili da un drawer con conteggi e dimensioni aggiornati.
- **Selezione per singolo file** — miniature reali, ordinamento per data o dimensione e un riepilogo che raggruppa la selezione per cartella di destinazione.
- **Documenti inclusi** — PDF, Word, Excel, PowerPoint, testo e altro, letti da ogni volume e salvati in `Documents/CopiaDati`.
- **Contatti, SMS e registro chiamate** — esportati come dati strutturati e importati sul telefono nuovo; SMS e chiamate ricevuti restano in un registro interno all'app.
- **Modalità via cavo USB** — quando il Wi-Fi non è disponibile, collega i due telefoni con un cavo (MTP) e copia foto, video, musica e documenti in entrambe le direzioni.
- **Interfaccia bilingue** — italiano e inglese, selezionabili dalla schermata iniziale.

---

## Come funziona

1. Apri l'app su entrambi i telefoni e scegli un ruolo: **Invia dati** o **Ricevi dati**.
2. Il ricevente mostra un codice a sei cifre e il suo QR code; entrambi scadono dopo cinque minuti e possono essere rigenerati in qualsiasi momento.
3. Il mittente trova il dispositivo, inserisce il codice (o scansiona il QR) e i dispositivi si abbinano via Wi-Fi Direct.
4. Il mittente sceglie i contenuti tra galleria, raccolte, scheda SD, musica, documenti o categorie di dati, poi avvia il trasferimento.
5. I file scorrono su una connessione TCP diretta; il ricevente li salva nel MediaStore (`Pictures/CopiaDati`, `Movies/CopiaDati`, `Music/CopiaDati`, `Documents/CopiaDati`). Contatti, SMS e registro chiamate vengono importati come dati.

Per la via del cavo: collega i due telefoni (adattatore OTG se serve), scegli **Collega via cavo USB** sul telefono host, seleziona una direzione e copia.

---

## Requisiti

- **Android 11 o successivo (API 30+)** su entrambi i telefoni.
- **Wi-Fi** (e servizi di localizzazione) per la ricerca Wi-Fi Direct.
- Per il trasferimento via cavo serve un telefono **host con supporto USB-OTG**.

---

## Permessi

| Permesso | Perché |
| --- | --- |
| Posizione | Ricerca dispositivi Wi-Fi Direct |
| Foto e contenuti multimediali | Lettura di galleria, musica e documenti |
| Contatti, SMS, registro chiamate | Esportazione dati sul telefono nuovo |
| Accesso a tutti i file | Lettura documenti (PDF, Word...) su ogni volume |
| Fotocamera | Scansione del QR code di abbinamento |
| Accesso USB | Lettura del telefono collegato via cavo |

---

## Compilazione

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Apri il progetto in Android Studio (ultima versione stabile) ed eseguilo su un dispositivo, oppure compila da riga di comando come sopra. I test unitari coprono il protocollo di trasferimento su socket TCP in loopback, inclusa l'integrità byte-per-byte di molti file, l'annullamento e l'handshake di abbinamento.

```bash
./gradlew testDebugUnitTest
```

---

## Tecnologie

- Kotlin, Jetpack Compose (Material 3)
- Wi-Fi Direct (P2P) + un protocollo TCP binario su socket in loopback
- Query MediaStore su tutti i volumi e le raccolte
- ZXing core per generazione e decodifica QR
- Room per il database del registro SMS/chiamate ricevuti
- USB host API per i trasferimenti MTP via cavo
