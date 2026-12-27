import 'package:flutter/material.dart';

import 'l10n/strings.dart';
import 'screens/app_screens.dart';
import 'state/app_controller.dart';
import 'state/app_state.dart';
import 'theme/app_theme.dart';

void main() => runApp(CopiaDatiApp(controller: AppController()));

class CopiaDatiApp extends StatefulWidget {
  const CopiaDatiApp({required this.controller, super.key});

  final AppController controller;

  @override
  State<CopiaDatiApp> createState() => _CopiaDatiAppState();
}

class _CopiaDatiAppState extends State<CopiaDatiApp> {
  @override
  void initState() {
    super.initState();
    widget.controller.start();
  }

  @override
  void dispose() {
    widget.controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => AnimatedBuilder(
    animation: widget.controller,
    builder: (context, _) {
      final state = widget.controller.state;
      final strings = AppStrings(state.language);
      return MaterialApp(
        title: strings.name,
        debugShowCheckedModeBanner: false,
        theme: AppTheme.light(),
        darkTheme: AppTheme.dark(),
        themeMode: ThemeMode.system,
        home: PopScope(
          canPop: state.screen == AppScreen.home,
          onPopInvokedWithResult: (didPop, _) {
            if (!didPop) widget.controller.action('goHome');
          },
          child: AppRouter(
            controller: widget.controller,
            state: state,
            strings: strings,
          ),
        ),
      );
    },
  );
}

class AppRouter extends StatelessWidget {
  const AppRouter({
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
    if (controller.error != null) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (context.mounted) {
          ScaffoldMessenger.of(context)
            ..hideCurrentSnackBar()
            ..showSnackBar(SnackBar(content: Text(controller.error!)));
        }
      });
    }
    return switch (state.screen) {
      AppScreen.home => HomeScreen(
        controller: controller,
        state: state,
        strings: strings,
      ),
      AppScreen.connectSend => ConnectScreen(
        controller: controller,
        state: state,
        strings: strings,
        receiving: false,
      ),
      AppScreen.connectReceive => ConnectScreen(
        controller: controller,
        state: state,
        strings: strings,
        receiving: true,
      ),
      AppScreen.selectContent => ContentScreen(
        controller: controller,
        state: state,
        strings: strings,
      ),
      AppScreen.transfer => TransferScreen(
        controller: controller,
        state: state,
        strings: strings,
      ),
      AppScreen.usbConnect => UsbConnectScreen(
        controller: controller,
        state: state,
        strings: strings,
      ),
      AppScreen.usbSelect => ContentScreen(
        controller: controller,
        state: state,
        strings: strings,
        usb: true,
      ),
      AppScreen.received => ReceivedScreen(
        controller: controller,
        state: state,
        strings: strings,
      ),
    };
  }
}
