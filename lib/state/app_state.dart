enum AppScreen {
  home,
  connectSend,
  connectReceive,
  selectContent,
  transfer,
  received,
  usbConnect,
  usbSelect,
}

enum TransferStatus { idle, connecting, running, done, cancelled, failed }

class CategoryStat {
  const CategoryStat({this.count = 0, this.sizeBytes = 0});

  final int count;
  final int sizeBytes;

  factory CategoryStat.fromValue(Object? value) {
    final map = _asMap(value);
    return CategoryStat(
      count: _asInt(map['count']),
      sizeBytes: _asInt(map['sizeBytes']),
    );
  }
}

class ContentItem {
  const ContentItem({
    required this.id,
    required this.uri,
    required this.name,
    required this.sizeBytes,
    required this.category,
    this.mimeType,
    this.album,
    this.dateAdded = 0,
    this.selected = false,
  });

  final int id;
  final String uri;
  final String name;
  final int sizeBytes;
  final String category;
  final String? mimeType;
  final String? album;
  final int dateAdded;
  final bool selected;

  factory ContentItem.fromValue(Object? value) {
    final map = _asMap(value);
    return ContentItem(
      id: _asInt(map['id']),
      uri: _asString(map['uri']),
      name: _asString(map['name']),
      sizeBytes: _asInt(map['sizeBytes']),
      category: _asString(map['category']),
      mimeType: map['mimeType'] as String?,
      album: map['album'] as String?,
      dateAdded: _asInt(map['dateAdded']),
      selected: map['selected'] == true,
    );
  }
}

class AppState {
  const AppState({
    this.screen = AppScreen.home,
    this.language = 'it',
    this.deviceName = '',
    this.mode = 'send',
    this.peers = const [],
    this.discoveryError,
    this.networkNotice,
    this.connecting = false,
    this.peerName,
    this.receiveCode = '',
    this.receiveCodeExpiresAt = 0,
    this.receiveCodeExpired = true,
    this.missingPermissions = const [],
    this.allFilesAccess = false,
    this.usbState = const {},
    this.usbDirection,
    this.usbLoading = false,
    this.stats = const {},
    this.selectedCategories = const {},
    this.selectError,
    this.volumes = const [],
    this.albums = const [],
    this.drawerStats = const {},
    this.dataStats = const {},
    this.currentScope = const {'type': 'all'},
    this.scopeItems = const [],
    this.scopeLoading = false,
    this.sortOrder = 'newest',
    this.selectedUris = const {},
    this.selectedMediaCount = 0,
    this.transfer = const {'status': 'idle'},
    this.isSending = false,
    this.receivedSms = const [],
    this.receivedCalls = const [],
  });

  final AppScreen screen;
  final String language;
  final String deviceName;
  final String mode;
  final List<Map<String, Object?>> peers;
  final String? discoveryError;
  final String? networkNotice;
  final bool connecting;
  final String? peerName;
  final String receiveCode;
  final int receiveCodeExpiresAt;
  final bool receiveCodeExpired;
  final List<String> missingPermissions;
  final bool allFilesAccess;
  final Map<String, Object?> usbState;
  final String? usbDirection;
  final bool usbLoading;
  final Map<String, CategoryStat> stats;
  final Set<String> selectedCategories;
  final String? selectError;
  final List<String> volumes;
  final List<Map<String, Object?>> albums;
  final Map<String, CategoryStat> drawerStats;
  final Map<String, CategoryStat> dataStats;
  final Map<String, Object?> currentScope;
  final List<ContentItem> scopeItems;
  final bool scopeLoading;
  final String sortOrder;
  final Set<String> selectedUris;
  final int selectedMediaCount;
  final Map<String, Object?> transfer;
  final bool isSending;
  final List<Map<String, Object?>> receivedSms;
  final List<Map<String, Object?>> receivedCalls;

  TransferStatus get transferStatus => switch (transfer['status']) {
    'connecting' => TransferStatus.connecting,
    'running' => TransferStatus.running,
    'done' => TransferStatus.done,
    'cancelled' => TransferStatus.cancelled,
    'failed' => TransferStatus.failed,
    _ => TransferStatus.idle,
  };

  factory AppState.fromMap(Map<Object?, Object?> source) {
    final map = _asMap(source);
    return AppState(
      screen: _screen(map['screen']),
      language: map['language'] == 'en' ? 'en' : 'it',
      deviceName: _asString(map['deviceName']),
      mode: _asString(map['mode'], 'send'),
      peers: _asMapList(map['peers']),
      discoveryError: map['discoveryError'] as String?,
      networkNotice: map['networkNotice'] as String?,
      connecting: map['connecting'] == true,
      peerName: map['peerName'] as String?,
      receiveCode: _asString(map['receiveCode']),
      receiveCodeExpiresAt: _asInt(map['receiveCodeExpiresAt']),
      receiveCodeExpired: map['receiveCodeExpired'] != false,
      missingPermissions: _asStringList(map['missingPermissions']),
      allFilesAccess: map['allFilesAccess'] == true,
      usbState: _asMap(map['usbState']),
      usbDirection: map['usbDirection'] as String?,
      usbLoading: map['usbLoading'] == true,
      stats: _asStats(map['stats']),
      selectedCategories: _asStringList(map['selectedCategories']).toSet(),
      selectError: map['selectError'] as String?,
      volumes: _asStringList(map['volumes']),
      albums: _asMapList(map['albums']),
      drawerStats: _asStats(map['drawerStats']),
      dataStats: _asStats(map['dataStats']),
      currentScope: _asMap(map['currentScope']).isEmpty
          ? const {'type': 'all'}
          : _asMap(map['currentScope']),
      scopeItems: _asObjectList(map['scopeItems'])
          .whereType<Map>()
          .map(ContentItem.fromValue)
          .toList(growable: false),
      scopeLoading: map['scopeLoading'] == true,
      sortOrder: _asString(map['sortOrder'], 'newest'),
      selectedUris: _asStringList(map['selectedUris']).toSet(),
      selectedMediaCount: _asInt(map['selectedMediaCount']),
      transfer: _asMap(map['transfer']).isEmpty
          ? const {'status': 'idle'}
          : _asMap(map['transfer']),
      isSending: map['isSending'] == true,
      receivedSms: _asMapList(map['receivedSms']),
      receivedCalls: _asMapList(map['receivedCalls']),
    );
  }
}

AppScreen _screen(Object? value) => switch (value) {
  'connectSend' => AppScreen.connectSend,
  'connectReceive' => AppScreen.connectReceive,
  'selectContent' => AppScreen.selectContent,
  'transfer' => AppScreen.transfer,
  'received' => AppScreen.received,
  'usbConnect' => AppScreen.usbConnect,
  'usbSelect' => AppScreen.usbSelect,
  _ => AppScreen.home,
};

Map<String, Object?> _asMap(Object? value) {
  if (value is! Map) return <String, Object?>{};
  return value.map((key, item) => MapEntry(key.toString(), item));
}

List<Object?> _asObjectList(Object? value) =>
    value is List ? List<Object?>.from(value) : const [];

List<Map<String, Object?>> _asMapList(Object? value) =>
    _asObjectList(value).map(_asMap).toList(growable: false);

List<String> _asStringList(Object? value) =>
    _asObjectList(value).whereType<String>().toList(growable: false);

Map<String, CategoryStat> _asStats(Object? value) =>
    _asMap(value)
        .map((key, item) => MapEntry(key, CategoryStat.fromValue(item)));

String _asString(Object? value, [String fallback = '']) =>
    value is String ? value : fallback;

int _asInt(Object? value) => value is num ? value.toInt() : 0;
