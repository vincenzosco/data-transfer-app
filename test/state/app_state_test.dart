import 'package:flutter_test/flutter_test.dart';

import 'package:copia_dati/l10n/strings.dart';
import 'package:copia_dati/state/app_state.dart';

void main() {
  group('AppState.fromMap', () {
    test('returns safe defaults for an empty snapshot', () {
      final state = AppState.fromMap(const {});

      expect(state.screen, AppScreen.home);
      expect(state.language, 'it');
      expect(state.receiveCodeExpired, isTrue);
      expect(state.stats, isEmpty);
      expect(state.transferStatus, TransferStatus.idle);
    });

    test('maps complete content, peers and transfer snapshots', () {
      final state = AppState.fromMap({
        'screen': 'selectContent',
        'language': 'en',
        'peers': [
          {'name': 'Phone B', 'address': '192.168.1.4', 'port': 45871},
        ],
        'stats': {
          'image': {'count': 4, 'sizeBytes': 8192},
        },
        'scopeItems': [
          {
            'id': 7,
            'uri': 'content://photo/7',
            'name': 'photo.jpg',
            'sizeBytes': 1200,
            'category': 'image',
            'selected': true,
          },
        ],
        'transfer': {'status': 'running', 'sentBytes': 100, 'totalBytes': 400},
      });

      expect(state.screen, AppScreen.selectContent);
      expect(state.language, 'en');
      expect(state.peers.single['name'], 'Phone B');
      expect(state.stats['image']?.count, 4);
      expect(state.scopeItems.single.selected, isTrue);
      expect(state.transferStatus, TransferStatus.running);
    });

    test('ignores malformed enum values and nullable fields safely', () {
      final state = AppState.fromMap({
        'screen': 'futureScreen',
        'language': 'fr',
        'receiveCodeExpiresAt': 'soon',
        'scopeItems': [null, 4, 'bad'],
        'stats': {'image': null, 'video': 'bad'},
        'transfer': {'status': 'unknown'},
      });

      expect(state.screen, AppScreen.home);
      expect(state.language, 'it');
      expect(state.receiveCodeExpiresAt, 0);
      expect(state.scopeItems, isEmpty);
      expect(state.stats['image']?.count, 0);
      expect(state.transferStatus, TransferStatus.idle);
    });
  });

  test('formats decimal byte sizes and pairing expiry', () {
    expect(formatBytes(0), '0 B');
    expect(formatBytes(1536), '1.5 kB');
    expect(formatBytes(1200000), '1.2 MB');
    expect(
      formatRemaining(61000, DateTime.fromMillisecondsSinceEpoch(0)),
      '1:01',
    );
    expect(formatRemaining(0, DateTime.fromMillisecondsSinceEpoch(0)), '0:00');
  });
}
