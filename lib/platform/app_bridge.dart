import 'package:flutter/services.dart';

abstract interface class AppGateway {
  Stream<Map<Object?, Object?>> get states;
  Future<Map<Object?, Object?>> getState();
  Future<Object?> invoke(String method, [Map<String, Object?>? arguments]);
}

class AppBridge implements AppGateway {
  AppBridge({MethodChannel? methodChannel, EventChannel? eventChannel})
    : _methods =
          methodChannel ?? const MethodChannel('com.vincenzo.copiadati/app'),
      _events =
          eventChannel ?? const EventChannel('com.vincenzo.copiadati/state');

  final MethodChannel _methods;
  final EventChannel _events;

  @override
  Stream<Map<Object?, Object?>> get states => _events
      .receiveBroadcastStream()
      .where((value) => value is Map)
      .map((value) => Map<Object?, Object?>.from(value as Map));

  @override
  Future<Map<Object?, Object?>> getState() async {
    final value = await _methods.invokeMapMethod<Object?, Object?>('getState');
    return value ?? const <Object?, Object?>{};
  }

  @override
  Future<Object?> invoke(String method, [Map<String, Object?>? arguments]) =>
      _methods.invokeMethod<Object?>(method, arguments);
}
