<h1 align="center">Copia Dati</h1>

<p align="center">
  <strong>Sposta foto, video, musica, documenti, contatti, SMS e registro chiamate sul telefono Android nuovo.</strong><br>
  I due telefoni si collegano direttamente: Wi-Fi Direct, la rete Wi-Fi che hai già, oppure un cavo USB.
</p>

<p align="center">
  <a href="#schermate">Schermate</a> ·
  <a href="#installazione">Installazione</a> ·
  <a href="#come-si-usa">Come si usa</a> ·
  <a href="#se-qualcosa-non-va">Se qualcosa non va</a> ·
  <a href="README.md">English</a>
</p>

<p align="center">
  <a href="https://developer.android.com/about/versions/11"><img src="https://img.shields.io/badge/Android-API%2030%2B-3DDC84?style=flat-square" alt="Android 11 e successivi"></a>
  <img src="https://img.shields.io/badge/link-Wi--Fi%20Direct%20%C2%B7%20Wi--Fi%20%C2%B7%20USB-1D4E80?style=flat-square" alt="Collegamento via Wi-Fi Direct, rete Wi-Fi condivisa o cavo USB">
  <img src="https://img.shields.io/badge/UI-Italiano%20%C2%B7%20English-1D4E80?style=flat-square" alt="Interfaccia in italiano e inglese">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-1D4E80?style=flat-square" alt="Licenza MIT"></a>
</p>

<p align="center">
  <img src="screenshots/transfer.png" width="600" alt="La schermata di trasferimento mentre viene copiato un gruppo di file, con il file corrente e l'avanzamento complessivo">
  <br>
  <sub>Un trasferimento in corso. Entrambi i telefoni restano su questa schermata fino all'ultimo file.</sub>
</p>

Copia Dati gira su Android 11 e successivi e sposta i tuoi contenuti dal telefono vecchio a quello nuovo in una volta sola. Niente account, niente cloud, niente server: i due telefoni si trovano da soli e i dati vanno dritti dall'uno all'altro. L'interfaccia è in italiano e inglese.

## Schermate

| Home | Abbinamento (ricevente) | Esplora galleria | Trasferimento in corso | Registro ricevuto |
|:---:|:---:|:---:|:---:|:---:|
| ![Schermata iniziale con le azioni Invia e Ricevi, cavo USB e registro ricevuto](screenshots/home.png) | ![Schermata Ricevi con codice di abbinamento a sei cifre e relativo QR code](screenshots/receive.png) | ![Esplorazione della galleria con raccolte e conteggi](screenshots/gallery.png) | ![Schermata di trasferimento con file corrente e avanzamento](screenshots/transfer.png) | ![Registro ricevuto con gli SMS importati](screenshots/received.png) |

<details>
<summary><strong>Modalità scura</strong> Le stesse schermate con il tema scuro.</summary>
<br>

| Home | Abbinamento (ricevente) | Esplora galleria | Trasferimento in corso | Registro ricevuto |
|:---:|:---:|:---:|:---:|:---:|
| ![Schermata iniziale in modalità scura](screenshots/home-dark.png) | ![Schermata Ricevi in modalità scura](screenshots/receive-dark.png) | ![Esplorazione della galleria in modalità scura](screenshots/gallery-dark.png) | ![Schermata di trasferimento in modalità scura](screenshots/transfer-dark.png) | ![Registro ricevuto in modalità scura](screenshots/received-dark.png) |

</details>

## Come aiuta

- **Va bene per:** passare a un telefono Android nuovo: foto, video, musica, documenti, contatti, SMS e registro chiamate, tutto insieme e senza internet.
- **Non serve per:** iPhone o computer (entrambi i telefoni devono essere Android) e per rimettere SMS e chiamate nelle app di sistema. Android non permette di scriverli lì, quindi finiscono nel *Registro ricevuto* dentro l'app. I contatti invece entrano nella rubrica. Il cavo USB copia solo i file.

Qualche dettaglio che conta quando si spostano gigabyte di roba:

- Il ricevente mostra un codice a sei cifre e un QR code che scadono dopo cinque minuti. L'handshake verifica il codice su entrambi i lati, quindi un codice vecchio viene sempre rifiutato.
- Tutta la connessione è cifrata: un handshake ECDH effimero legato al codice di abbinamento stabilisce flussi AES-256-GCM autenticati, e il codice non viaggia mai in chiaro.
- Quando Wi-Fi Direct non c'è, l'app cerca l'altro telefono sulla rete Wi-Fi condivisa (mDNS) e si collega lì. Stessa app, nessuna impostazione da cambiare.
- Se la connessione cade a metà trasferimento, i due telefoni si ricollegano da soli e riprendono dai byte già salvati invece di ricominciare i file da capo. Gli schermi restano accesi mentre il trasferimento si collega o è in corso.
- La selezione è per singolo file: miniature reali, ordinamento per data o dimensione, conteggi e dimensioni aggiornati per ogni raccolta, e un riepilogo raggruppato per cartella di destinazione.
- I documenti si leggono da ogni volume (memoria interna, scheda SD) e finiscono in `Documents/CopiaDati`.
- Foto e video si scelgono da ogni raccolta su ogni volume, scheda SD compresa.

## Installazione

Non ci sono APK pubblicati, quindi puoi compilarlo in locale. Lo stesso APK va bene per entrambi i telefoni.

**Requisiti:** Flutter (Dart 3.13.7 o successivo), JDK 21 e Android SDK per API 36.

```
flutter pub get
flutter build apk --debug
adb install build/app/outputs/flutter-apk/app-debug.apk
```

Per i controlli locali, esegui l'analisi e i test Flutter, poi i test unitari del motore di trasferimento Android:

```
flutter analyze
flutter test
cd android && ./gradlew testDebugUnitTest
```

I test coprono parsing dello snapshot, formattazione e schermate principali Flutter, oltre al protocollo nativo su socket TCP in loopback.

## Come si usa

1. Installa l'app su entrambi i telefoni e concedi i permessi che chiede (Wi-Fi e posizione per trovare l'altro telefono, contenuti multimediali per la galleria, contatti e messaggi per le categorie di dati).
2. Sul telefono che riceve tocca *Ricevi dati*. Mostra un codice a sei cifre e un QR code. Entrambi scadono dopo cinque minuti; tocca *Nuovo codice* quando vuoi codici freschi.
3. Sul telefono che invia tocca *Invia dati*, tocca l'altro dispositivo nell'elenco, poi digita il codice o scansiona il QR con la fotocamera.
4. Scegli cosa spostare: foto e video (tutte, per raccolta, o dalla scheda SD), musica, documenti, oppure le categorie di dati (contatti, SMS, chiamate). Poi tocca *Invia*.
5. Lascia entrambi i telefoni sulla schermata di trasferimento fino a *Trasferimento completato*. I file ricevuti vengono salvati man mano.

Dove finisce tutto sul telefono nuovo:

```
Pictures/CopiaDati    foto
Movies/CopiaDati      video
Music/CopiaDati       musica
Documents/CopiaDati   documenti
```

I contatti finiscono direttamente nella rubrica. SMS e chiamate finiscono nel *Registro ricevuto* dentro l'app.

Consigli:

- Entrambi i telefoni sulla stessa rete Wi-Fi? Anche lì il rilevamento funziona, perfino dove Wi-Fi Direct non va.
- Ordinare dal più grande è il modo più rapido per verificare che i video grossi siano arrivati.
- Per la via del cavo, collega i due telefoni (adattatore OTG se serve), scegli *Collega via cavo USB* sul telefono con porta host, indica una direzione e copia. Così viaggiano solo i file.

## Se qualcosa non va

<details>
<summary><strong>Segnala "0 dispositivi trovati"</strong></summary>
<br>

Tieni aperta la schermata *Ricevi* sull'altro telefono e controlla che Wi-Fi e posizione siano attivi. Se Wi-Fi Direct non è disponibile su uno dei due, collega entrambi alla stessa rete Wi-Fi: il dispositivo apparirà automaticamente. Poi tocca *Cerca di nuovo*.

</details>

<details>
<summary><strong>Il codice di abbinamento è scaduto</strong></summary>
<br>

I codici durano cinque minuti apposta, così un codice lasciato sullo schermo non può essere usato dopo. Tocca *Nuovo codice* sul telefono che riceve e digita o scansiona quello nuovo. Il resto non si azzera: i due telefoni aspettano e basta.

</details>

<details>
<summary><strong>I miei documenti non compaiono nell'elenco</strong></summary>
<br>

Per leggere documenti (PDF, Word, Excel...) ovunque sulla memoria serve *Accesso a tutti i file*, un permesso speciale di Android. L'app mostra un pulsante *Apri accesso ai file* che porta dritto all'impostazione di sistema. Attivalo e torna all'elenco.

</details>

<details>
<summary><strong>Cavo USB: "Nessun dispositivo rilevato"</strong></summary>
<br>

Il telefono che comanda la copia è questo, quindi deve avere la porta host (OTG). Collega il cavo e tocca di nuovo il pulsante. Sull'altro telefono, apri la notifica USB e scegli *Trasferimento file* (MTP), altrimenti la sua memoria resta bloccata. Contatti, SMS e chiamate sul cavo non viaggiano mai, solo i file.

</details>

<details>
<summary><strong>Il QR code non viene riconosciuto</strong></summary>
<br>

Tieni fermo il telefono e riprova, oppure digita le sei cifre a mano. Se il permesso fotocamera è stato negato, il campo del codice è la strada: il QR è solo una scorciatoia.

</details>

<details>
<summary><strong>Non trovo gli SMS ricevuti nell'app di messaggi</strong></summary>
<br>

È Android che è rigido: le app di terze parti non possono scrivere SMS e chiamate nel sistema. Restano nel *Registro ricevuto* dentro Copia Dati, con mittente, data e contenuto, pronti da consultare.

</details>

## Buono a sapersi

- **Nulla esce dai telefoni.** Niente account, niente server, niente analytics: i contenuti viaggiano solo sul collegamento diretto tra i due dispositivi.
- **Permessi**, ognuno legato a un compito concreto:

| Permesso | Perché |
| --- | --- |
| Posizione | Ricerca dispositivi Wi-Fi Direct |
| Foto e contenuti multimediali | Lettura di galleria, musica e documenti |
| Contatti, SMS, registro chiamate | Esportazione dati sul telefono nuovo |
| Accesso a tutti i file | Lettura documenti (PDF, Word...) su ogni volume |
| Fotocamera | Scansione del QR code di abbinamento |
| Accesso USB | Lettura del telefono collegato via cavo |

- Se interrompi un trasferimento a metà, ciò che è già arrivato resta; puoi farne un altro per il resto.
- La ricerca Wi-Fi Direct richiede i servizi di localizzazione attivi (Android lo chiede) e i due telefoni devono essere in portata come qualsiasi dispositivo Wi-Fi.

## Altro

- [Versione inglese](README.md)
- Licenza: MIT, vedi [`LICENSE`](LICENSE).
- Interfaccia realizzata in Flutter e Dart; il bridge Android in Kotlin riutilizza il motore di trasferimento, Wi-Fi Direct, protocollo TCP, MediaStore, generazione QR, database Room e supporto USB host (MTP) già esistenti.
- Struttura del codice: `lib/` contiene schermate e stato Flutter; `android/app/src/main/java/com/vincenzo/copiadati` contiene bridge e motore Android.