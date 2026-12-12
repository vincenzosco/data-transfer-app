import '../state/app_state.dart';

class AppStrings {
  const AppStrings(this.language);

  final String language;
  bool get isEnglish => language == 'en';
  String t(String italian, String english) => isEnglish ? english : italian;

  String get name => 'Copia Dati';
  String get send => t('Invia dati', 'Send data');
  String get receive => t('Ricevi dati', 'Receive data');
  String get usb => t('Collega via cavo USB', 'Connect by USB cable');
  String get received => t('Registro ricevuto', 'Received log');
  String get languageLabel => t('Lingua', 'Language');
  String get allowAccess => t('Consenti accessi', 'Allow access');
  String get waitingForPeers =>
      t('Cerco dispositivi vicini…', 'Looking for nearby devices…');
  String get refresh => t('Cerca di nuovo', 'Search again');
  String get back => t('Indietro', 'Back');
  String get connect => t('Collega', 'Connect');
  String get code => t('Codice di abbinamento', 'Pairing code');
  String get scanQr => t('Scansiona QR da una foto', 'Scan QR from a photo');
  String get newCode => t('Nuovo codice', 'New code');
  String get expires => t('Il codice scade tra', 'Code expires in');
  String get expired => t('Codice scaduto', 'Code expired');
  String get chooseContent => t('Scegli cosa inviare', 'Choose what to send');
  String get selectAll => t('Seleziona tutto', 'Select all');
  String get deselectAll => t('Deseleziona tutto', 'Deselect all');
  String get sort => t('Ordina', 'Sort');
  String get newest => t('Più recenti', 'Newest first');
  String get oldest => t('Più vecchi', 'Oldest first');
  String get largest => t('Più grandi', 'Largest first');
  String get smallest => t('Più piccoli', 'Smallest first');
  String get photosVideos => t('Foto e video', 'Photos & videos');
  String get music => t('Musica', 'Music');
  String get documents => t('Documenti', 'Documents');
  String get personalData =>
      t('Contatti, SMS e chiamate', 'Contacts, texts & calls');
  String get allMedia => t('Tutte le foto e i video', 'All photos and videos');
  String get internal => t('Memoria interna', 'Internal storage');
  String get albums => t('Raccolte', 'Albums');
  String get sdCard => t('Scheda SD', 'SD card');
  String get noContent =>
      t('Nessun contenuto in questa sezione.', 'Nothing in this section yet.');
  String get accessFiles =>
      t('Apri accesso a tutti i file', 'Allow access to all files');
  String get startTransfer => t('Invia selezionati', 'Send selected');
  String get transfer => t('Trasferimento', 'Transfer');
  String get preparing => t('Preparazione…', 'Preparing…');
  String get waitingData => t('In attesa dei dati…', 'Waiting for data…');
  String get currentItem => t('Elemento in corso', 'Current item');
  String get stop => t('Interrompi', 'Stop transfer');
  String get completed => t('Trasferimento completato', 'Transfer complete');
  String get cancelled => t('Trasferimento annullato', 'Transfer cancelled');
  String get failed => t('Trasferimento non riuscito', 'Transfer failed');
  String get noDevice => t('Nessun dispositivo rilevato', 'No device detected');
  String get usbIntro => t(
    'Collega i telefoni con un cavo USB e scegli “Trasferimento file” sull’altro dispositivo.',
    'Connect both phones with a USB cable and choose “File transfer” on the other device.',
  );
  String get requestUsb => t('Consenti accesso USB', 'Allow USB access');
  String get refreshUsb =>
      t('Ricontrolla collegamento', 'Check connection again');
  String get pull =>
      t('Ricevi da questo telefono', 'Copy from connected phone');
  String get push => t('Invia a questo telefono', 'Copy to connected phone');
  String get photos => t('Foto', 'Photos');
  String get videos => t('Video', 'Videos');
  String get contacts => t('Contatti', 'Contacts');
  String get sms => 'SMS';
  String get calls => t('Chiamate', 'Calls');
  String get noMessages => t('Nessun SMS ricevuto', 'No received messages');
  String get noCalls => t('Nessuna chiamata ricevuta', 'No received calls');
  String get clear => t('Svuota registro', 'Clear log');
  String get sent => t('Inviati', 'Sent');
  String get receivedLabel => t('Ricevuti', 'Received');
  String get running => t('Trasferimento in corso', 'Transfer in progress');
  String get sdUnavailable =>
      t('Accesso ai documenti non disponibile', 'Documents are not available');
  String selectedCount(int count) =>
      t('$count elementi selezionati', '$count items selected');
  String peerCount(int count) =>
      t('$count dispositivi trovati', '$count devices found');
  String get bytesLabel => t('trasferiti', 'transferred');
  String category(String key) => switch (key) {
    'image' => photos,
    'video' => videos,
    'audio' => music,
    'documents' => documents,
    'contacts' => contacts,
    'sms' => sms,
    'calls' => calls,
    _ => key,
  };

  String screenTitle(AppScreen screen) => switch (screen) {
    AppScreen.home => name,
    AppScreen.connectSend => send,
    AppScreen.connectReceive => receive,
    AppScreen.selectContent => chooseContent,
    AppScreen.transfer => transfer,
    AppScreen.received => received,
    AppScreen.usbConnect || AppScreen.usbSelect => usb,
  };
}

String formatBytes(int bytes) {
  if (bytes < 1000) return '$bytes B';
  const units = ['kB', 'MB', 'GB', 'TB'];
  var value = bytes.toDouble();
  var index = -1;
  do {
    value /= 1000;
    index++;
  } while (value >= 1000 && index < units.length - 1);
  final fractionDigits = value < 10 ? 1 : 0;
  return '${value.toStringAsFixed(fractionDigits)} ${units[index]}';
}

String formatRemaining(int expiresAt, DateTime now) {
  final seconds = ((expiresAt - now.millisecondsSinceEpoch) / 1000).ceil();
  if (seconds <= 0) return '0:00';
  final minutes = seconds ~/ 60;
  final remainder = seconds % 60;
  return '$minutes:${remainder.toString().padLeft(2, '0')}';
}

String transferProgress(Map<String, Object?> transfer) {
  final sent = transfer['sentBytes'] is num
      ? (transfer['sentBytes']! as num).toInt()
      : 0;
  final total = transfer['totalBytes'] is num
      ? (transfer['totalBytes']! as num).toInt()
      : 0;
  return '$sent / $total B';
}
