package com.vincenzo.copiadati.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** Supported languages for the in-app selector. */
enum class Language(val tag: String) {
    ITALIAN("it"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): Language = entries.firstOrNull { it.tag == tag } ?: ITALIAN
    }
}

/** Composition local providing the current strings to all composables. */
val LocalStrings = staticCompositionLocalOf { Strings(Language.ITALIAN) }

/**
 * All user-facing strings, localized. Two instances (Italian and English) are
 * created: the active one is chosen from the in-app language selector and
 * provided through [LocalStrings] (UI) or the ViewModel (messages).
 */
class Strings(val language: Language) {

    private val isIt: Boolean get() = language == Language.ITALIAN

    private fun t(it: String, en: String): String = if (isIt) it else en

    private fun plural(n: Long, oneIt: String, manyIt: String, oneEn: String, manyEn: String): String =
        if (isIt) (if (n == 1L) oneIt else manyIt).replace("{n}", n.toString())
        else (if (n == 1L) oneEn else manyEn).replace("{n}", n.toString())

    // ------------------------------------------------------------ Common

    val back = t("Indietro", "Back")
    val cancel = t("Annulla", "Cancel")
    val done = t("Fine", "Done")
    val retry = t("Riprova", "Retry")
    val checkAgain = t("Controlla di nuovo", "Check again")
    val open = t("Apri", "Open")
    val close = t("Chiudi", "Close")
    val continueAction = t("Continua", "Continue")
    val stop = t("Interrompi", "Stop")
    val clear = t("Svuota", "Clear")
    val noItems = t("nessun elemento", "no items")
    val nothingSelected = t("nessun elemento selezionato", "nothing selected")
    val theOtherPhone = t("l'altro telefono", "the other phone")

    fun itemsCount(n: Long) = plural(n, "{n} elemento", "{n} elementi", "{n} item", "{n} items")
    fun smsCountText(n: Int) = t("$n SMS", "$n SMS")
    fun callsCountText(n: Int) = plural(n.toLong(), "{n} chiamata", "{n} chiamate", "{n} call", "{n} calls")

    // ------------------------------------------------------------- Home

    val homeTag = t("Trasferimento diretto", "Direct transfer")
    val ready = t("pronto", "ready")
    val transfersBetween = t("Trasferimenti tra due telefoni", "Transfers between two phones")
    val heroDescription = t(
        "Foto, video, musica, contatti, SMS e chiamate. Direttamente tra i dispositivi, senza internet.",
        "Photos, videos, music, contacts, SMS and calls. Directly between devices, no internet.",
    )
    val sendData = t("Invia dati", "Send data")
    val send = t("Invia", "Send")
    val sendDataSubtitle = t(
        "Scegli i contenuti e mandali all'altro telefono",
        "Pick content and send it to the other phone",
    )
    val receiveData = t("Ricevi dati", "Receive data")
    val receiveDataSubtitle = t(
        "Attendi i contenuti inviati dall'altro telefono",
        "Wait for content sent from the other phone",
    )
    val usbCable = t("Collega via cavo USB", "Connect via USB cable")
    val usbCableSubtitle = t(
        "Copia foto, video e musica tra i due telefoni",
        "Copy photos, videos and music between the two phones",
    )
    val allowAccess = t("Consenti accessi", "Allow access")
    fun permissionsBanner(n: Int) = t(
        "$n accesso/i da concedere per leggere i contenuti e usare Wi-Fi Direct.",
        "$n access(es) needed to read content and use Wi-Fi Direct.",
    )
    val receivedLog = t("Registro ricevuto", "Received log")
    val receivedLogEmpty = t(
        "SMS e chiamate arrivati dall'altro telefono finiscono qui.",
        "SMS and calls received from the other phone end up here.",
    )
    val receivedLogSaved = t(
        "Salvati qui nell'app, pronti da consultare.",
        "Saved here in the app, ready to view.",
    )
    val languageLabel = t("Lingua", "Language")
    val appName = t("Copia Dati", "Copia Dati")

    // ----------------------------------------------------------- Connect

    val directLinkSubtitle = t(
        "Wi-Fi Direct o rete Wi-Fi",
        "Wi-Fi Direct or Wi-Fi network",
    )
    val sendIntro = t(
        "Cerca i dispositivi vicini. Sull'altro telefono apri l'app e scegli \u201cRicevi\u201d: " +
            "ti mostrerà un codice da inserire o scansionare qui.",
        "Look for nearby devices. On the other phone open the app and choose \u201cReceive\u201d: " +
            "it will show a code to type in or scan here.",
    )
    val searchAgain = t("Cerca di nuovo", "Search again")
    val zeroDevices = t("0 dispositivi trovati", "0 devices found")
    val zeroDevicesHint = t(
        "Verifica che l'altro telefono sia aperto su \u201cRicevi\u201d e che Wi-Fi e posizione siano attivi. " +
            "Se Wi-Fi Direct non \u00e8 disponibile, collega entrambi i telefoni alla stessa rete Wi-Fi.",
        "Make sure the other phone is open on \u201cReceive\u201d and that Wi-Fi and location are on. " +
            "If Wi-Fi Direct is unavailable, connect both phones to the same Wi-Fi network.",
    )
    fun devicesFound(n: Int) = t("Dispositivi trovati: $n", "Devices found: $n")
    val inRange = t("in range", "in range")
    val connected = t("connesso", "connected")
    val connecting = t("Connessione in corso…", "Connecting…")
    val verifyingCode = t("verifica del codice di abbinamento", "checking pairing code")
    val connect = t("Collega", "Connect")
    fun pairingTitle(name: String) = t("Abbinamento con $name", "Pair with $name")
    val pairingText = t(
        "Inserisci il codice mostrato sull'altro telefono, oppure scansiona il suo QR code.",
        "Enter the code shown on the other phone, or scan its QR code.",
    )
    val scanQr = t("Scansiona QR code", "Scan QR code")
    val qrNotRecognized = t(
        "QR non riconosciuto. Riprova o inserisci il codice a mano.",
        "QR not recognized. Try again or enter the code manually.",
    )
    val cameraUnavailable = t(
        "Impossibile avviare la fotocamera. Inserisci il codice a mano.",
        "Couldn't open the camera. Enter the code manually.",
    )
    val cameraDenied = t(
        "Permesso fotocamera negato: inserisci il codice a mano.",
        "Camera permission denied: enter the code manually.",
    )
    val networkPeerLabel = t("rete Wi-Fi", "Wi-Fi network")
    val networkFallbackNote = t(
        "Wi-Fi Direct non disponibile. Cerco i dispositivi sulla rete Wi-Fi.",
        "Wi-Fi Direct unavailable. Looking for devices on the Wi-Fi network.",
    )
    val receiveNetworkHint = t(
        "Se Wi-Fi Direct non \u00e8 disponibile, assicurati che entrambi i telefoni siano connessi " +
            "alla stessa rete Wi-Fi: il dispositivo verr\u00e0 rilevato automaticamente.",
        "If Wi-Fi Direct is unavailable, make sure both phones are on the same Wi-Fi network: " +
            "the device will be detected automatically.",
    )
    val listening = t("IN ASCOLTO", "LISTENING")
    val readyToReceive = t("Pronto a ricevere", "Ready to receive")
    val pairingCode = t("Codice di abbinamento", "Pairing code")
    val newCode = t("Nuovo codice", "New code")
    val yourDevice = t("Il tuo dispositivo", "Your device")
    val receiveHint = t(
        "Sull'altro telefono scegli \u201cInvia dati\u201d, tocca questo dispositivo e inserisci " +
            "o scansiona il codice qui sopra: il trasferimento partirà da solo.",
        "On the other phone choose \u201cSend data\u201d, tap this device and enter or scan the " +
            "code above: the transfer will start on its own.",
    )
    val showCodeHint = t(
        "Mostra questo codice: chi invia lo inserisce a mano o lo scansiona con la fotocamera.",
        "Show this code: the sender enters it manually or scans it with the camera.",
    )
    val qrDescription = t("QR code del codice di abbinamento", "QR code of the pairing code")
    fun codeExpiresIn(time: String) = t("Scade tra $time", "Expires in $time")
    val codeExpired = t("Codice scaduto", "Code expired")
    val codeExpiredHint = t(
        "Il codice è scaduto. Generane uno nuovo per ricevere il trasferimento.",
        "The code has expired. Generate a new one to receive the transfer.",
    )

    // ------------------------------------------------------------ Select

    val exploreContent = t("Esplora contenuti", "Browse content")
    val sectionPhotosVideos = t("Foto e video", "Photos & videos")
    val all = t("Tutto", "All")
    val internalStorage = t("Memoria interna", "Internal storage")
    val sdCard = t("Scheda SD", "SD card")
    val collections = t("Raccolte", "Albums")
    val onSdCard = t("Sulla scheda SD", "On the SD card")
    val albumFallback = t("Raccolta", "Album")
    val otherContent = t("Altri contenuti", "Other content")
    val music = t("Musica", "Music")
    val documents = t("Documenti", "Documents")
    val data = t("Dati", "Data")
    val dataEntry = t("Contatti · SMS · Chiamate", "Contacts · SMS · Calls")
    val scopeAll = t("Tutte le foto e i video", "All photos and videos")
    val selectAll = t("Seleziona tutto", "Select all")
    val deselectAll = t("Deseleziona tutto", "Deselect all")
    val sort = t("Ordina", "Sort")
    val sortNewest = t("Più recenti", "Newest first")
    val sortOldest = t("Più vecchi", "Oldest first")
    val sortLargest = t("Più grandi", "Largest first")
    val sortSmallest = t("Più piccoli", "Smallest first")
    val filesAccessRequired = t("Accesso ai file richiesto", "File access required")
    val filesAccessHint = t(
        "Per leggere documenti (PDF, Word, Excel...) su tutta la memoria serve l'accesso a " +
            "tutti i file. Aprilo dalle impostazioni di sistema.",
        "To read documents (PDF, Word, Excel...) anywhere you need access to all files. " +
            "Open it from system settings.",
    )
    val grantFilesAccess = t("Apri accesso ai file", "Grant file access")
    val noElements = t("Nessun elemento", "No items")
    val noElementsHint = t(
        "In questo spazio non ci sono contenuti da inviare.",
        "There is nothing to send in this space.",
    )
    val dataSection = t("Rubrica, messaggi e registro", "Contacts, messages and call log")
    val dataNote = t(
        "Contatti e messaggi viaggiano come file di dati e vengono importati sul nuovo telefono.",
        "Contacts and messages travel as data files and are imported on the new phone.",
    )
    val logbook = t("Rubrica", "Contacts")
    val smsLog = t("Registro SMS", "SMS log")
    val callsLog = t("Registro chiamate", "Call log")
    val sendDirect = t("Invio diretto via Wi-Fi", "Direct send via Wi-Fi")

    // ---------------------------------------------------------- Transfer

    val stopTransferTitle = t("Interrompere il trasferimento?", "Stop the transfer?")
    val dataKept = t(
        "I dati già trasferiti vengono conservati.",
        "Data already transferred is kept.",
    )
    val dataKeptDone = t(
        "I dati già trasferiti sono stati conservati.",
        "Data already transferred has been kept.",
    )
    val copyingTitle = t("Copia in corso", "Copying")
    val sendingTitle = t("Invio in corso", "Sending")
    val receivingTitle = t("Ricezione", "Receiving")
    val preparing = t("PREPARAZIONE", "PREPARING")
    val waiting = t("IN ATTESA", "WAITING")
    val startingCopy = t("Avvio della copia…", "Starting the copy…")
    val preparingContent = t("Preparo i contenuti…", "Preparing content…")
    val waitingData = t("In attesa dei dati…", "Waiting for data…")
    val usbActiveNote = t(
        "Collegamento via cavo attivo. Non scollegare il cavo durante la copia.",
        "USB connection active. Don't unplug the cable during the copy.",
    )
    fun linkEstablished(name: String) = t(
        "Collegamento con $name stabilito.",
        "Connected to $name.",
    )
    val senderAboutToStart = t(
        "Il mittente sta per iniziare. Non chiudere l'app.",
        "The sender is about to start. Don't close the app.",
    )
    val currentItem = t("Elemento in corso", "Current item")
    val transferComplete = t("Trasferimento completato", "Transfer complete")
    val log = t("Registro", "Log")
    val openReceivedLog = t("Apri registro ricevuto", "Open received log")
    val cancelled = t("interrotto", "cancelled")
    val transferCancelled = t("Trasferimento annullato", "Transfer cancelled")
    val error = t("errore", "error")
    val transferFailed = t("Trasferimento non riuscito", "Transfer failed")

    // ----------------------------------------------------------- Received

    val receivedLogSubtitle = t("SMS e chiamate arrivati via Wi-Fi", "SMS and calls received via Wi-Fi")
    val receivedLogNote = t(
        "SMS e chiamate arrivati dall'altro telefono sono salvati qui, nell'app: Android non " +
            "permette di scriverli nel sistema.",
        "SMS and calls received from the other phone are saved here, in the app: Android " +
            "doesn't allow writing them to the system.",
    )
    val callsTab = t("CHIAMATE", "CALLS")
    val noMessages = t("0 messaggi", "0 messages")
    val noMessagesHint = t(
        "Quando riceverai SMS dall'altro telefono, li troverai qui.",
        "When you receive SMS from the other phone, you'll find them here.",
    )
    val noCalls = t("0 chiamate", "0 calls")
    val noCallsHint = t(
        "Il registro chiamate ricevuto dall'altro telefono finisce qui.",
        "The call log received from the other phone ends up here.",
    )
    val unknownNumber = t("(numero sconosciuto)", "(unknown number)")
    val incoming = t("Entrante", "Incoming")
    val outgoing = t("Uscente", "Outgoing")
    val missed = t("Persa", "Missed")
    val rejected = t("Rifiutata", "Rejected")
    val call = t("Chiamata", "Call")

    // ---------------------------------------------------------- USB connect

    val usbTitle = t("Via cavo USB", "USB cable")
    val mtpSubtitle = t("Collegamento MTP", "MTP connection")
    val usbIntro = t(
        "Collega i due telefoni con un cavo USB (usa un adattatore OTG se serve). " +
            "Nell'avviso USB dell'altro telefono scegli \u201cTrasferimento file\u201d.",
        "Connect the two phones with a USB cable (use an OTG adapter if needed). On the other " +
            "phone's USB notification choose \u201cFile transfer\u201d.",
    )
    val noDevice = t("Nessun dispositivo rilevato", "No device detected")
    val noDeviceHint = t(
        "Il telefono che comanda la connessione è questo: deve avere la porta host (OTG). " +
            "Collega il cavo e riprova.",
        "The phone controlling the connection is this one: it needs the host (OTG) port. " +
            "Plug in the cable and try again.",
    )
    val phoneConnected = t("Telefono collegato", "Phone connected")
    val usbPermissionNote = t(
        "Per leggere il telefono collegato serve il permesso di accesso USB.",
        "Reading the connected phone requires USB access permission.",
    )
    val allowUsbAccess = t("Consenti accesso", "Allow access")
    val mtpActive = t("MTP attivo · collegamento stabilito", "MTP active · link established")
    val copyDirection = t("Direzione della copia", "Copy direction")
    val pullTitle = t("Copia su questo telefono", "Copy to this phone")
    val pullSubtitle = t(
        "Prendi foto, video e musica dall'altro telefono",
        "Take photos, videos and music from the other phone",
    )
    val pushTitle = t("Copia sull'altro telefono", "Copy to the other phone")
    val pushSubtitle = t(
        "Invia foto, video e musica di questo telefono",
        "Send this phone's photos, videos and music",
    )
    val note = t("Nota", "Note")
    val usbNote = t(
        "Con il cavo si trasferiscono i file: foto, video e musica. Contatti, SMS e chiamate " +
            "non sono file e viaggiano via Wi-Fi.",
        "With the cable you transfer files: photos, videos and music. Contacts, SMS and calls " +
            "are not files and travel via Wi-Fi.",
    )

    // ---------------------------------------------------------- USB select

    val usbShortTitle = t("Via cavo", "USB")
    val pullWhat = t("Cosa copiare su questo telefono", "What to copy to this phone")
    val pushWhat = t("Cosa copiare sull'altro telefono", "What to copy to the other phone")
    val copyDirect = t("Copia diretta via cavo", "Direct copy via USB")
    val copy = t("Copia", "Copy")
    val usbSelectNote = t(
        "Contatti, SMS e chiamate non sono file: viaggiano solo via Wi-Fi.",
        "Contacts, SMS and calls are not files: they only travel via Wi-Fi.",
    )

    // -------------------------------------------------- Category labels

    val photo = t("Foto", "Photos")
    val video = t("Video", "Videos")
    val musicLabel = t("Musica", "Music")
    val contacts = t("Contatti", "Contacts")
    val sms = t("SMS", "SMS")
    val calls = t("Chiamate", "Calls")
    val documentsLabel = t("Documenti", "Documents")

    // -------------------------------------------------- ViewModel messages

    val missingPermissionsError = t(
        "Permessi mancanti: concedi gli accessi e riprova",
        "Missing permissions: grant access and try again",
    )
    val noDevicesFound = t(
        "Nessun dispositivo trovato. Tieni aperta la schermata Ricevi sull'altro telefono.",
        "No devices found. Keep the Receive screen open on the other phone.",
    )
    val transferCancelledMessage = t("Trasferimento annullato", "Transfer cancelled")
    val connectionFailed = t("Connessione non riuscita", "Connection failed")
    fun connectionFailedDetail(detail: String) = t(
        "Connessione non riuscita: $detail",
        "Connection failed: $detail",
    )
    val usbAccessDenied = t(
        "Accesso USB negato: senza permesso non posso leggere il telefono collegato.",
        "USB access denied: without permission I can't read the connected phone.",
    )
    fun usbReadFailed(detail: String) = t(
        "Impossibile leggere il telefono collegato: $detail",
        "Couldn't read the connected phone: $detail",
    )
    val usbCopyFailed = t("Errore durante la copia via cavo", "Error during the USB copy")
    val sendFailed = t("Errore durante l'invio", "Error while sending")
    val receiveFailed = t("Errore durante la ricezione", "Error while receiving")
    fun readContentFailed(detail: String) = t(
        "Impossibile leggere i contenuti: $detail",
        "Couldn't read the content: $detail",
    )
    val noFilesToSend = t("Nessun file da inviare", "No files to send")
    fun fileUnreadable(name: String) = t("File non leggibile: $name", "Unreadable file: $name")
    fun copiedSummary(completed: Int, total: Int, seconds: Long) = t(
        "Copiati $completed elementi su $total in ${seconds}s",
        "Copied $completed of $total items in ${seconds}s",
    )
    val notCopied = t("non copiato", "not copied")
    fun failedItemsSummary(n: Int) = t(
        "$n elementi non riusciti",
        "$n failed items",
    )

    // --------------------------------------------------- Engine messages

    val noPeerConnected = t(
        "Nessun dispositivo si è connesso. Riprova.",
        "No device connected. Try again.",
    )
    val networkAddressUnavailable = t(
        "Indirizzo di rete non disponibile",
        "Network address unavailable",
    )
    val peerUnreachable = t(
        "Impossibile raggiungere il dispositivo collegato",
        "Couldn't reach the connected device",
    )
    val handshakeFailed = t("Handshake non riuscito", "Handshake failed")
    val noDataToSend = t("Nessun dato da inviare", "No data to send")
    fun sendInterrupted(detail: String) = t(
        "Invio interrotto: $detail",
        "Send interrupted: $detail",
    )
    val receiveInterrupted = t(
        "Ricezione interrotta: il mittente ha chiuso la connessione o si è verificato un errore",
        "Receiving interrupted: the sender closed the connection or an error occurred",
    )
    val insufficientPermissions = t(
        "Permessi insufficienti per leggere i contenuti selezionati",
        "Insufficient permissions to read the selected content",
    )
    fun sentSummary(n: Int, seconds: Long) = t(
        "Inviati $n elementi in ${seconds}s",
        "Sent $n items in ${seconds}s",
    )
    fun receivedSummary(n: Int, seconds: Long) = t(
        "Ricevuti $n elementi in ${seconds}s",
        "Received $n items in ${seconds}s",
    )
    fun itemNotSaved(name: String) = t("$name: non salvato", "$name: not saved")
    fun categoryCount(category: String, n: Int) = t("$category: $n", "$category: $n")

    // ------------------------------------------------ Protocol messages

    val invalidHandshake = t("Handshake non valido", "Invalid handshake")
    val bothSending = t(
        "Entrambi i dispositivi stanno inviando: su un telefono scegli Ricevi",
        "Both devices are sending: choose Receive on one phone",
    )
    val bothWaiting = t(
        "Entrambi i dispositivi sono in attesa: su un telefono scegli Invia",
        "Both devices are waiting: choose Send on one phone",
    )
    val myCodeMissing = t(
        "Codice di abbinamento mancante sul mio dispositivo",
        "Pairing code missing on my device",
    )
    val peerCodeMissing = t(
        "Codice di abbinamento mancante sull'altro dispositivo",
        "Pairing code missing on the other device",
    )
    val codeInvalid = t(
        "Codice di abbinamento non valido: controlla il codice mostrato dall'altro telefono",
        "Invalid pairing code: check the code shown on the other phone",
    )
    fun unknownSize(name: String) = t(
        "Dimensione sconosciuta per: $name",
        "Unknown size for: $name",
    )
    val streamEndedEarly = t(
        "Lettura terminata prima del previsto",
        "Stream ended earlier than expected",
    )
    val writeStreamFailed = t(
        "Impossibile aprire lo stream di scrittura",
        "Couldn't open the output stream",
    )

    // -------------------------------------------- USB host manager messages

    val usbOpenFailed = t(
        "Impossibile aprire il dispositivo USB. Scollega e riprova.",
        "Couldn't open the USB device. Unplug and try again.",
    )
    val mtpModeRequired = t(
        "Il telefono collegato non è in modalità Trasferimento file (MTP). " +
            "Apri l'avviso USB sul telefono collegato e scegli \u201cTrasferimento file\u201d.",
        "The connected phone is not in File transfer (MTP) mode. Open the USB notification " +
            "on the connected phone and choose \u201cFile transfer\u201d.",
    )

    // ------------------------------------------ Wi-Fi Direct manager messages

    val wifiDirectUnavailable = t(
        "Wi-Fi Direct non disponibile: controlla che il Wi-Fi sia acceso",
        "Wi-Fi Direct unavailable: make sure Wi-Fi is on",
    )
    val wifiDirectUnsupported = t(
        "Wi-Fi Direct non supportato su questo dispositivo",
        "Wi-Fi Direct not supported on this device",
    )
    fun discoveryFailed(reason: Int) = t(
        "Ricerca dispositivi non riuscita (codice $reason). Assicurati che la posizione sia attiva e riprova.",
        "Device search failed (code $reason). Make sure location is on and try again.",
    )
    val locationDenied = t(
        "Permessi di posizione non concessi: impossibile cercare dispositivi",
        "Location permission not granted: can't search for devices",
    )
    val wifiPermissionDenied = t(
        "Permessi Wi-Fi non concessi: impossibile cercare dispositivi",
        "Wi-Fi permissions not granted: can't search for devices",
    )
    fun connectionRejected(reason: Int) = t(
        "Connessione rifiutata (codice $reason). Riprova.",
        "Connection rejected (code $reason). Try again.",
    )
    val wifiConnectDenied = t(
        "Permessi Wi-Fi non concessi: impossibile connettersi",
        "Wi-Fi permissions not granted: can't connect",
    )
}

/** Label for a sort order option. */
fun Strings.sortLabel(order: SortOrder): String = when (order) {
    SortOrder.NEWEST -> sortNewest
    SortOrder.OLDEST -> sortOldest
    SortOrder.SIZE_DESC -> sortLargest
    SortOrder.SIZE_ASC -> sortSmallest
}
