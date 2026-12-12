import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:copia_dati/main.dart';
import 'package:copia_dati/platform/app_bridge.dart';
import 'package:copia_dati/state/app_controller.dart';

class FakeGateway implements AppGateway {
  FakeGateway(this.snapshot);

  Map<Object?, Object?> snapshot;
  final List<(String, Map<String, Object?>?)> calls = [];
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
  ]) async {
    calls.add((method, arguments));
    return null;
  }

  Future<void> close() => _events.close();
}

void main() {
  testWidgets('home exposes the existing transfer flows', (tester) async {
    tester.view.physicalSize = const Size(400, 900);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    final gateway = FakeGateway(const {'screen': 'home', 'language': 'en'});
    await tester.pumpWidget(
      CopiaDatiApp(controller: AppController(gateway: gateway)),
    );
    await tester.pumpAndSettle();

    expect(find.text('Send data'), findsOneWidget);
    expect(find.text('Receive data'), findsOneWidget);
    expect(find.text('Connect by USB cable'), findsOneWidget);
    expect(find.text('Received log'), findsOneWidget);

    await tester.tap(find.text('Send data'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Receive data'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Connect by USB cable'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Received log'));
    await tester.pumpAndSettle();

    expect(gateway.calls.map((call) => call.$1), [
      'startSend',
      'startReceive',
      'openUsbMode',
      'openReceived',
    ]);
    await gateway.close();
  });

  testWidgets('home fits a narrow screen with larger text', (tester) async {
    tester.view.physicalSize = const Size(360, 800);
    tester.view.devicePixelRatio = 1;
    tester.platformDispatcher.textScaleFactorTestValue = 1.3;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);

    final gateway = FakeGateway(const {'screen': 'home', 'language': 'en'});
    await tester.pumpWidget(
      CopiaDatiApp(controller: AppController(gateway: gateway)),
    );
    await tester.pumpAndSettle();

    expect(find.text('Send data'), findsOneWidget);
    expect(tester.takeException(), isNull);
    await gateway.close();
  });

  testWidgets('home uses the dark theme without layout errors', (tester) async {
    tester.platformDispatcher.platformBrightnessTestValue = Brightness.dark;
    addTearDown(tester.platformDispatcher.clearPlatformBrightnessTestValue);

    final gateway = FakeGateway(const {'screen': 'home', 'language': 'en'});
    await tester.pumpWidget(
      CopiaDatiApp(controller: AppController(gateway: gateway)),
    );
    await tester.pumpAndSettle();

    expect(find.text('Send data'), findsOneWidget);
    expect(tester.takeException(), isNull);
    await gateway.close();
  });

  testWidgets('content screen presents a useful empty state', (tester) async {
    final gateway = FakeGateway(const {
      'screen': 'selectContent',
      'language': 'en',
      'currentScope': {'type': 'all'},
      'scopeItems': [],
    });
    await tester.pumpWidget(
      CopiaDatiApp(controller: AppController(gateway: gateway)),
    );
    await tester.pumpAndSettle();

    expect(find.text('Choose what to send'), findsOneWidget);
    expect(find.text('Nothing in this section yet.'), findsOneWidget);
    expect(find.text('Send selected'), findsOneWidget);
    await gateway.close();
  });

  testWidgets('transfer screen shows live byte progress', (tester) async {
    final gateway = FakeGateway(const {
      'screen': 'transfer',
      'language': 'en',
      'mode': 'send',
      'isSending': true,
      'transfer': {
        'status': 'running',
        'sentBytes': 250,
        'totalBytes': 1000,
        'itemName': 'holiday.jpg',
        'speedBps': 100,
      },
    });
    await tester.pumpWidget(
      CopiaDatiApp(controller: AppController(gateway: gateway)),
    );
    await tester.pumpAndSettle();

    expect(find.text('holiday.jpg'), findsOneWidget);
    expect(find.text('250 B transferred'), findsOneWidget);
    expect(find.text('1.0 kB'), findsOneWidget);
    expect(find.text('Stop transfer'), findsOneWidget);
    await gateway.close();
  });

  testWidgets('received log has explicit empty states', (tester) async {
    final gateway = FakeGateway(const {'screen': 'received', 'language': 'en'});
    await tester.pumpWidget(
      CopiaDatiApp(controller: AppController(gateway: gateway)),
    );
    await tester.pumpAndSettle();

    expect(find.text('No received messages'), findsOneWidget);
    await tester.tap(find.text('Calls'));
    await tester.pumpAndSettle();
    expect(find.text('No received calls'), findsOneWidget);
    await gateway.close();
  });
}
