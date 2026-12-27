import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:copia_dati/main.dart';
import 'package:copia_dati/platform/app_bridge.dart';
import 'package:copia_dati/state/app_controller.dart';

class FakeGateway implements AppGateway {
  FakeGateway(this.snapshot);

  Map<Object?, Object?> snapshot;
  final StreamController<Map<Object?, Object?>> _events =
      StreamController<Map<Object?, Object?>>.broadcast();

  @override
  Stream<Map<Object?, Object?>> get states => _events.stream;

  @override
  Future<Map<Object?, Object?>> getState() async => snapshot;

  @override
  Future<Object?> invoke(
    String method, [
    Map<String, Object?>? arguments,
  ]) async => null;

  Future<void> close() => _events.close();
}

Future<void> pumpAt(
  WidgetTester tester,
  Map<Object?, Object?> snapshot, {
  bool settle = true,
}) async {
  tester.view.physicalSize = const Size(360 * 2, 800 * 2);
  tester.view.devicePixelRatio = 2;
  tester.platformDispatcher.textScaleFactorTestValue = 1.3;
  addTearDown(tester.view.resetPhysicalSize);
  addTearDown(tester.view.resetDevicePixelRatio);
  addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
  final gateway = FakeGateway(snapshot);
  await tester.pumpWidget(
    CopiaDatiApp(controller: AppController(gateway: gateway)),
  );
  if (settle) {
    await tester.pumpAndSettle();
  } else {
    for (var i = 0; i < 5; i++) {
      await tester.pump(const Duration(milliseconds: 50));
    }
  }
  expect(tester.takeException(), isNull);
  addTearDown(gateway.close);
}

void main() {
  testWidgets('large text home with permissions', (tester) async {
    await pumpAt(tester, const {
      'screen': 'home',
      'language': 'it',
      'deviceName': 'Pixel 7 di Vincenzo',
      'missingPermissions': ['a', 'b'],
    });
  });

  testWidgets('large text receive pairing', (tester) async {
    await pumpAt(tester, {
      'screen': 'connectReceive',
      'language': 'it',
      'receiveCode': '482913',
      'receiveCodeExpired': false,
      'receiveCodeExpiresAt':
          DateTime.now().millisecondsSinceEpoch + 5 * 60 * 1000,
    }, settle: false);
  });

  testWidgets('large text send discovery + dialog', (tester) async {
    await pumpAt(tester, const {
      'screen': 'connectSend',
      'language': 'it',
      'peers': [
        {'name': 'Pixel 7 di Marco', 'address': '192.168.1.24', 'port': 0},
      ],
      'networkNotice': 'Rete locale attiva',
    });
    await tester.dragUntilVisible(
      find.text('Pixel 7 di Marco'),
      find.byType(ListView),
      const Offset(0, -160),
    );
    await tester.ensureVisible(find.text('Pixel 7 di Marco'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Pixel 7 di Marco'));
    await tester.pumpAndSettle();
    expect(find.byType(AlertDialog), findsOneWidget);
    expect(tester.takeException(), isNull);
  });

  testWidgets('large text content media', (tester) async {
    await pumpAt(tester, const {
      'screen': 'selectContent',
      'language': 'it',
      'currentScope': {'type': 'all'},
      'volumes': ['external_primary', '1a2b-3c4d'],
      'albums': [
        {
          'name': 'Vacanze',
          'count': 124,
          'bucketId': 1,
          'volume': 'external_primary',
        },
      ],
      'dataStats': {
        'contacts': {'count': 412, 'sizeBytes': 180000},
      },
      'selectedUris': ['content://media/2'],
      'selectedMediaCount': 2,
      'scopeItems': [
        {
          'id': 1,
          'uri': 'content://media/1',
          'name': 'IMG_20260814_192044_lunga_foto.jpg',
          'sizeBytes': 4200000,
          'category': 'image',
          'album': 'Vacanze',
        },
        {
          'id': 2,
          'uri': 'content://media/2',
          'name': 'VID_20260812_081522.mp4',
          'sizeBytes': 184000000,
          'category': 'video',
          'selected': true,
        },
      ],
    });
  });

  testWidgets('large text content data', (tester) async {
    await pumpAt(tester, const {
      'screen': 'selectContent',
      'language': 'it',
      'currentScope': {'type': 'data'},
      'dataStats': {
        'contacts': {'count': 412, 'sizeBytes': 180000},
        'sms': {'count': 860, 'sizeBytes': 4200000},
        'calls': {'count': 240, 'sizeBytes': 96000},
      },
      'selectedCategories': ['contacts', 'sms'],
    });
  });

  testWidgets('large text content empty', (tester) async {
    await pumpAt(tester, const {
      'screen': 'selectContent',
      'language': 'en',
      'currentScope': {'type': 'all'},
      'scopeItems': [],
    });
  });

  testWidgets('large text transfer running + stop dialog', (tester) async {
    await pumpAt(tester, const {
      'screen': 'transfer',
      'language': 'it',
      'mode': 'send',
      'isSending': true,
      'peerName': 'Pixel 7 di Marco',
      'transfer': {
        'status': 'running',
        'sentBytes': 52428800,
        'totalBytes': 134217728,
        'itemName': 'IMG_20260814_192044.jpg',
        'speedBps': 4200000,
      },
    });
    await tester.tap(find.text('Interrompi'));
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
  });

  testWidgets('large text transfer done', (tester) async {
    await pumpAt(tester, const {
      'screen': 'transfer',
      'language': 'it',
      'mode': 'send',
      'isSending': true,
      'peerName': 'Pixel 7 di Marco',
      'transfer': {
        'status': 'done',
        'summary': {
          'items': 1284,
          'bytes': 2410000000,
          'details': ['Foto: 1180', 'Video: 42', 'Contatti e messaggi: 62'],
        },
      },
    });
  });

  testWidgets('large text transfer failed', (tester) async {
    await pumpAt(tester, const {
      'screen': 'transfer',
      'language': 'it',
      'mode': 'send',
      'isSending': true,
      'transfer': {
        'status': 'failed',
        'message': 'Connessione interrotta dal dispositivo ricevente.',
      },
    });
  });

  testWidgets('large text usb ready/noDevice', (tester) async {
    await pumpAt(tester, const {
      'screen': 'usbConnect',
      'language': 'it',
      'usbState': {'status': 'ready', 'deviceName': 'Galaxy A54'},
    });
  });

  testWidgets('large text usb no device', (tester) async {
    await pumpAt(tester, const {
      'screen': 'usbConnect',
      'language': 'it',
      'usbState': {'status': 'noDevice'},
    });
  });

  testWidgets('large text received sms + calls', (tester) async {
    await pumpAt(tester, {
      'screen': 'received',
      'language': 'it',
      'receivedSms': [
        {
          'address': '+39 333 555 0142',
          'body': 'Cena stasera alle 20? Prenoto per quattro.',
          'date': DateTime(2026, 8, 14, 19, 44).millisecondsSinceEpoch,
        },
      ],
      'receivedCalls': [
        {
          'number': '+39 333 555 0142',
          'type': 3,
          'date': DateTime(2026, 8, 14, 19, 44).millisecondsSinceEpoch,
        },
      ],
    });
    await tester.tap(find.text('Chiamate'));
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
  });
}
