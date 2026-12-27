import 'dart:async';
import 'dart:typed_data';

import 'package:flutter/material.dart';

import '../l10n/strings.dart';
import '../state/app_controller.dart';
import '../state/app_state.dart';
import '../theme/app_theme.dart';
import '../widgets/ui.dart';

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
    final deviceName = state.deviceName.isEmpty
        ? strings.t('Questo telefono', 'This phone')
        : state.deviceName;
    return Scaffold(
      appBar: AppBar(
        title: Text(strings.name),
        actions: [
          PopupMenuButton<String>(
            tooltip: strings.languageLabel,
            icon: const Icon(Icons.language_rounded),
            onSelected: (language) =>
                controller.action('changeLanguage', {'language': language}),
            itemBuilder: (_) => [
              _languageItem(
                context,
                value: 'it',
                label: 'Italiano',
                selected: !strings.isEnglish,
              ),
              _languageItem(
                context,
                value: 'en',
                label: 'English',
                selected: strings.isEnglish,
              ),
            ],
          ),
        ],
      ),
      body: SafeArea(
        top: false,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 28),
          children: [
            Text(
              strings.t(
                'Foto, video, musica, contatti e messaggi passano diretti tra i due telefoni, senza internet.',
                'Photos, videos, music, contacts and messages travel straight between the two phones, no internet needed.',
              ),
              style: theme.textTheme.bodyMedium?.copyWith(
                color: palette.softInk,
              ),
            ),
            const SizedBox(height: 20),
            RouteEndpoints(
              leftLabel: strings.t('Questo telefono', 'This phone'),
              leftTitle: deviceName,
              rightLabel: strings.t('L’altro telefono', 'The other phone'),
              rightTitle: strings.t('Telefono vicino', 'Nearby phone'),
            ),
            const SizedBox(height: 22),
            if (state.missingPermissions.isNotEmpty) ...[
              NoticeCard(
                icon: Icons.shield_outlined,
                tone: NoticeTone.attention,
                title: strings.t(
                  'Accessi da concedere',
                  'A few permissions are needed',
                ),
                detail: strings.t(
                  '${state.missingPermissions.length} accessi per leggere i dati e usare Wi‑Fi Direct.',
                  '${state.missingPermissions.length} permissions to read data and use Wi‑Fi Direct.',
                ),
                actionLabel: strings.allowAccess,
                onAction: () => controller.action('requestPermissions'),
              ),
              const SizedBox(height: 14),
            ],
            _ActionPlate(
              prominent: true,
              icon: Icons.north_east_rounded,
              title: strings.send,
              detail: strings.t(
                'Scegli i contenuti da inviare',
                'Choose what to send',
              ),
              onTap: () => controller.action('startSend'),
            ),
            const SizedBox(height: 12),
            _ActionPlate(
              icon: Icons.south_west_rounded,
              title: strings.receive,
              detail: strings.t(
                'Mostra un codice per ricevere',
                'Show a code to receive data',
              ),
              onTap: () => controller.action('startReceive'),
            ),
            const SizedBox(height: 28),
            SectionLabel(strings.t('Altri strumenti', 'More options')),
            const SizedBox(height: 4),
            _HairlineGroup(
              indent: 36,
              children: [
                _ListAction(
                  icon: Icons.cable_rounded,
                  title: strings.usb,
                  detail: strings.t(
                    'Foto, video, musica e documenti via MTP',
                    'Photos, videos, music and documents over MTP',
                  ),
                  onTap: () => controller.action('openUsbMode'),
                ),
                _ListAction(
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
            const SizedBox(height: 20),
            Text(
              strings.t(
                'Wi‑Fi Direct o rete locale · nessun account',
                'Wi‑Fi Direct or local network · no account',
              ),
              style: theme.textTheme.bodySmall?.copyWith(
                color: palette.softInk,
              ),
            ),
          ],
        ),
      ),
    );
  }

  PopupMenuItem<String> _languageItem(
    BuildContext context, {
    required String value,
    required String label,
    required bool selected,
  }) {
    final palette = AppPalette.of(context);
    return PopupMenuItem(
      value: value,
      child: Row(
        children: [
          SizedBox(
            width: 24,
            child: selected
                ? Icon(Icons.check_rounded, size: 18, color: palette.accent)
                : null,
          ),
          const SizedBox(width: 6),
          Text(label),
        ],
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
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    final deviceName = state.deviceName.isEmpty
        ? strings.t('Questo telefono', 'This phone')
        : state.deviceName;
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
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 28),
          children: [
            if (receiving) ...[
              Text(
                strings.t(
                  'Mostra questo codice all’altro telefono: lo inserisce a mano o lo scansiona con la fotocamera.',
                  'Show this code to the other phone: it types the code in or scans it with the camera.',
                ),
                style: theme.textTheme.bodyMedium?.copyWith(
                  color: palette.softInk,
                ),
              ),
              const SizedBox(height: 16),
              _ReceivePairing(
                controller: controller,
                state: state,
                strings: strings,
              ),
              const SizedBox(height: 16),
              _StatusLine(
                icon: Icons.wifi_tethering_rounded,
                title: strings.t('In ascolto', 'Listening'),
                detail:
                    state.networkNotice ??
                    strings.t(
                      'Pronto a ricevere da un telefono vicino.',
                      'Ready to receive from a nearby phone.',
                    ),
              ),
              const SizedBox(height: 22),
              SectionLabel(strings.t('Sull’altro telefono', 'On the other phone')),
              const SizedBox(height: 10),
              _NumberedStep(
                number: '1',
                text: strings.t('Apri “Invia dati”.', 'Open “Send data”.'),
              ),
              const SizedBox(height: 10),
              _NumberedStep(
                number: '2',
                text: strings.t(
                  'Scegli questo dispositivo nell’elenco.',
                  'Pick this phone in the list.',
                ),
              ),
              const SizedBox(height: 10),
              _NumberedStep(
                number: '3',
                text: strings.t(
                  'Inserisci o scansiona il codice qui sopra.',
                  'Type or scan the code above.',
                ),
              ),
              const SizedBox(height: 16),
              Text(
                strings.t(
                  'Se Wi‑Fi Direct non è disponibile, entrambi i telefoni devono essere sulla stessa rete Wi‑Fi: il dispositivo viene rilevato da solo.',
                  'If Wi‑Fi Direct is unavailable, put both phones on the same Wi‑Fi network: the device is found automatically.',
                ),
                style: theme.textTheme.bodySmall?.copyWith(
                  color: palette.softInk,
                ),
              ),
            ] else ...[
              Text(
                strings.t('Cerca l’altro telefono', 'Find the other phone'),
                style: theme.textTheme.headlineMedium,
              ),
              const SizedBox(height: 6),
              Text(
                strings.t(
                  'Apri “Ricevi dati” sull’altro telefono. Quando compare qui, toccalo e inserisci il codice che mostra.',
                  'Open “Receive data” on the other phone. When it appears here, tap it and enter the code it shows.',
                ),
                style: theme.textTheme.bodyMedium?.copyWith(
                  color: palette.softInk,
                ),
              ),
              const SizedBox(height: 18),
              RouteEndpoints(
                leftLabel: strings.t('Questo telefono', 'This phone'),
                leftTitle: deviceName,
                rightLabel: strings.t('L’altro telefono', 'The other phone'),
                rightTitle: state.peers.isEmpty
                    ? strings.t('In attesa', 'Waiting')
                    : strings.t('Trovato', 'Found'),
              ),
              const SizedBox(height: 18),
              OutlinedButton.icon(
                onPressed: () => controller.action('refreshDiscovery'),
                icon: const Icon(Icons.refresh_rounded, size: 20),
                label: Text(strings.refresh),
                style: OutlinedButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
                ),
              ),
              if (state.networkNotice != null) ...[
                const SizedBox(height: 14),
                NoticeCard(
                  icon: Icons.wifi_rounded,
                  tone: NoticeTone.info,
                  title: strings.t('Rete locale', 'Local network'),
                  detail: state.networkNotice!,
                ),
              ],
              if (state.discoveryError != null && state.peers.isEmpty) ...[
                const SizedBox(height: 14),
                NoticeCard(
                  icon: Icons.info_outline_rounded,
                  tone: NoticeTone.attention,
                  title: strings.t('Ricerca dispositivi', 'Device search'),
                  detail: state.discoveryError!,
                ),
              ],
              if (state.connecting) ...[
                const SizedBox(height: 16),
                ClipRRect(
                  borderRadius: BorderRadius.circular(3),
                  child: const LinearProgressIndicator(minHeight: 5),
                ),
              ],
              if (state.peers.isNotEmpty) ...[
                const SizedBox(height: 24),
                SectionLabel(strings.peerCount(state.peers.length)),
                const SizedBox(height: 4),
                _HairlineGroup(
                  indent: 44,
                  children: [
                    for (final peer in state.peers)
                      _PeerRow(
                        peer: peer,
                        strings: strings,
                        onTap: () => _enterCode(context, peer),
                      ),
                  ],
                ),
              ] else if (state.discoveryError == null &&
                  !state.connecting) ...[
                const SizedBox(height: 24),
                Center(
                  child: Padding(
                    padding: const EdgeInsets.symmetric(vertical: 12),
                    child: Text(
                      strings.waitingForPeers,
                      textAlign: TextAlign.center,
                      style: theme.textTheme.bodyMedium?.copyWith(
                        color: palette.softInk,
                      ),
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
            crossAxisAlignment: CrossAxisAlignment.stretch,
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
                style: monoText(
                  context,
                  size: 26,
                  weight: FontWeight.w500,
                  letterSpacing: 8,
                ),
                decoration: InputDecoration(
                  labelText: strings.code,
                  counterText: '',
                ),
                onChanged: (_) => refresh(() {}),
              ),
              const SizedBox(height: 4),
              Align(
                alignment: Alignment.centerLeft,
                child: TextButton.icon(
                  onPressed: () async {
                    final scanned = await controller.value<String>(
                      'scanQrPhoto',
                    );
                    if (scanned != null &&
                        scanned.length == 6 &&
                        int.tryParse(scanned) != null) {
                      code.text = scanned;
                      refresh(() {});
                    }
                  },
                  icon: const Icon(Icons.qr_code_2_rounded, size: 20),
                  label: Text(strings.scanQr),
                ),
              ),
            ],
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(dialogContext),
              child: Text(strings.t('Annulla', 'Cancel')),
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

class _PeerRow extends StatelessWidget {
  const _PeerRow({
    required this.peer,
    required this.strings,
    required this.onTap,
  });

  final Map<String, Object?> peer;
  final AppStrings strings;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    final name =
        (peer['name'] as String?) ?? strings.t('Dispositivo', 'Device');
    final connection = peer['port'] is int && peer['port'] != 0
        ? strings.t('Rete Wi‑Fi', 'Wi‑Fi network')
        : strings.t('Wi‑Fi Direct', 'Wi‑Fi Direct');
    return InkWell(
      onTap: onTap,
      child: Container(
        constraints: const BoxConstraints(minHeight: 64),
        padding: const EdgeInsets.symmetric(vertical: 12),
        child: Row(
          children: [
            Icon(
              Icons.smartphone_outlined,
              size: 22,
              color: palette.softInk,
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    name,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: theme.textTheme.titleSmall?.copyWith(
                      fontWeight: FontWeight.w500,
                      color: palette.ink,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(connection, style: theme.textTheme.bodySmall),
                ],
              ),
            ),
            const SizedBox(width: 8),
            Icon(
              Icons.chevron_right_rounded,
              size: 20,
              color: palette.softInk,
            ),
          ],
        ),
      ),
    );
  }
}

class _StatusLine extends StatelessWidget {
  const _StatusLine({
    required this.icon,
    required this.title,
    required this.detail,
  });

  final IconData icon;
  final String title;
  final String detail;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 2),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Padding(
            padding: const EdgeInsets.only(top: 1),
            child: Icon(icon, size: 20, color: palette.accent),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: theme.textTheme.titleSmall?.copyWith(
                    fontWeight: FontWeight.w500,
                    color: palette.ink,
                  ),
                ),
                const SizedBox(height: 2),
                Text(detail, style: theme.textTheme.bodySmall),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _NumberedStep extends StatelessWidget {
  const _NumberedStep({required this.number, required this.text});

  final String number;
  final String text;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        SizedBox(
          width: 20,
          child: Text(
            '$number.',
            style: metricText(
              context,
              size: 14.5,
              weight: FontWeight.w600,
              color: palette.accent,
              height: 1.45,
            ),
          ),
        ),
        const SizedBox(width: 8),
        Expanded(
          child: Text(text, style: Theme.of(context).textTheme.bodyMedium),
        ),
      ],
    );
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
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) _load(widget.state.receiveCode);
    });
    _timer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted) setState(() {});
    });
  }

  @override
  void didUpdateWidget(covariant _ReceivePairing oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.state.receiveCode != widget.state.receiveCode) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (mounted) _load(widget.state.receiveCode);
      });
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

  String _spacedCode(String code) =>
      code.length == 6 ? '${code.substring(0, 3)} ${code.substring(3)}' : code;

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
    return SurfacePanel(
      padding: const EdgeInsets.fromLTRB(20, 20, 20, 20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Center(
            child: !expired && _qr != null
                ? Semantics(
                    label: widget.strings.t(
                      'Codice QR per abbinamento',
                      'Pairing QR code',
                    ),
                    child: Container(
                      padding: const EdgeInsets.all(8),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        border: Border.all(color: palette.line),
                        borderRadius: BorderRadius.circular(AppRadii.thumb),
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
                    ),
                  )
                : Container(
                    width: 188,
                    height: 188,
                    decoration: BoxDecoration(
                      color: palette.surfaceAlt,
                      borderRadius: BorderRadius.circular(AppRadii.thumb),
                      border: Border.all(color: palette.line),
                    ),
                    alignment: Alignment.center,
                    child: Icon(
                      expired
                          ? Icons.timer_off_outlined
                          : Icons.qr_code_2_rounded,
                      size: expired ? 36 : 56,
                      color: palette.softInk,
                    ),
                  ),
          ),
          const SizedBox(height: 18),
          if (!expired && _qr != null) ...[
            Center(
              child: Semantics(
                label: widget.state.receiveCode.split('').join(' '),
                child: ExcludeSemantics(
                  child: Text(
                    _spacedCode(widget.state.receiveCode),
                    style: monoText(
                      context,
                      size: 36,
                      weight: FontWeight.w500,
                      letterSpacing: 2,
                      height: 1.15,
                    ),
                  ),
                ),
              ),
            ),
            const SizedBox(height: 10),
            Center(
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(
                    Icons.schedule_rounded,
                    size: 16,
                    color: palette.softInk,
                  ),
                  const SizedBox(width: 6),
                  Text.rich(
                    TextSpan(
                      children: [
                        TextSpan(
                          text: '${widget.strings.expires} ',
                          style: theme.textTheme.bodySmall?.copyWith(
                            color: palette.softInk,
                          ),
                        ),
                        TextSpan(
                          text: remaining,
                          style: metricText(
                            context,
                            size: 13,
                            weight: FontWeight.w500,
                            color: palette.softInk,
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ] else if (expired) ...[
            Center(
              child: Text(
                widget.strings.expired,
                textAlign: TextAlign.center,
                style: theme.textTheme.titleMedium?.copyWith(
                  color: palette.danger,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
            const SizedBox(height: 4),
            Text(
              widget.strings.t(
                'Genera un nuovo codice per ricominciare',
                'Generate a new code to continue',
              ),
              textAlign: TextAlign.center,
              style: theme.textTheme.bodySmall?.copyWith(
                color: palette.softInk,
              ),
            ),
          ],
          const SizedBox(height: 18),
          OutlinedButton.icon(
            onPressed: () =>
                widget.controller.action('regeneratePairingCode'),
            icon: const Icon(Icons.autorenew_rounded, size: 20),
            label: Text(widget.strings.newCode),
          ),
        ],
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
      body: Column(
        children: [
          Expanded(
            child: SafeArea(
              top: false,
              bottom: false,
              child: ListView(
                padding: const EdgeInsets.fromLTRB(20, 8, 20, 20),
                children: [
                  if (!usb) ...[
                    SectionLabel(strings.t('Dove cercare', 'Where to look')),
                    const SizedBox(height: 6),
                    _ChipStrip(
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
                      const SizedBox(height: 14),
                      SectionLabel(strings.albums),
                      const SizedBox(height: 6),
                      _ChipStrip(
                        children: [
                          for (final album in state.albums)
                            _ScopeChip(
                              label:
                                  '${album['name'] ?? strings.albums} · ${album['count'] ?? 0}',
                              selected:
                                  state.currentScope['type'] == 'album' &&
                                  state.currentScope['bucketId'] ==
                                      album['bucketId'],
                              onTap: () => _selectScope(
                                'album',
                                volume: album['volume'] as String?,
                                bucketId: album['bucketId'] as int?,
                                name: album['name'] as String?,
                              ),
                            ),
                        ],
                      ),
                    ],
                    const SizedBox(height: 14),
                    SectionLabel(
                      strings.t('Altri contenuti', 'More content'),
                    ),
                    const SizedBox(height: 6),
                    _ChipStrip(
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
                    SectionLabel(
                      state.usbDirection == 'pull' ? strings.pull : strings.push,
                    ),
                    const SizedBox(height: 8),
                  ],
                  if (scopeType == 'documents' && !state.allFilesAccess && !usb)
                    NoticeCard(
                      icon: Icons.folder_open_outlined,
                      tone: NoticeTone.attention,
                      title: strings.sdUnavailable,
                      detail: strings.t(
                        'Per leggere documenti serve l’accesso a tutti i file.',
                        'Allow all-files access to include documents.',
                      ),
                      actionLabel: strings.accessFiles,
                      onAction: () => controller.action('openAllFilesSettings'),
                    )
                  else if (state.selectError != null)
                    NoticeCard(
                      icon: Icons.error_outline_rounded,
                      tone: NoticeTone.error,
                      title: strings.t(
                        'Lettura contenuti non riuscita',
                        'Could not read content',
                      ),
                      detail: state.selectError!,
                      actionLabel: strings.refresh,
                      onAction: () =>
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
                    if (state.scopeLoading)
                      const Padding(
                        padding: EdgeInsets.symmetric(vertical: 32),
                        child: Center(child: CircularProgressIndicator()),
                      )
                    else if (state.scopeItems.isEmpty)
                      _EmptyState(
                        icon: Icons.photo_library_outlined,
                        message: strings.noContent,
                      )
                    else ...[
                      _MediaToolbar(
                        controller: controller,
                        state: state,
                        strings: strings,
                        headerLabel: scopeType == 'music'
                            ? strings.music
                            : scopeType == 'documents'
                            ? strings.documents
                            : strings.photosVideos,
                      ),
                      const SizedBox(height: 2),
                      _HairlineGroup(
                        indent: 60,
                        children: [
                          for (final item in state.scopeItems)
                            _MediaRow(
                              controller: controller,
                              item: item,
                              selected:
                                  item.selected ||
                                  state.selectedUris.contains(item.uri),
                            ),
                        ],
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
          ),
          _ContentBar(
            controller: controller,
            state: state,
            strings: strings,
            selectedCount: selectedCount,
            usb: usb,
          ),
        ],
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

class _ContentBar extends StatelessWidget {
  const _ContentBar({
    required this.controller,
    required this.state,
    required this.strings,
    required this.selectedCount,
    required this.usb,
  });

  final AppController controller;
  final AppState state;
  final AppStrings strings;
  final int selectedCount;
  final bool usb;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    return DecoratedBox(
      decoration: BoxDecoration(
        color: palette.surface,
        border: Border(top: BorderSide(color: palette.line)),
      ),
      child: SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(20, 12, 20, 12),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                strings.selectedCount(selectedCount),
                style: theme.textTheme.titleSmall?.copyWith(
                  fontWeight: FontWeight.w600,
                  color: palette.ink,
                ),
              ),
              const SizedBox(height: 2),
              Text(
                usb
                    ? (state.usbDirection == 'push'
                          ? strings.t(
                              'Destinazione: il telefono collegato',
                              'Destination: the connected phone',
                            )
                          : strings.t(
                              'Destinazione: questo telefono',
                              'Destination: this phone',
                            ))
                    : strings.t(
                        'Destinazione: questo telefono ricevente',
                        'Destination: the receiving phone',
                      ),
                style: theme.textTheme.bodySmall?.copyWith(
                  color: palette.softInk,
                ),
              ),
              const SizedBox(height: 10),
              FilledButton(
                onPressed: selectedCount == 0
                    ? null
                    : () => controller.action(
                        usb ? 'startUsbTransfer' : 'startTransfer',
                      ),
                style: FilledButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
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
      ),
    );
  }
}

class _ChipStrip extends StatelessWidget {
  const _ChipStrip({required this.children});

  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    return Wrap(spacing: 8, runSpacing: 8, children: children);
  }
}

class _MediaToolbar extends StatelessWidget {
  const _MediaToolbar({
    required this.controller,
    required this.state,
    required this.strings,
    required this.headerLabel,
  });

  final AppController controller;
  final AppState state;
  final AppStrings strings;
  final String headerLabel;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    final allSelected = state.selectedUris.containsAll(
      state.scopeItems.map((item) => item.uri),
    );
    return Wrap(
      alignment: WrapAlignment.spaceBetween,
      crossAxisAlignment: WrapCrossAlignment.center,
      spacing: 4,
      runSpacing: 2,
      children: [
        Text(
          headerLabel,
          style: theme.textTheme.titleSmall?.copyWith(
            fontWeight: FontWeight.w600,
            color: palette.ink,
          ),
        ),
        Wrap(
          crossAxisAlignment: WrapCrossAlignment.center,
          children: [
            TextButton.icon(
              onPressed: () => controller.action('toggleAllInScope'),
              icon: const Icon(Icons.select_all_rounded, size: 18),
              label: Text(
                allSelected ? strings.deselectAll : strings.selectAll,
              ),
              style: TextButton.styleFrom(
                padding: const EdgeInsets.symmetric(horizontal: 8),
                minimumSize: const Size(48, 48),
                textStyle: theme.textTheme.labelLarge?.copyWith(
                  fontSize: 13.5,
                  fontWeight: FontWeight.w500,
                ),
              ),
            ),
            PopupMenuButton<String>(
              tooltip: strings.sort,
              padding: EdgeInsets.zero,
              onSelected: (order) => controller.action('changeSortOrder', {
                'order': order,
              }),
              itemBuilder: (_) => [
                for (final (value, label) in [
                  ('newest', strings.newest),
                  ('oldest', strings.oldest),
                  ('sizeDesc', strings.largest),
                  ('sizeAsc', strings.smallest),
                ])
                  PopupMenuItem(
                    value: value,
                    child: Row(
                      children: [
                        SizedBox(
                          width: 22,
                          child: state.sortOrder == value
                              ? Icon(
                                  Icons.check_rounded,
                                  size: 18,
                                  color: palette.accent,
                                )
                              : null,
                        ),
                        Text(label),
                      ],
                    ),
                  ),
              ],
              icon: Icon(Icons.sort_rounded, size: 20, color: palette.softInk),
            ),
          ],
        ),
      ],
    );
  }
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
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    return _HairlineGroup(
      indent: 46,
      children: [
        for (final key in categories)
          _categoryTile(context, palette, key),
      ],
    );
  }

  Widget _categoryTile(BuildContext context, AppPalette palette, String key) {
    final stat = stats[key] ?? const CategoryStat();
    final selected = state.selectedCategories.contains(key);
    return CheckboxListTile(
      value: selected,
      onChanged: stat.count == 0
          ? null
          : (checked) => controller.action('toggleCategory', {
              'category': key,
              'enabled': checked ?? false,
            }),
      title: Text(
        strings.category(key),
        style: Theme.of(context).textTheme.titleSmall?.copyWith(
          fontWeight: FontWeight.w500,
          color: palette.ink,
        ),
      ),
      subtitle: Text(
        '${stat.count} · ${formatBytes(stat.sizeBytes)}',
        style: metricText(context, size: 12.5, color: palette.softInk),
      ),
      secondary: Icon(_categoryIcon(key), color: palette.softInk, size: 22),
      controlAffinity: ListTileControlAffinity.trailing,
      contentPadding: const EdgeInsets.symmetric(vertical: 2),
    );
  }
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
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    return Material(
      color: selected
          ? palette.accentSoft.withValues(alpha: 0.55)
          : Colors.transparent,
      child: InkWell(
        onTap: () => controller.action('toggleMediaItem', {'uri': item.uri}),
        child: Container(
          constraints: const BoxConstraints(minHeight: 64),
          padding: const EdgeInsets.symmetric(vertical: 8),
          child: Row(
            children: [
              _Thumbnail(controller: controller, item: item),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(
                      item.name,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: theme.textTheme.titleSmall?.copyWith(
                        fontSize: 15,
                        fontWeight: FontWeight.w500,
                        color: palette.ink,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      '${formatBytes(item.sizeBytes)}${item.album == null ? '' : ' · ${item.album}'}',
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: metricText(
                        context,
                        size: 12.5,
                        color: palette.softInk,
                      ),
                    ),
                  ],
                ),
              ),
              Checkbox(
                value: selected,
                onChanged: (_) =>
                    controller.action('toggleMediaItem', {'uri': item.uri}),
              ),
            ],
          ),
        ),
      ),
    );
  }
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
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) _load();
    });
  }

  @override
  void didUpdateWidget(covariant _Thumbnail oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.item.uri != widget.item.uri) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (mounted) _load();
      });
    }
  }

  Future<void> _load() async {
    final uri = widget.item.uri;
    final value = await widget.controller.value<Uint8List>('loadThumbnail', {
      'uri': uri,
    });
    if (mounted && widget.item.uri == uri) setState(() => bytes = value);
  }

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final icon = _categoryIcon(widget.item.category);
    return ClipRRect(
      borderRadius: BorderRadius.circular(AppRadii.thumb),
      child: SizedBox(
        width: 48,
        height: 48,
        child: bytes == null
            ? ColoredBox(
                color: palette.surfaceAlt,
                child: Icon(icon, color: palette.softInk, size: 21),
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
    final percent = progress == null ? null : (progress * 100).round();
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
    final trackProgress = status == TransferStatus.done
        ? 1.0
        : (progress ?? 0.0);
    final leftTitle = state.isSending
        ? strings.t('Questo telefono', 'This phone')
        : (state.peerName ?? strings.t('Telefono vicino', 'Nearby phone'));
    final rightTitle = state.isSending
        ? (state.peerName ?? strings.t('Telefono vicino', 'Nearby phone'))
        : strings.t('Questo telefono', 'This phone');
    final statusColor = switch (status) {
      TransferStatus.failed => palette.danger,
      TransferStatus.cancelled => palette.softInk,
      _ => palette.accent,
    };
    return Scaffold(
      appBar: _AppBar(
        title: strings.transfer,
        controller: controller,
        showBack: false,
        backTooltip: strings.back,
      ),
      body: SafeArea(
        top: false,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 12, 20, 28),
          children: [
            RouteEndpoints(
              leftLabel: strings.t('Da', 'From'),
              leftTitle: leftTitle,
              rightLabel: strings.t('A', 'To'),
              rightTitle: rightTitle,
              progress: trackProgress,
              trackLabel: strings.t(
                'Percorso del trasferimento',
                'Transfer route',
              ),
            ),
            const SizedBox(height: 24),
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Padding(
                  padding: const EdgeInsets.only(top: 2),
                  child: Icon(
                    _transferIcon(status),
                    size: 22,
                    color: statusColor,
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        title,
                        style: theme.textTheme.headlineSmall?.copyWith(
                          color: palette.ink,
                        ),
                      ),
                      const SizedBox(height: 2),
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
            const SizedBox(height: 20),
            if (status == TransferStatus.connecting ||
                status == TransferStatus.idle)
              SurfacePanel(
                padding: const EdgeInsets.all(16),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Icon(
                      Icons.sync_rounded,
                      size: 20,
                      color: palette.accent,
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            strings.preparing,
                            style: theme.textTheme.titleSmall?.copyWith(
                              fontWeight: FontWeight.w500,
                              color: palette.ink,
                            ),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            state.mode == 'receive'
                                ? strings.waitingData
                                : strings.preparing,
                            style: theme.textTheme.bodySmall?.copyWith(
                              color: palette.softInk,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              )
            else if (status == TransferStatus.running) ...[
              Row(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text(
                    percent == null ? '—' : '$percent%',
                    style: metricText(
                      context,
                      size: 44,
                      weight: FontWeight.w600,
                      height: 1,
                    ),
                  ),
                  const SizedBox(width: 14),
                  Expanded(
                    child: Padding(
                      padding: const EdgeInsets.only(bottom: 3),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          Text(
                            '${formatBytes(sent)} ${strings.bytesLabel}',
                            textAlign: TextAlign.end,
                            style: metricText(
                              context,
                              size: 13.5,
                              weight: FontWeight.w500,
                            ),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            total == 0 ? '—' : formatBytes(total),
                            textAlign: TextAlign.end,
                            style: metricText(
                              context,
                              size: 12.5,
                              color: palette.softInk,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 22),
              Row(
                children: [
                  Expanded(
                    child: SectionLabel(strings.currentItem),
                  ),
                  if (transfer['speedBps'] is num)
                    Text(
                      '${formatBytes((transfer['speedBps']! as num).toInt())}/s',
                      style: metricText(
                        context,
                        size: 12.5,
                        weight: FontWeight.w500,
                        color: palette.accent,
                      ),
                    ),
                ],
              ),
              const SizedBox(height: 5),
              Text(
                transfer['itemName'] as String? ?? strings.running,
                style: theme.textTheme.titleLarge?.copyWith(color: palette.ink),
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
              ),
            ] else if (status == TransferStatus.failed)
              NoticeCard(
                icon: Icons.error_outline_rounded,
                tone: NoticeTone.error,
                title: strings.failed,
                detail: transfer['message'] as String? ?? '',
              )
            else if (status == TransferStatus.done) ...[
              SurfacePanel(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      '${summary['items'] ?? 0} ${strings.t('elementi trasferiti', 'items transferred')}',
                      style: theme.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.w500,
                        color: palette.ink,
                      ),
                    ),
                    const SizedBox(height: 6),
                    Text(
                      formatBytes(
                        summary['bytes'] is num
                            ? (summary['bytes']! as num).toInt()
                            : 0,
                      ),
                      style: metricText(
                        context,
                        size: 30,
                        weight: FontWeight.w600,
                        color: palette.accent,
                        height: 1.2,
                      ),
                    ),
                    if (summary['details'] is List)
                      ...((summary['details']! as List).whereType<String>().map(
                        (detail) => Padding(
                          padding: const EdgeInsets.only(top: 8),
                          child: Text(detail, style: theme.textTheme.bodySmall),
                        ),
                      )),
                  ],
                ),
              ),
            ] else
              SurfacePanel(
                padding: const EdgeInsets.all(16),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Icon(
                      Icons.stop_circle_outlined,
                      size: 20,
                      color: palette.softInk,
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            strings.cancelled,
                            style: theme.textTheme.titleSmall?.copyWith(
                              fontWeight: FontWeight.w500,
                              color: palette.ink,
                            ),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            strings.t(
                              'Il trasferimento è stato interrotto',
                              'The transfer was stopped',
                            ),
                            style: theme.textTheme.bodySmall?.copyWith(
                              color: palette.softInk,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            const SizedBox(height: 26),
            if (active)
              OutlinedButton.icon(
                onPressed: () => _confirmStop(context),
                icon: const Icon(Icons.stop_circle_outlined, size: 20),
                label: Text(strings.stop),
                style: OutlinedButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
                  foregroundColor: palette.danger,
                  side: BorderSide(
                    color: palette.danger.withValues(alpha: 0.45),
                  ),
                ),
              )
            else ...[
              FilledButton.icon(
                onPressed: () => controller.action('goHome'),
                icon: const Icon(Icons.check_rounded, size: 20),
                label: Text(strings.t('Torna all’inizio', 'Back to home')),
                style: FilledButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
                ),
              ),
              const SizedBox(height: 8),
              TextButton.icon(
                onPressed: () => controller.action('openReceived'),
                icon: const Icon(Icons.receipt_long_outlined, size: 20),
                label: Text(strings.received),
              ),
            ],
          ],
        ),
      ),
    );
  }

  Future<void> _confirmStop(BuildContext context) async {
    final scheme = Theme.of(context).colorScheme;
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
            style: FilledButton.styleFrom(
              backgroundColor: scheme.error,
              foregroundColor: scheme.onError,
            ),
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
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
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
        top: false,
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 28),
          children: [
            Text(
              strings.usbIntro,
              style: theme.textTheme.bodyMedium?.copyWith(
                color: palette.softInk,
              ),
            ),
            const SizedBox(height: 20),
            if (status == 'ready') ...[
              _StatusLine(
                icon: Icons.usb_rounded,
                title: name ?? strings.usb,
                detail: strings.t(
                  'Collegamento MTP attivo.',
                  'MTP connection is ready.',
                ),
              ),
              const SizedBox(height: 22),
              SectionLabel(strings.t('Cosa vuoi fare', 'What do you want to do')),
              const SizedBox(height: 4),
              _HairlineGroup(
                indent: 36,
                children: [
                  _ListAction(
                    icon: Icons.download_rounded,
                    title: strings.pull,
                    detail: strings.t(
                      'Copia dal dispositivo collegato a questo telefono',
                      'Copy files from the connected phone to this one',
                    ),
                    onTap: () => controller.action('chooseUsbDirection', {
                      'direction': 'pull',
                    }),
                  ),
                  _ListAction(
                    icon: Icons.upload_rounded,
                    title: strings.push,
                    detail: strings.t(
                      'Invia i contenuti di questo telefono al dispositivo collegato',
                      'Copy this phone’s files to the connected phone',
                    ),
                    onTap: () => controller.action('chooseUsbDirection', {
                      'direction': 'push',
                    }),
                  ),
                ],
              ),
            ] else if (status == 'permissionNeeded') ...[
              NoticeCard(
                icon: Icons.usb_rounded,
                tone: NoticeTone.attention,
                title: name ?? strings.usb,
                detail: strings.t(
                  'Android deve autorizzare l’accesso al dispositivo.',
                  'Android needs permission to access this device.',
                ),
                actionLabel: strings.requestUsb,
                onAction: () => controller.action('requestUsbPermission'),
              ),
              const SizedBox(height: 14),
              OutlinedButton.icon(
                onPressed: () => controller.action('refreshUsb'),
                icon: const Icon(Icons.refresh_rounded, size: 20),
                label: Text(strings.refreshUsb),
                style: OutlinedButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
                ),
              ),
            ] else if (status == 'error') ...[
              NoticeCard(
                icon: Icons.error_outline_rounded,
                tone: NoticeTone.error,
                title: strings.t(
                  'Collegamento non riuscito',
                  'Connection failed',
                ),
                detail: error ?? '',
              ),
              const SizedBox(height: 14),
              OutlinedButton.icon(
                onPressed: () => controller.action('refreshUsb'),
                icon: const Icon(Icons.refresh_rounded, size: 20),
                label: Text(strings.refreshUsb),
                style: OutlinedButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
                ),
              ),
            ] else ...[
              const SizedBox(height: 16),
              Center(
                child: Column(
                  children: [
                    Icon(
                      Icons.usb_off_rounded,
                      size: 34,
                      color: palette.softInk,
                    ),
                    const SizedBox(height: 12),
                    Text(
                      strings.noDevice,
                      textAlign: TextAlign.center,
                      style: theme.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.w500,
                        color: palette.ink,
                      ),
                    ),
                    const SizedBox(height: 6),
                    Text(
                      strings.t(
                        'Verifica che il telefono collegato sia in modalità Trasferimento file.',
                        'Make sure the connected phone is in File transfer mode.',
                      ),
                      textAlign: TextAlign.center,
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: palette.softInk,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 24),
              FilledButton.icon(
                onPressed: () => controller.action('refreshUsb'),
                icon: const Icon(Icons.refresh_rounded, size: 20),
                label: Text(strings.refreshUsb),
                style: FilledButton.styleFrom(
                  minimumSize: const Size.fromHeight(52),
                ),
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
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    if (rows.isEmpty) {
      return _EmptyState(
        icon: isSms ? Icons.sms_outlined : Icons.call_outlined,
        message: empty,
      );
    }
    return ListView(
      padding: const EdgeInsets.fromLTRB(20, 6, 20, 28),
      children: [
        Align(
          alignment: Alignment.centerRight,
          child: TextButton.icon(
            onPressed: () => controller.action(clearMethod),
            icon: const Icon(Icons.delete_outline_rounded, size: 20),
            label: Text(strings.clear),
            style: TextButton.styleFrom(
              padding: const EdgeInsets.symmetric(horizontal: 8),
            ),
          ),
        ),
        const SizedBox(height: 2),
        _HairlineGroup(
          indent: 44,
          children: [
            for (final row in rows)
              _ReceivedRow(row: row, strings: strings, isSms: isSms),
          ],
        ),
        const SizedBox(height: 14),
        Text(
          strings.t(
            'Gli SMS e le chiamate ricevuti restano qui: Android non permette di scriverli nelle app di sistema.',
            'Received texts and calls stay here: Android does not let apps write them into the system apps.',
          ),
          style: theme.textTheme.bodySmall?.copyWith(color: palette.softInk),
        ),
      ],
    );
  }
}

class _ReceivedRow extends StatelessWidget {
  const _ReceivedRow({
    required this.row,
    required this.strings,
    required this.isSms,
  });

  final Map<String, Object?> row;
  final AppStrings strings;
  final bool isSms;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    final text = isSms
        ? (row['body'] as String? ?? '')
        : _callType(row['type'], strings);
    final contact = isSms
        ? (row['address'] as String? ?? '')
        : (row['number'] as String? ?? '');
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 12),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Padding(
            padding: const EdgeInsets.only(top: 2),
            child: Icon(
              isSms ? Icons.sms_outlined : Icons.call_outlined,
              size: 20,
              color: palette.softInk,
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Expanded(
                      child: Text(
                        contact.isEmpty
                            ? strings.t('Numero sconosciuto', 'Unknown number')
                            : contact,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: theme.textTheme.titleSmall?.copyWith(
                          fontWeight: FontWeight.w500,
                          color: palette.ink,
                        ),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Text(
                      _date(row['date']),
                      style: metricText(
                        context,
                        size: 12,
                        color: palette.softInk,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 3),
                Text(
                  text,
                  maxLines: isSms ? 4 : 2,
                  overflow: TextOverflow.ellipsis,
                  style: isSms
                      ? theme.textTheme.bodyMedium
                      : theme.textTheme.bodySmall,
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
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

class _HairlineGroup extends StatelessWidget {
  const _HairlineGroup({required this.children, this.indent = 0});

  final List<Widget> children;
  final double indent;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    return DecoratedBox(
      decoration: BoxDecoration(
        border: Border(
          top: BorderSide(color: palette.line),
          bottom: BorderSide(color: palette.line),
        ),
      ),
      child: Column(
        children: [
          for (var i = 0; i < children.length; i++) ...[
            if (i > 0) Divider(height: 1, indent: indent),
            children[i],
          ],
        ],
      ),
    );
  }
}

class _ActionPlate extends StatelessWidget {
  const _ActionPlate({
    required this.icon,
    required this.title,
    required this.detail,
    required this.onTap,
    this.prominent = false,
  });
  final IconData icon;
  final String title;
  final String detail;
  final VoidCallback onTap;
  final bool prominent;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    final foreground = prominent ? palette.onAccent : palette.ink;
    final shape = RoundedRectangleBorder(
      borderRadius: BorderRadius.circular(AppRadii.panel),
      side: prominent ? BorderSide.none : BorderSide(color: palette.line),
    );
    return Material(
      color: prominent ? palette.accent : palette.surface,
      shape: shape,
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Container(
          constraints: const BoxConstraints(minHeight: 76),
          padding: const EdgeInsets.fromLTRB(16, 14, 14, 14),
          child: Row(
            children: [
              Icon(
                icon,
                size: 22,
                color: prominent ? palette.onAccent : palette.accent,
              ),
              const SizedBox(width: 14),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(
                      title,
                      style: theme.textTheme.titleMedium?.copyWith(
                        color: foreground,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      detail,
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: prominent
                            ? palette.onAccent.withValues(alpha: 0.82)
                            : palette.softInk,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 8),
              Icon(
                Icons.arrow_forward_rounded,
                size: 20,
                color: prominent ? palette.onAccent : palette.softInk,
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _ListAction extends StatelessWidget {
  const _ListAction({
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
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    return InkWell(
      onTap: onTap,
      child: Container(
        constraints: const BoxConstraints(minHeight: 64),
        padding: const EdgeInsets.symmetric(vertical: 12),
        child: Row(
          children: [
            Icon(icon, size: 22, color: palette.softInk),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: theme.textTheme.titleSmall?.copyWith(
                      fontWeight: FontWeight.w500,
                      color: palette.ink,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    detail,
                    style: theme.textTheme.bodySmall?.copyWith(
                      color: palette.softInk,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 8),
            Icon(
              Icons.chevron_right_rounded,
              size: 20,
              color: palette.softInk,
            ),
          ],
        ),
      ),
    );
  }
}

class _EmptyState extends StatelessWidget {
  const _EmptyState({required this.icon, required this.message});
  final IconData icon;
  final String message;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final theme = Theme.of(context);
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 40),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 32, color: palette.softInk),
          const SizedBox(height: 10),
          Text(
            message,
            style: theme.textTheme.bodyMedium?.copyWith(color: palette.softInk),
            textAlign: TextAlign.center,
          ),
        ],
      ),
    );
  }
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
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    return ChoiceChip(
      label: Text(label),
      selected: selected,
      onSelected: (_) => onTap(),
      showCheckmark: false,
      selectedColor: palette.accentSoft,
      backgroundColor: palette.surface,
      side: BorderSide(
        color: selected ? palette.accent.withValues(alpha: 0.55) : palette.line,
        width: 1,
      ),
      labelStyle: TextStyle(
        fontFamily: AppFonts.sans,
        color: selected ? palette.accent : palette.ink,
        fontSize: 13.5,
        fontWeight: selected ? FontWeight.w500 : FontWeight.w400,
      ),
    );
  }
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
  TransferStatus.done => Icons.check_circle_outline_rounded,
  TransferStatus.cancelled => Icons.stop_circle_outlined,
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
