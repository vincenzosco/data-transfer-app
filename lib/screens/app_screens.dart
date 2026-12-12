import 'dart:async';
import 'dart:typed_data';

import 'package:flutter/material.dart';

import '../l10n/strings.dart';
import '../state/app_controller.dart';
import '../state/app_state.dart';
import '../theme/app_theme.dart';

class HomeScreen extends StatelessWidget {
  const HomeScreen({
    required this.controller,
    required this.state,
    required this.strings,
    super.key,
  });

  final AppController controller;
  final AppState state;
  final AppStrings strings;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    return Scaffold(
      appBar: AppBar(
        title: Row(
          children: [
            Container(
              width: 32,
              height: 32,
              decoration: BoxDecoration(
                color: palette.tealSoft,
                borderRadius: BorderRadius.circular(10),
              ),
              alignment: Alignment.center,
              child: Icon(
                Icons.swap_horiz_rounded,
                size: 21,
                color: palette.teal,
              ),
            ),
            const SizedBox(width: 10),
            Text(strings.name),
          ],
        ),
        actions: [
          PopupMenuButton<String>(
            tooltip: strings.languageLabel,
            icon: const Icon(Icons.language_rounded),
            onSelected: (language) =>
                controller.action('changeLanguage', {'language': language}),
            itemBuilder: (_) => const [
              PopupMenuItem(value: 'it', child: Text('Italiano')),
              PopupMenuItem(value: 'en', child: Text('English')),
            ],
          ),
        ],
      ),
      body: SafeArea(
        top: false,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 16, 20, 28),
          children: [
            Text(
              strings.t('Trasferimento diretto', 'Direct transfer'),
              style: theme.textTheme.labelMedium?.copyWith(color: palette.teal),
            ),
            const SizedBox(height: 8),
            Text(
              strings.t(
                'Tra telefoni\nsenza passaggi',
                'Phone to phone,\nnothing in between',
              ),
              style: theme.textTheme.headlineLarge,
            ),
            const SizedBox(height: 8),
            Text(
              strings.t(
                'Foto, video, musica, contatti e messaggi passano direttamente da un dispositivo all’altro.',
                'Photos, videos, music, contacts and messages move directly between devices.',
              ),
              style: theme.textTheme.bodyMedium?.copyWith(
                color: palette.softInk,
              ),
            ),
            const SizedBox(height: 20),
            _PhoneLink(
              firstLabel: strings.t('Questo telefono', 'This phone'),
              secondLabel: strings.t('Telefono vicino', 'Nearby phone'),
            ),
            const SizedBox(height: 24),
            if (state.missingPermissions.isNotEmpty) ...[
              _Notice(
                icon: Icons.shield_outlined,
                title: strings.t(
                  'Accessi da concedere',
                  'A few permissions are needed',
                ),
                detail: strings.t(
                  '${state.missingPermissions.length} accessi per leggere i dati e usare Wi‑Fi Direct.',
                  '${state.missingPermissions.length} permissions to read data and use Wi‑Fi Direct.',
                ),
                action: strings.allowAccess,
                onPressed: () => controller.action('requestPermissions'),
              ),
              const SizedBox(height: 16),
            ],
            _HomeAction(
              icon: Icons.north_east_rounded,
              title: strings.send,
              detail: strings.t(
                'Scegli i contenuti da inviare',
                'Choose what to send',
              ),
              trailing: Icons.arrow_forward_rounded,
              onTap: () => controller.action('startSend'),
              prominent: true,
            ),
            const SizedBox(height: 10),
            _HomeAction(
              icon: Icons.south_west_rounded,
              title: strings.receive,
              detail: strings.t(
                'Mostra un codice per ricevere',
                'Show a code to receive data',
              ),
              trailing: Icons.arrow_forward_rounded,
              onTap: () => controller.action('startReceive'),
            ),
            const SizedBox(height: 24),
            _SectionLabel(strings.t('Altri strumenti', 'More options')),
            const SizedBox(height: 10),
            Card(
              clipBehavior: Clip.antiAlias,
              child: Column(
                children: [
                  _CompactAction(
                    icon: Icons.cable_rounded,
                    title: strings.usb,
                    detail: strings.t(
                      'Foto, video, musica e documenti via MTP',
                      'Photos, videos, music and documents over MTP',
                    ),
                    onTap: () => controller.action('openUsbMode'),
                  ),
                  const Divider(height: 1, indent: 56),
                  _CompactAction(
                    icon: Icons.receipt_long_outlined,
                    title: strings.received,
                    detail: strings.t(
                      '${state.receivedSms.length} SMS · ${state.receivedCalls.length} chiamate',
                      '${state.receivedSms.length} texts · ${state.receivedCalls.length} calls',
                    ),
                    onTap: () => controller.action('openReceived'),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 18),
            Row(
              children: [
                Icon(
                  Icons.wifi_tethering_rounded,
                  size: 17,
                  color: palette.softInk,
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    strings.t(
                      'Wi‑Fi Direct o rete locale · nessun account',
                      'Wi‑Fi Direct or local network · no account',
                    ),
                    style: theme.textTheme.bodySmall?.copyWith(
                      color: palette.softInk,
                    ),
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class ConnectScreen extends StatelessWidget {
  const ConnectScreen({
    required this.controller,
    required this.state,
    required this.strings,
    required this.receiving,
    super.key,
  });

  final AppController controller;
  final AppState state;
  final AppStrings strings;
  final bool receiving;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: _AppBar(
        title: strings.screenTitle(
          receiving ? AppScreen.connectReceive : AppScreen.connectSend,
        ),
        controller: controller,
        backTooltip: strings.back,
      ),
      body: SafeArea(
        top: false,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 12, 20, 28),
          children: [
            if (receiving) ...[
              _PhoneLink(
                firstLabel: strings.t('Telefono vicino', 'Nearby phone'),
                secondLabel: strings.t('Questo telefono', 'This phone'),
              ),
              const SizedBox(height: 16),
              _ReceivePairing(
                controller: controller,
                state: state,
                strings: strings,
              ),
              const SizedBox(height: 16),
              _StatusText(
                icon: Icons.wifi_tethering_rounded,
                title: strings.t('In ascolto', 'Listening'),
                detail:
                    state.networkNotice ??
                    strings.t(
                      'Pronto a ricevere da un telefono vicino.',
                      'Ready to receive from a nearby phone.',
                    ),
              ),
            ] else ...[
              Text(
                strings.t('Cerca l’altro telefono', 'Find the other phone'),
                style: Theme.of(context).textTheme.headlineSmall,
              ),
              const SizedBox(height: 8),
              Text(
                strings.t(
                  'Apri “Ricevi” sull’altro dispositivo. Quando compare qui, inserisci il codice che mostra.',
                  'Open “Receive” on the other phone. When it appears here, enter the code it shows.',
                ),
                style: Theme.of(context).textTheme.bodyMedium
                    ?.copyWith(color: AppPalette.of(context).softInk),
              ),
              const SizedBox(height: 18),
              _PhoneLink(
                firstLabel: strings.t('Questo telefono', 'This phone'),
                secondLabel: strings.t('In attesa', 'Waiting'),
              ),
              const SizedBox(height: 18),
              FilledButton.tonalIcon(
                onPressed: () => controller.action('refreshDiscovery'),
                icon: const Icon(Icons.refresh_rounded),
                label: Text(strings.refresh),
                style: FilledButton.styleFrom(
                  minimumSize: const Size.fromHeight(50),
                ),
              ),
              const SizedBox(height: 12),
              if (state.networkNotice != null)
                _Notice(
                  icon: Icons.wifi_rounded,
                  title: strings.t('Rete locale', 'Local network'),
                  detail: state.networkNotice!,
                ),
              if (state.discoveryError != null && state.peers.isEmpty)
                _Notice(
                  icon: Icons.info_outline,
                  title: strings.t('Ricerca dispositivi', 'Device search'),
                  detail: state.discoveryError!,
                ),
              if (state.connecting) ...[
                const SizedBox(height: 10),
                const LinearProgressIndicator(),
              ],
              if (state.peers.isNotEmpty) ...[
                const SizedBox(height: 12),
                _SectionLabel(strings.peerCount(state.peers.length)),
                ...state.peers.map(
                  (peer) => Padding(
                    padding: const EdgeInsets.only(top: 9),
                    child: _HomeAction(
                      icon: Icons.smartphone_rounded,
                      title:
                          (peer['name'] as String?) ??
                          strings.t('Dispositivo', 'Device'),
                      detail: peer['port'] is int && peer['port'] != 0
                          ? strings.t('Rete Wi‑Fi', 'Wi‑Fi network')
                          : strings.t('Wi‑Fi Direct', 'Wi‑Fi Direct'),
                      trailing: Icons.arrow_forward_rounded,
                      onTap: () => _enterCode(context, peer),
                    ),
                  ),
                ),
              ] else if (state.discoveryError == null && !state.connecting) ...[
                const SizedBox(height: 20),
                Center(
                  child: Padding(
                    padding: const EdgeInsets.symmetric(vertical: 18),
                    child: Text(
                      strings.waitingForPeers,
                      style: Theme.of(context).textTheme.bodyMedium
                          ?.copyWith(color: AppPalette.of(context).softInk),
                    ),
                  ),
                ),
              ],
            ],
          ],
        ),
      ),
    );
  }

  Future<void> _enterCode(
    BuildContext context,
    Map<String, Object?> peer,
  ) async {
    final code = TextEditingController();
    await showDialog<void>(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, refresh) => AlertDialog(
          title: Text(strings.t('Codice di abbinamento', 'Pairing code')),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                strings.t(
                  'Inserisci il codice a 6 cifre mostrato sull’altro telefono.',
                  'Enter the six-digit code shown on the other phone.',
                ),
              ),
              const SizedBox(height: 16),
              TextField(
                controller: code,
                keyboardType: TextInputType.number,
                maxLength: 6,
                autofocus: true,
                textAlign: TextAlign.center,
                style: const TextStyle(
                  fontSize: 24,
                  letterSpacing: 7,
                  fontFeatures: [FontFeature.tabularFigures()],
                ),
                decoration: InputDecoration(
                  labelText: strings.code,
                  counterText: '',
                ),
                onChanged: (_) => refresh(() {}),
              ),
              TextButton.icon(
                onPressed: () async {
                  final scanned = await controller.value<String>('scanQrPhoto');
                  if (scanned != null &&
                      scanned.length == 6 &&
                      int.tryParse(scanned) != null) {
                    code.text = scanned;
                    refresh(() {});
                  }
                },
                icon: const Icon(Icons.qr_code_2_rounded),
                label: Text(strings.scanQr),
              ),
            ],
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(dialogContext),
              child: Text(strings.back),
            ),
            FilledButton(
              onPressed: code.text.length != 6
                  ? null
                  : () {
                      controller.action('connectToPeer', {
                        'name': peer['name'],
                        'address': peer['address'],
                        'port': peer['port'] ?? 0,
                        'code': code.text,
                      });
                      Navigator.pop(dialogContext);
                    },
              child: Text(strings.connect),
            ),
          ],
        ),
      ),
    );
    code.dispose();
  }
}

class _ReceivePairing extends StatefulWidget {
  const _ReceivePairing({
    required this.controller,
    required this.state,
    required this.strings,
  });
  final AppController controller;
  final AppState state;
  final AppStrings strings;

  @override
  State<_ReceivePairing> createState() => _ReceivePairingState();
}

class _ReceivePairingState extends State<_ReceivePairing> {
  Timer? _timer;
  Uint8List? _qr;
  String _code = '';

  @override
  void initState() {
    super.initState();
    _load(widget.state.receiveCode);
    _timer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted) setState(() {});
    });
  }

  @override
  void didUpdateWidget(covariant _ReceivePairing oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.state.receiveCode != widget.state.receiveCode) {
      _load(widget.state.receiveCode);
    }
  }

  Future<void> _load(String code) async {
    _code = code;
    _qr = null;
    if (code.isEmpty) return;
    final image = await widget.controller.value<Uint8List>('qrImage', {
      'code': code,
    });
    if (mounted && _code == code) setState(() => _qr = image);
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    final expired =
        widget.state.receiveCodeExpired ||
        DateTime.now().millisecondsSinceEpoch >=
            widget.state.receiveCodeExpiresAt;
    final remaining = formatRemaining(
      widget.state.receiveCodeExpiresAt,
      DateTime.now(),
    );
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(20),
        child: Column(
          children: [
            Row(
              children: [
                Icon(Icons.lock_outline_rounded, color: palette.amber),
                const SizedBox(width: 9),
                Expanded(
                  child: Text(
                    widget.strings.code,
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                ),
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 10,
                    vertical: 6,
                  ),
                  decoration: BoxDecoration(
                    color: palette.amberSoft,
                    borderRadius: BorderRadius.circular(10),
                  ),
                  child: Text(
                    expired ? widget.strings.expired : remaining,
                    style: TextStyle(
                      color: palette.amber,
                      fontWeight: FontWeight.w600,
                      fontFeatures: const [FontFeature.tabularFigures()],
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 20),
            if (!expired && _qr != null)
              Container(
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: Colors.white,
                  border: Border.all(color: palette.line),
                  borderRadius: BorderRadius.circular(12),
                ),
                child: Image.memory(
                  _qr!,
                  width: 172,
                  height: 172,
                  semanticLabel: widget.strings.t(
                    'Codice QR per abbinamento',
                    'Pairing QR code',
                  ),
                ),
              )
            else
              Container(
                width: 186,
                height: 186,
                decoration: BoxDecoration(
                  color: palette.amberSoft,
                  borderRadius: BorderRadius.circular(18),
                ),
                alignment: Alignment.center,
                child: Text(
                  expired ? '— — —' : 'QR',
                  style: TextStyle(
                    fontFamily: 'monospace',
                    fontSize: expired ? 31 : 20,
                    letterSpacing: expired ? 5 : 1,
                    color: palette.amber,
                  ),
                ),
              ),
            const SizedBox(height: 16),
            Text(
              expired
                  ? widget.strings.t(
                      'Genera un nuovo codice per ricominciare',
                      'Generate a new code to continue',
                    )
                  : widget.strings.t('Codice da condividere', 'Code to share'),
              style: theme.textTheme.bodySmall?.copyWith(
                color: palette.softInk,
              ),
              textAlign: TextAlign.center,
            ),
            if (!expired && _qr != null) ...[
              const SizedBox(height: 4),
              Text(
                widget.state.receiveCode,
                style: theme.textTheme.headlineMedium?.copyWith(
                  color: palette.teal,
                  fontFeatures: const [FontFeature.tabularFigures()],
                  letterSpacing: 4,
                ),
              ),
            ],
            const SizedBox(height: 6),
            Text(
              widget.strings.t(
                'Mostra questo codice a chi invia.',
                'Show this code to the sender.',
              ),
              style: theme.textTheme.bodySmall?.copyWith(
                color: palette.softInk,
              ),
            ),
            const SizedBox(height: 16),
            OutlinedButton.icon(
              onPressed: () =>
                  widget.controller.action('regeneratePairingCode'),
              icon: const Icon(Icons.autorenew_rounded),
              label: Text(widget.strings.newCode),
            ),
          ],
        ),
      ),
    );
  }
}

class ContentScreen extends StatelessWidget {
  const ContentScreen({
    required this.controller,
    required this.state,
    required this.strings,
    this.usb = false,
    super.key,
  });

  final AppController controller;
  final AppState state;
  final AppStrings strings;
  final bool usb;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final selectedCount = usb
        ? state.selectedCategories.fold<int>(
            0,
            (sum, key) => sum + (state.stats[key]?.count ?? 0),
          )
        : state.selectedMediaCount +
              state.selectedCategories.fold<int>(
                0,
                (sum, key) => sum + (state.dataStats[key]?.count ?? 0),
              );
    final scopeType = state.currentScope['type'] as String? ?? 'all';
    return Scaffold(
      appBar: _AppBar(
        title: strings.screenTitle(
          usb ? AppScreen.usbSelect : AppScreen.selectContent,
        ),
        controller: controller,
        backTooltip: strings.back,
      ),
      body: SafeArea(
        top: false,
        child: Column(
          children: [
            Expanded(
              child: ListView(
                padding: const EdgeInsets.fromLTRB(18, 10, 18, 18),
                children: [
                  if (!usb) ...[
                    _SectionLabel(strings.photosVideos),
                    const SizedBox(height: 8),
                    Wrap(
                      spacing: 8,
                      runSpacing: 8,
                      children: [
                        _ScopeChip(
                          label: strings.allMedia,
                          selected: scopeType == 'all',
                          onTap: () => _selectScope('all'),
                        ),
                        _ScopeChip(
                          label: strings.internal,
                          selected: scopeType == 'internal',
                          onTap: () => _selectScope('internal'),
                        ),
                        ...state.volumes
                            .where((v) => v != 'external_primary')
                            .map(
                              (volume) => _ScopeChip(
                                label: '${strings.sdCard} · $volume',
                                selected:
                                    scopeType == 'sd' &&
                                    state.currentScope['volume'] == volume,
                                onTap: () => _selectScope('sd', volume: volume),
                              ),
                            ),
                      ],
                    ),
                    if (state.albums.isNotEmpty) ...[
                      const SizedBox(height: 18),
                      _SectionLabel(strings.albums),
                      const SizedBox(height: 8),
                      SizedBox(
                        height: 42,
                        child: ListView(
                          scrollDirection: Axis.horizontal,
                          children: state.albums.map((album) {
                            final type =
                                state.currentScope['type'] == 'album' &&
                                state.currentScope['bucketId'] ==
                                    album['bucketId'];
                            return Padding(
                              padding: const EdgeInsets.only(right: 8),
                              child: _ScopeChip(
                                label:
                                    '${album['name'] ?? strings.albums} · ${album['count'] ?? 0}',
                                selected: type,
                                onTap: () => _selectScope(
                                  'album',
                                  volume: album['volume'] as String?,
                                  bucketId: album['bucketId'] as int?,
                                  name: album['name'] as String?,
                                ),
                              ),
                            );
                          }).toList(),
                        ),
                      ),
                    ],
                    const SizedBox(height: 18),
                    _SectionLabel(strings.t('Altri contenuti', 'More content')),
                    const SizedBox(height: 8),
                    Wrap(
                      spacing: 8,
                      runSpacing: 8,
                      children: [
                        _ScopeChip(
                          label: strings.music,
                          selected: scopeType == 'music',
                          onTap: () => _selectScope('music'),
                        ),
                        _ScopeChip(
                          label: strings.documents,
                          selected: scopeType == 'documents',
                          onTap: () => _selectScope('documents'),
                        ),
                        _ScopeChip(
                          label: strings.personalData,
                          selected: scopeType == 'data',
                          onTap: () => _selectScope('data'),
                        ),
                      ],
                    ),
                    const SizedBox(height: 18),
                  ] else ...[
                    _SectionLabel(
                      state.usbDirection == 'pull'
                          ? strings.pull
                          : strings.push,
                    ),
                    const SizedBox(height: 10),
                  ],
                  if (scopeType == 'documents' && !state.allFilesAccess && !usb)
                    _Notice(
                      icon: Icons.folder_open_outlined,
                      title: strings.sdUnavailable,
                      detail: strings.t(
                        'Per leggere documenti serve l’accesso a tutti i file.',
                        'Allow all-files access to include documents.',
                      ),
                      action: strings.accessFiles,
                      onPressed: () =>
                          controller.action('openAllFilesSettings'),
                    )
                  else if (state.selectError != null)
                    _Notice(
                      icon: Icons.error_outline,
                      title: strings.t(
                        'Lettura contenuti non riuscita',
                        'Could not read content',
                      ),
                      detail: state.selectError!,
                      action: strings.refresh,
                      onPressed: () =>
                          controller.action('refreshAllFilesAccess'),
                    )
                  else if (usb)
                    _CategorySelection(
                      controller: controller,
                      state: state,
                      strings: strings,
                      stats: state.stats,
                      categories: const [
                        'image',
                        'video',
                        'audio',
                        'documents',
                      ],
                    )
                  else if (scopeType == 'data')
                    _CategorySelection(
                      controller: controller,
                      state: state,
                      strings: strings,
                      stats: state.dataStats,
                      categories: const ['contacts', 'sms', 'calls'],
                    )
                  else ...[
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        _SectionLabel(
                          scopeType == 'music'
                              ? strings.music
                              : scopeType == 'documents'
                              ? strings.documents
                              : strings.photosVideos,
                        ),
                        if (state.scopeItems.isNotEmpty)
                          PopupMenuButton<String>(
                            tooltip: strings.sort,
                            icon: const Icon(Icons.sort_rounded),
                            onSelected: (order) => controller.action(
                              'changeSortOrder',
                              {'order': order},
                            ),
                            itemBuilder: (_) => [
                              PopupMenuItem(
                                value: 'newest',
                                child: Text(strings.newest),
                              ),
                              PopupMenuItem(
                                value: 'oldest',
                                child: Text(strings.oldest),
                              ),
                              PopupMenuItem(
                                value: 'sizeDesc',
                                child: Text(strings.largest),
                              ),
                              PopupMenuItem(
                                value: 'sizeAsc',
                                child: Text(strings.smallest),
                              ),
                            ],
                          ),
                      ],
                    ),
                    const SizedBox(height: 4),
                    if (state.scopeLoading)
                      const Padding(
                        padding: EdgeInsets.symmetric(vertical: 28),
                        child: Center(child: CircularProgressIndicator()),
                      )
                    else if (state.scopeItems.isEmpty)
                      _EmptyState(
                        icon: Icons.photo_library_outlined,
                        message: strings.noContent,
                      )
                    else ...[
                      Align(
                        alignment: Alignment.centerRight,
                        child: TextButton.icon(
                          onPressed: () =>
                              controller.action('toggleAllInScope'),
                          icon: const Icon(Icons.select_all_rounded),
                          label: Text(
                            state.selectedUris.containsAll(
                                  state.scopeItems.map((item) => item.uri),
                                )
                                ? strings.deselectAll
                                : strings.selectAll,
                          ),
                        ),
                      ),
                      ...state.scopeItems.map(
                        (item) => _MediaRow(
                          controller: controller,
                          item: item,
                          selected:
                              item.selected ||
                              state.selectedUris.contains(item.uri),
                        ),
                      ),
                    ],
                  ],
                  if (state.scopeLoading && scopeType == 'data')
                    const Padding(
                      padding: EdgeInsets.symmetric(vertical: 18),
                      child: LinearProgressIndicator(),
                    ),
                ],
              ),
            ),
            Container(
              padding: const EdgeInsets.fromLTRB(18, 12, 18, 14),
              decoration: BoxDecoration(
                color: Theme.of(context).colorScheme.surface,
                border: Border(top: BorderSide(color: palette.line)),
              ),
              child: Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          strings.selectedCount(selectedCount),
                          style: Theme.of(context).textTheme.titleSmall,
                        ),
                        Text(
                          strings.t(
                            'Destinazione: questo dispositivo ricevente',
                            'Destination: the receiving phone',
                          ),
                          style: Theme.of(context).textTheme.bodySmall
                              ?.copyWith(color: palette.softInk),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(width: 12),
                  FilledButton(
                    onPressed: selectedCount == 0
                        ? null
                        : () => controller.action(
                            usb ? 'startUsbTransfer' : 'startTransfer',
                          ),
                    style: FilledButton.styleFrom(
                      minimumSize: const Size(120, 50),
                    ),
                    child: Text(
                      usb
                          ? strings.t('Avvia copia', 'Start copy')
                          : strings.startTransfer,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  void _selectScope(
    String type, {
    String? volume,
    int? bucketId,
    String? name,
  }) => controller.action('selectScope', {
    'type': type,
    'volume': ?volume,
    'bucketId': ?bucketId,
    'name': ?name,
  });
}

class _CategorySelection extends StatelessWidget {
  const _CategorySelection({
    required this.controller,
    required this.state,
    required this.strings,
    required this.stats,
    required this.categories,
  });
  final AppController controller;
  final AppState state;
  final AppStrings strings;
  final Map<String, CategoryStat> stats;
  final List<String> categories;

  @override
  Widget build(BuildContext context) => Column(
    children: categories.map((key) {
      final stat = stats[key] ?? const CategoryStat();
      final selected = state.selectedCategories.contains(key);
      return Card(
        margin: const EdgeInsets.only(bottom: 8),
        child: CheckboxListTile(
          value: selected,
          onChanged: stat.count == 0
              ? null
              : (checked) => controller.action('toggleCategory', {
                  'category': key,
                  'enabled': checked ?? false,
                }),
          title: Text(strings.category(key)),
          subtitle: Text('${stat.count} · ${formatBytes(stat.sizeBytes)}'),
          secondary: Icon(
            _categoryIcon(key),
            color: AppPalette.of(context).teal,
          ),
          controlAffinity: ListTileControlAffinity.trailing,
          contentPadding: const EdgeInsets.symmetric(
            horizontal: 14,
            vertical: 4,
          ),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(18),
          ),
        ),
      );
    }).toList(),
  );
}

class _MediaRow extends StatelessWidget {
  const _MediaRow({
    required this.controller,
    required this.item,
    required this.selected,
  });
  final AppController controller;
  final ContentItem item;
  final bool selected;

  @override
  Widget build(BuildContext context) => Card(
    margin: const EdgeInsets.only(bottom: 7),
    child: ListTile(
      minLeadingWidth: 44,
      leading: _Thumbnail(controller: controller, item: item),
      title: Text(item.name, maxLines: 1, overflow: TextOverflow.ellipsis),
      subtitle: Text(
        '${formatBytes(item.sizeBytes)}${item.album == null ? '' : ' · ${item.album}'}',
      ),
      trailing: Checkbox(
        value: selected,
        onChanged: (_) =>
            controller.action('toggleMediaItem', {'uri': item.uri}),
      ),
      onTap: () => controller.action('toggleMediaItem', {'uri': item.uri}),
      contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 2),
    ),
  );
}

class _Thumbnail extends StatefulWidget {
  const _Thumbnail({required this.controller, required this.item});
  final AppController controller;
  final ContentItem item;

  @override
  State<_Thumbnail> createState() => _ThumbnailState();
}

class _ThumbnailState extends State<_Thumbnail> {
  Uint8List? bytes;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void didUpdateWidget(covariant _Thumbnail oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.item.uri != widget.item.uri) _load();
  }

  Future<void> _load() async {
    final value = await widget.controller.value<Uint8List>('loadThumbnail', {
      'uri': widget.item.uri,
    });
    if (mounted) setState(() => bytes = value);
  }

  @override
  Widget build(BuildContext context) {
    final icon = _categoryIcon(widget.item.category);
    return ClipRRect(
      borderRadius: BorderRadius.circular(10),
      child: SizedBox(
        width: 48,
        height: 48,
        child: bytes == null
            ? ColoredBox(
                color: AppPalette.of(context).tealSoft,
                child: Icon(icon, color: AppPalette.of(context).teal, size: 22),
              )
            : Image.memory(bytes!, fit: BoxFit.cover),
      ),
    );
  }
}

class TransferScreen extends StatelessWidget {
  const TransferScreen({
    required this.controller,
    required this.state,
    required this.strings,
    super.key,
  });
  final AppController controller;
  final AppState state;
  final AppStrings strings;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    final transfer = state.transfer;
    final status = state.transferStatus;
    final sent = transfer['sentBytes'] is num
        ? (transfer['sentBytes']! as num).toInt()
        : 0;
    final total = transfer['totalBytes'] is num
        ? (transfer['totalBytes']! as num).toInt()
        : 0;
    final progress = total > 0 ? (sent / total).clamp(0.0, 1.0) : null;
    final summary = transfer['summary'] is Map
        ? Map<String, Object?>.from(transfer['summary']! as Map)
        : const <String, Object?>{};
    final title = switch (status) {
      TransferStatus.done => strings.completed,
      TransferStatus.cancelled => strings.cancelled,
      TransferStatus.failed => strings.failed,
      _ =>
        state.isSending
            ? strings.t('Invio in corso', 'Sending')
            : strings.running,
    };
    final active =
        status == TransferStatus.idle ||
        status == TransferStatus.connecting ||
        status == TransferStatus.running;
    return Scaffold(
      appBar: _AppBar(
        title: strings.transfer,
        controller: controller,
        showBack: false,
        backTooltip: strings.back,
      ),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 12, 20, 28),
          children: [
            _PhoneLink(
              firstLabel: state.isSending
                  ? strings.t('Questo telefono', 'This phone')
                  : (state.peerName ??
                        strings.t('Telefono vicino', 'Nearby phone')),
              secondLabel: state.isSending
                  ? (state.peerName ??
                        strings.t('Telefono vicino', 'Nearby phone'))
                  : strings.t('Questo telefono', 'This phone'),
              active: active,
              linkIcon: state.mode == 'usb'
                  ? Icons.usb_rounded
                  : Icons.swap_horiz_rounded,
            ),
            const SizedBox(height: 24),
            Row(
              children: [
                Container(
                  width: 48,
                  height: 48,
                  decoration: BoxDecoration(
                    color: status == TransferStatus.failed
                        ? theme.colorScheme.errorContainer
                        : palette.tealSoft,
                    borderRadius: BorderRadius.circular(14),
                  ),
                  alignment: Alignment.center,
                  child: Icon(
                    _transferIcon(status),
                    size: 23,
                    color: status == TransferStatus.failed
                        ? theme.colorScheme.error
                        : palette.teal,
                  ),
                ),
                const SizedBox(width: 14),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(title, style: theme.textTheme.headlineSmall),
                      const SizedBox(height: 3),
                      Text(
                        state.peerName ??
                            (state.mode == 'usb'
                                ? strings.usb
                                : strings.t(
                                    'Collegamento diretto',
                                    'Direct connection',
                                  )),
                        style: theme.textTheme.bodySmall?.copyWith(
                          color: palette.softInk,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
            const SizedBox(height: 24),
            if (status == TransferStatus.connecting ||
                status == TransferStatus.idle)
              _StatusText(
                icon: Icons.sync_rounded,
                title: strings.preparing,
                detail: state.mode == 'receive'
                    ? strings.waitingData
                    : strings.preparing,
              )
            else if (status == TransferStatus.running)
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(18),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        strings.currentItem,
                        style: theme.textTheme.labelMedium?.copyWith(
                          color: palette.softInk,
                        ),
                      ),
                      const SizedBox(height: 6),
                      Text(
                        transfer['itemName'] as String? ?? strings.running,
                        style: theme.textTheme.titleMedium,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                      ),
                      const SizedBox(height: 20),
                      LinearProgressIndicator(
                        value: progress,
                        minHeight: 6,
                        borderRadius: BorderRadius.circular(6),
                      ),
                      const SizedBox(height: 12),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(
                            '${formatBytes(sent)} ${strings.bytesLabel}',
                            style: theme.textTheme.bodySmall?.copyWith(
                              color: palette.ink,
                              fontFeatures: const [
                                FontFeature.tabularFigures(),
                              ],
                            ),
                          ),
                          Text(
                            total == 0 ? '—' : formatBytes(total),
                            style: theme.textTheme.bodySmall?.copyWith(
                              color: palette.softInk,
                              fontFeatures: const [
                                FontFeature.tabularFigures(),
                              ],
                            ),
                          ),
                        ],
                      ),
                      if (transfer['speedBps'] is num) ...[
                        const SizedBox(height: 10),
                        Align(
                          alignment: Alignment.centerRight,
                          child: Text(
                            '${formatBytes((transfer['speedBps']! as num).toInt())}/s',
                            style: theme.textTheme.labelSmall?.copyWith(
                              color: palette.softInk,
                              fontFeatures: const [
                                FontFeature.tabularFigures(),
                              ],
                            ),
                          ),
                        ),
                      ],
                    ],
                  ),
                ),
              )
            else if (status == TransferStatus.failed)
              _Notice(
                icon: Icons.error_outline,
                title: strings.failed,
                detail: transfer['message'] as String? ?? '',
              )
            else if (status == TransferStatus.done)
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(20),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        '${summary['items'] ?? 0} ${strings.t('elementi trasferiti', 'items transferred')}',
                        style: theme.textTheme.titleMedium,
                      ),
                      const SizedBox(height: 6),
                      Text(
                        formatBytes(
                          summary['bytes'] is num
                              ? (summary['bytes']! as num).toInt()
                              : 0,
                        ),
                        style: theme.textTheme.headlineSmall?.copyWith(
                          color: palette.teal,
                          fontFeatures: const [FontFeature.tabularFigures()],
                        ),
                      ),
                      if (summary['details'] is List)
                        ...((summary['details']! as List)
                            .whereType<String>()
                            .map(
                              (detail) => Padding(
                                padding: const EdgeInsets.only(top: 8),
                                child: Text(
                                  detail,
                                  style: theme.textTheme.bodySmall?.copyWith(
                                    color: palette.softInk,
                                  ),
                                ),
                              ),
                            )),
                    ],
                  ),
                ),
              )
            else
              _StatusText(
                icon: Icons.stop_rounded,
                title: strings.cancelled,
                detail: strings.t(
                  'Il trasferimento è stato interrotto',
                  'The transfer was stopped',
                ),
              ),
            const SizedBox(height: 24),
            if (active)
              OutlinedButton.icon(
                onPressed: () => _confirmStop(context),
                icon: const Icon(Icons.stop_circle_outlined),
                label: Text(strings.stop),
                style: OutlinedButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
                  foregroundColor: theme.colorScheme.error,
                ),
              )
            else ...[
              FilledButton.icon(
                onPressed: () => controller.action('goHome'),
                icon: const Icon(Icons.check_rounded),
                label: Text(strings.t('Torna all’inizio', 'Back to home')),
                style: FilledButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
                ),
              ),
              const SizedBox(height: 8),
              TextButton.icon(
                onPressed: () => controller.action('openReceived'),
                icon: const Icon(Icons.receipt_long_outlined),
                label: Text(strings.received),
              ),
            ],
          ],
        ),
      ),
    );
  }

  Future<void> _confirmStop(BuildContext context) async {
    final stop = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(
          strings.t('Interrompere il trasferimento?', 'Stop this transfer?'),
        ),
        content: Text(
          strings.t(
            'I dati già trasferiti vengono conservati.',
            'Content already transferred will be kept.',
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: Text(strings.t('Continua', 'Keep going')),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: Text(strings.stop),
          ),
        ],
      ),
    );
    if (stop == true) controller.action('cancelTransfer');
  }
}

class UsbConnectScreen extends StatelessWidget {
  const UsbConnectScreen({
    required this.controller,
    required this.state,
    required this.strings,
    super.key,
  });
  final AppController controller;
  final AppState state;
  final AppStrings strings;

  @override
  Widget build(BuildContext context) {
    final status = state.usbState['status'] as String? ?? 'noDevice';
    final name = state.usbState['deviceName'] as String?;
    final error = state.usbState['message'] as String?;
    return Scaffold(
      appBar: _AppBar(
        title: strings.usb,
        controller: controller,
        backTooltip: strings.back,
      ),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            _StatusText(
              icon: Icons.cable_rounded,
              title: strings.t(
                'Collegamento USB · MTP',
                'USB connection · MTP',
              ),
              detail: strings.usbIntro,
            ),
            const SizedBox(height: 24),
            if (status == 'ready') ...[
              _StatusText(
                icon: Icons.usb_rounded,
                title: name ?? strings.usb,
                detail: strings.t(
                  'Collegamento MTP attivo.',
                  'MTP connection is ready.',
                ),
              ),
              const SizedBox(height: 16),
              _HomeAction(
                icon: Icons.download_rounded,
                title: strings.pull,
                detail: strings.t(
                  'Copia dal dispositivo collegato a questo telefono',
                  'Copy files from the connected phone to this one',
                ),
                trailing: Icons.arrow_forward_rounded,
                onTap: () => controller.action('chooseUsbDirection', {
                  'direction': 'pull',
                }),
              ),
              const SizedBox(height: 10),
              _HomeAction(
                icon: Icons.upload_rounded,
                title: strings.push,
                detail: strings.t(
                  'Invia i contenuti di questo telefono al dispositivo collegato',
                  'Copy this phone’s files to the connected phone',
                ),
                trailing: Icons.arrow_forward_rounded,
                onTap: () => controller.action('chooseUsbDirection', {
                  'direction': 'push',
                }),
              ),
            ] else if (status == 'permissionNeeded') ...[
              _Notice(
                icon: Icons.usb_rounded,
                title: name ?? strings.usb,
                detail: strings.t(
                  'Android deve autorizzare l’accesso al dispositivo.',
                  'Android needs permission to access this device.',
                ),
                action: strings.requestUsb,
                onPressed: () => controller.action('requestUsbPermission'),
              ),
              const SizedBox(height: 12),
              OutlinedButton.icon(
                onPressed: () => controller.action('refreshUsb'),
                icon: const Icon(Icons.refresh_rounded),
                label: Text(strings.refreshUsb),
              ),
            ] else if (status == 'error') ...[
              _Notice(
                icon: Icons.error_outline,
                title: strings.t(
                  'Collegamento non riuscito',
                  'Connection failed',
                ),
                detail: error ?? '',
              ),
              const SizedBox(height: 12),
              OutlinedButton.icon(
                onPressed: () => controller.action('refreshUsb'),
                icon: const Icon(Icons.refresh_rounded),
                label: Text(strings.refreshUsb),
              ),
            ] else ...[
              _StatusText(
                icon: Icons.usb_off_rounded,
                title: strings.noDevice,
                detail: strings.t(
                  'Verifica che il telefono collegato sia in modalità Trasferimento file.',
                  'Make sure the connected phone is in File transfer mode.',
                ),
              ),
              const SizedBox(height: 12),
              FilledButton.tonalIcon(
                onPressed: () => controller.action('refreshUsb'),
                icon: const Icon(Icons.refresh_rounded),
                label: Text(strings.refreshUsb),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class ReceivedScreen extends StatelessWidget {
  const ReceivedScreen({
    required this.controller,
    required this.state,
    required this.strings,
    super.key,
  });
  final AppController controller;
  final AppState state;
  final AppStrings strings;

  @override
  Widget build(BuildContext context) => DefaultTabController(
    length: 2,
    child: Scaffold(
      appBar: _AppBar(
        title: strings.received,
        controller: controller,
        backTooltip: strings.back,
        bottom: TabBar(
          tabs: [
            Tab(text: strings.sms),
            Tab(text: strings.calls),
          ],
        ),
      ),
      body: SafeArea(
        top: false,
        child: TabBarView(
          children: [
            _ReceivedList(
              rows: state.receivedSms,
              empty: strings.noMessages,
              controller: controller,
              clearMethod: 'clearReceivedSms',
              strings: strings,
              isSms: true,
            ),
            _ReceivedList(
              rows: state.receivedCalls,
              empty: strings.noCalls,
              controller: controller,
              clearMethod: 'clearReceivedCalls',
              strings: strings,
              isSms: false,
            ),
          ],
        ),
      ),
    ),
  );
}

class _ReceivedList extends StatelessWidget {
  const _ReceivedList({
    required this.rows,
    required this.empty,
    required this.controller,
    required this.clearMethod,
    required this.strings,
    required this.isSms,
  });
  final List<Map<String, Object?>> rows;
  final String empty;
  final AppController controller;
  final String clearMethod;
  final AppStrings strings;
  final bool isSms;

  @override
  Widget build(BuildContext context) => rows.isEmpty
      ? _EmptyState(
          icon: isSms ? Icons.sms_outlined : Icons.call_outlined,
          message: empty,
        )
      : ListView(
          padding: const EdgeInsets.all(16),
          children: [
            Align(
              alignment: Alignment.centerRight,
              child: TextButton.icon(
                onPressed: () => controller.action(clearMethod),
                icon: const Icon(Icons.delete_outline_rounded),
                label: Text(strings.clear),
              ),
            ),
            ...rows.map((row) {
              final text = isSms
                  ? (row['body'] as String? ?? '')
                  : _callType(row['type'], strings);
              final contact = isSms
                  ? (row['address'] as String? ?? '')
                  : (row['number'] as String? ?? '');
              return Card(
                margin: const EdgeInsets.only(bottom: 8),
                child: ListTile(
                  leading: Container(
                    width: 40,
                    height: 40,
                    decoration: BoxDecoration(
                      color: AppPalette.of(context).surfaceAlt,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    alignment: Alignment.center,
                    child: Icon(
                      isSms ? Icons.sms_outlined : Icons.call_outlined,
                      color: AppPalette.of(context).softInk,
                      size: 19,
                    ),
                  ),
                  title: Text(
                    contact.isEmpty
                        ? strings.t('Numero sconosciuto', 'Unknown number')
                        : contact,
                  ),
                  subtitle: Text(
                    text,
                    maxLines: 3,
                    overflow: TextOverflow.ellipsis,
                  ),
                  trailing: Text(
                    _date(row['date']),
                    style: Theme.of(context).textTheme.labelSmall,
                  ),
                  isThreeLine: isSms,
                ),
              );
            }),
          ],
        );
}

class _AppBar extends StatelessWidget implements PreferredSizeWidget {
  const _AppBar({
    required this.title,
    required this.controller,
    this.showBack = true,
    this.backTooltip = 'Back',
    this.bottom,
  });
  final String title;
  final AppController controller;
  final bool showBack;
  final String backTooltip;
  final PreferredSizeWidget? bottom;

  @override
  Size get preferredSize =>
      Size.fromHeight(kToolbarHeight + (bottom?.preferredSize.height ?? 0));

  @override
  Widget build(BuildContext context) => AppBar(
    leading: showBack
        ? IconButton(
            tooltip: backTooltip,
            onPressed: () => controller.action('goHome'),
            icon: const Icon(Icons.arrow_back_rounded),
          )
        : null,
    title: Text(title),
    bottom: bottom,
  );
}

class _HomeAction extends StatelessWidget {
  const _HomeAction({
    required this.icon,
    required this.title,
    required this.detail,
    required this.trailing,
    required this.onTap,
    this.prominent = false,
  });
  final IconData icon;
  final String title;
  final String detail;
  final IconData trailing;
  final VoidCallback onTap;
  final bool prominent;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    final prominentInk = theme.colorScheme.onPrimary;
    return Material(
      color: prominent ? palette.teal : theme.colorScheme.surface,
      borderRadius: BorderRadius.circular(16),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(16),
        child: Container(
          constraints: const BoxConstraints(minHeight: 76),
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(16),
            border: prominent ? null : Border.all(color: palette.line),
          ),
          child: Row(
            children: [
              Container(
                width: 40,
                height: 40,
                decoration: BoxDecoration(
                  color: prominent
                      ? prominentInk.withValues(alpha: .12)
                      : palette.tealSoft,
                  borderRadius: BorderRadius.circular(12),
                ),
                alignment: Alignment.center,
                child: Icon(
                  icon,
                  size: 21,
                  color: prominent ? prominentInk : palette.teal,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(
                      title,
                      style: theme.textTheme.titleSmall?.copyWith(
                        color: prominent ? prominentInk : null,
                      ),
                    ),
                    const SizedBox(height: 3),
                    Text(
                      detail,
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: prominent
                            ? prominentInk.withValues(alpha: .9)
                            : palette.softInk,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 8),
              Icon(
                trailing,
                size: 20,
                color: prominent ? prominentInk : palette.softInk,
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _CompactAction extends StatelessWidget {
  const _CompactAction({
    required this.icon,
    required this.title,
    required this.detail,
    required this.onTap,
  });

  final IconData icon;
  final String title;
  final String detail;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => ListTile(
    onTap: onTap,
    minLeadingWidth: 28,
    contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
    leading: Icon(icon, size: 21, color: AppPalette.of(context).softInk),
    title: Text(title),
    subtitle: Text(
      detail,
      style: Theme.of(context).textTheme.bodySmall
          ?.copyWith(color: AppPalette.of(context).softInk),
    ),
    trailing: Icon(
      Icons.arrow_forward_rounded,
      size: 18,
      color: AppPalette.of(context).softInk,
    ),
  );
}

class _PhoneLink extends StatelessWidget {
  const _PhoneLink({
    required this.firstLabel,
    required this.secondLabel,
    this.active = true,
    this.linkIcon = Icons.swap_horiz_rounded,
  });

  final String firstLabel;
  final String secondLabel;
  final bool active;
  final IconData linkIcon;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final connectionColor = active ? palette.teal : palette.line;
    return Container(
      padding: const EdgeInsets.fromLTRB(16, 16, 16, 12),
      decoration: BoxDecoration(
        color: Theme.of(context).colorScheme.surface,
        border: Border.all(color: palette.line),
        borderRadius: BorderRadius.circular(16),
      ),
      child: Column(
        children: [
          Row(
            children: [
              _PhoneGlyph(
                color: connectionColor,
                surface: active ? palette.tealSoft : palette.surfaceAlt,
              ),
              Expanded(
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 12),
                  child: Stack(
                    alignment: Alignment.center,
                    children: [
                      Container(height: 1, color: palette.line),
                      Container(
                        width: 34,
                        height: 34,
                        decoration: BoxDecoration(
                          color: Theme.of(context).colorScheme.surface,
                          shape: BoxShape.circle,
                          border: Border.all(color: palette.line),
                        ),
                        alignment: Alignment.center,
                        child: Icon(linkIcon, size: 19, color: connectionColor),
                      ),
                    ],
                  ),
                ),
              ),
              _PhoneGlyph(
                color: connectionColor,
                surface: active ? palette.tealSoft : palette.surfaceAlt,
              ),
            ],
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              Expanded(
                child: Text(
                  firstLabel,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: Theme.of(context).textTheme.labelSmall
                      ?.copyWith(color: palette.softInk),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Text(
                  secondLabel,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  textAlign: TextAlign.end,
                  style: Theme.of(context).textTheme.labelSmall
                      ?.copyWith(color: palette.softInk),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _PhoneGlyph extends StatelessWidget {
  const _PhoneGlyph({required this.color, required this.surface});

  final Color color;
  final Color surface;

  @override
  Widget build(BuildContext context) => Container(
    width: 38,
    height: 54,
    padding: const EdgeInsets.fromLTRB(5, 5, 5, 4),
    decoration: BoxDecoration(
      color: Theme.of(context).colorScheme.surface,
      border: Border.all(color: color, width: 1.5),
      borderRadius: BorderRadius.circular(8),
    ),
    child: Column(
      children: [
        Container(
          width: 9,
          height: 2,
          decoration: BoxDecoration(
            color: color,
            borderRadius: BorderRadius.circular(2),
          ),
        ),
        const SizedBox(height: 4),
        Expanded(
          child: Container(
            decoration: BoxDecoration(
              color: surface,
              borderRadius: BorderRadius.circular(3),
            ),
          ),
        ),
        const SizedBox(height: 3),
        Container(
          width: 4,
          height: 4,
          decoration: BoxDecoration(color: color, shape: BoxShape.circle),
        ),
      ],
    ),
  );
}

class _Notice extends StatelessWidget {
  const _Notice({
    required this.icon,
    required this.title,
    required this.detail,
    this.action,
    this.onPressed,
  });
  final IconData icon;
  final String title;
  final String detail;
  final String? action;
  final VoidCallback? onPressed;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final actionButton = action != null && onPressed != null
        ? TextButton(
            onPressed: onPressed,
            style: TextButton.styleFrom(
              padding: EdgeInsets.zero,
              minimumSize: const Size(48, 48),
            ),
            child: Text(action!),
          )
        : null;
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: icon == Icons.error_outline
            ? Theme.of(context).colorScheme.errorContainer
            : palette.tealSoft,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(
          color: icon == Icons.error_outline
              ? Theme.of(context).colorScheme.error.withValues(alpha: .18)
              : palette.line,
        ),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(
            icon,
            color: icon == Icons.error_outline
                ? Theme.of(context).colorScheme.error
                : palette.teal,
          ),
          const SizedBox(width: 11),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: Theme.of(context).textTheme.titleSmall?.copyWith(
                    color: icon == Icons.error_outline
                        ? Theme.of(context).colorScheme.onErrorContainer
                        : null,
                  ),
                ),
                const SizedBox(height: 3),
                Text(
                  detail,
                  style: Theme.of(context).textTheme.bodySmall?.copyWith(
                    color: icon == Icons.error_outline
                        ? Theme.of(context).colorScheme.onErrorContainer
                        : palette.softInk,
                  ),
                ),
                if (actionButton != null) ...[
                  const SizedBox(height: 8),
                  actionButton,
                ],
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _StatusText extends StatelessWidget {
  const _StatusText({
    required this.icon,
    required this.title,
    required this.detail,
  });
  final IconData icon;
  final String title;
  final String detail;

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(16),
      child: Row(
        children: [
          Container(
            width: 40,
            height: 40,
            decoration: BoxDecoration(
              color: AppPalette.of(context).surfaceAlt,
              borderRadius: BorderRadius.circular(12),
            ),
            alignment: Alignment.center,
            child: Icon(icon, size: 20, color: AppPalette.of(context).teal),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(title, style: Theme.of(context).textTheme.titleSmall),
                const SizedBox(height: 3),
                Text(
                  detail,
                  style: Theme.of(context).textTheme.bodySmall
                      ?.copyWith(color: AppPalette.of(context).softInk),
                ),
              ],
            ),
          ),
        ],
      ),
    ),
  );
}

class _EmptyState extends StatelessWidget {
  const _EmptyState({required this.icon, required this.message});
  final IconData icon;
  final String message;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 40),
    child: Column(
      children: [
        Container(
          width: 52,
          height: 52,
          decoration: BoxDecoration(
            color: AppPalette.of(context).surfaceAlt,
            borderRadius: BorderRadius.circular(16),
          ),
          alignment: Alignment.center,
          child: Icon(icon, size: 23, color: AppPalette.of(context).softInk),
        ),
        const SizedBox(height: 14),
        Text(
          message,
          style: Theme.of(context).textTheme.bodyMedium
              ?.copyWith(color: AppPalette.of(context).softInk),
          textAlign: TextAlign.center,
        ),
      ],
    ),
  );
}

class _SectionLabel extends StatelessWidget {
  const _SectionLabel(this.text);
  final String text;
  @override
  Widget build(BuildContext context) =>
      Text(text, style: Theme.of(context).textTheme.titleSmall);
}

class _ScopeChip extends StatelessWidget {
  const _ScopeChip({
    required this.label,
    required this.selected,
    required this.onTap,
  });
  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => ChoiceChip(
    label: Text(label),
    selected: selected,
    onSelected: (_) => onTap(),
    showCheckmark: false,
    selectedColor: AppPalette.of(context).tealSoft,
    backgroundColor: Theme.of(context).colorScheme.surface,
    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 8),
    shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
    side: BorderSide(
      color: selected
          ? AppPalette.of(context).teal
          : AppPalette.of(context).line,
    ),
    labelStyle: TextStyle(
      color: selected
          ? AppPalette.of(context).teal
          : AppPalette.of(context).ink,
      fontSize: 13,
      fontWeight: selected ? FontWeight.w600 : FontWeight.w400,
    ),
  );
}

IconData _categoryIcon(String category) => switch (category) {
  'image' => Icons.image_outlined,
  'video' => Icons.movie_outlined,
  'audio' => Icons.music_note_rounded,
  'documents' => Icons.description_outlined,
  'contacts' => Icons.contacts_outlined,
  'sms' => Icons.sms_outlined,
  'calls' => Icons.call_outlined,
  _ => Icons.insert_drive_file_outlined,
};

IconData _transferIcon(TransferStatus status) => switch (status) {
  TransferStatus.done => Icons.check_rounded,
  TransferStatus.cancelled => Icons.stop_rounded,
  TransferStatus.failed => Icons.error_outline_rounded,
  TransferStatus.running => Icons.swap_horiz_rounded,
  _ => Icons.sync_rounded,
};

String _date(Object? milliseconds) {
  if (milliseconds is! num) return '';
  final date = DateTime.fromMillisecondsSinceEpoch(milliseconds.toInt())
      .toLocal();
  final day = date.day.toString().padLeft(2, '0');
  final month = date.month.toString().padLeft(2, '0');
  final hour = date.hour.toString().padLeft(2, '0');
  final minute = date.minute.toString().padLeft(2, '0');
  return '$day/$month  $hour:$minute';
}

String _callType(Object? type, AppStrings strings) => switch (type) {
  1 => strings.t('In entrata', 'Incoming'),
  2 => strings.t('In uscita', 'Outgoing'),
  3 => strings.t('Persa', 'Missed'),
  5 => strings.t('Rifiutata', 'Rejected'),
  _ => strings.t('Chiamata', 'Call'),
};
