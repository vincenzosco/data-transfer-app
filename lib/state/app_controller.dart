import 'dart:async';

import 'package:flutter/foundation.dart';

import '../platform/app_bridge.dart';
import 'app_state.dart';

class AppController extends ChangeNotifier {
  AppController({AppGateway? gateway}) : _gateway = gateway ?? AppBridge();

  final AppGateway _gateway;
  AppState _state = const AppState();
  StreamSubscription<Map<Object?, Object?>>? _subscription;
  String? _error;
  bool _started = false;

  AppState get state => _state;
  String? get error => _error;

  Future<void> start() async {
    if (_started) return;
    _started = true;
    _subscription = _gateway.states.listen(
      (snapshot) => _setState(AppState.fromMap(snapshot)),
      onError: (Object error) => _setError(error.toString()),
    );
    await refresh();
  }

  Future<void> refresh() async {
    try {
      _setState(AppState.fromMap(await _gateway.getState()));
    } catch (error) {
      _setError(error.toString());
    }
  }

  Future<void> action(String method, [Map<String, Object?>? arguments]) async {
    _error = null;
    notifyListeners();
    try {
      await _gateway.invoke(method, arguments);
      await refresh();
    } catch (error) {
      _setError(_friendlyError(error));
    }
  }

  Future<T?> value<T>(String method, [Map<String, Object?>? arguments]) async {
    _error = null;
    notifyListeners();
    try {
      final result = await _gateway.invoke(method, arguments);
      await refresh();
      return result is T ? result : null;
    } catch (error) {
      _setError(_friendlyError(error));
      return null;
    }
  }

  void _setState(AppState state) {
    _state = state;
    notifyListeners();
  }

  void _setError(String error) {
    _error = error;
    notifyListeners();
  }

  String _friendlyError(Object error) {
    final message = error.toString();
    return message
        .replaceFirst(RegExp(r'^PlatformException\([^,]+, '), '')
        .replaceAll(')', '');
  }

  @override
  void dispose() {
    _subscription?.cancel();
    super.dispose();
  }
}
