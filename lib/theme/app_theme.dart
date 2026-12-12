import 'package:flutter/material.dart';

abstract final class AppColors {
  static const ink = Color(0xFF19231F);
  static const inkSoft = Color(0xFF58645E);
  static const paper = Color(0xFFF4F6F2);
  static const surfaceAlt = Color(0xFFE9EEE9);
  static const hairline = Color(0xFFD8E0D9);
  static const teal = Color(0xFF176B5B);
  static const tealSoft = Color(0xFFDDEDE6);
  static const amber = Color(0xFF805300);
  static const amberSoft = Color(0xFFF2E9D6);
  static const danger = Color(0xFFB3261E);
  static const darkPaper = Color(0xFF101714);
  static const darkSurface = Color(0xFF18211D);
  static const darkAlt = Color(0xFF202B26);
  static const darkLine = Color(0xFF34443B);
  static const darkTeal = Color(0xFF61BE9E);
  static const darkAmber = Color(0xFFF0BB5E);
}

class AppTheme {
  static ThemeData light() => _build(
    brightness: Brightness.light,
    paper: AppColors.paper,
    surface: Colors.white,
    ink: AppColors.ink,
    softInk: AppColors.inkSoft,
    line: AppColors.hairline,
    surfaceAlt: AppColors.surfaceAlt,
    teal: AppColors.teal,
    tealSoft: AppColors.tealSoft,
    amber: AppColors.amber,
    amberSoft: AppColors.amberSoft,
  );

  static ThemeData dark() => _build(
    brightness: Brightness.dark,
    paper: AppColors.darkPaper,
    surface: AppColors.darkSurface,
    ink: const Color(0xFFE8EEE9),
    softInk: const Color(0xFFADB9B1),
    line: AppColors.darkLine,
    surfaceAlt: AppColors.darkAlt,
    teal: AppColors.darkTeal,
    tealSoft: const Color(0xFF1B352B),
    amber: AppColors.darkAmber,
    amberSoft: const Color(0xFF3A301B),
  );

  static ThemeData _build({
    required Brightness brightness,
    required Color paper,
    required Color surface,
    required Color ink,
    required Color softInk,
    required Color line,
    required Color surfaceAlt,
    required Color teal,
    required Color tealSoft,
    required Color amber,
    required Color amberSoft,
  }) {
    final scheme = ColorScheme.fromSeed(
      seedColor: teal,
      brightness: brightness,
      primary: teal,
      onPrimary: brightness == Brightness.light
          ? Colors.white
          : const Color(0xFF07110E),
      secondary: amber,
      surface: surface,
      onSurface: ink,
      error: brightness == Brightness.light
          ? AppColors.danger
          : const Color(0xFFFF8A80),
    );
    final textTheme = ThemeData(brightness: brightness).textTheme
        .apply(bodyColor: ink, displayColor: ink, fontFamily: 'Sora')
        .copyWith(
          headlineLarge: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 30,
            height: 1.16,
            fontWeight: FontWeight.w600,
          ),
          headlineMedium: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 26,
            height: 1.2,
            fontWeight: FontWeight.w600,
          ),
          headlineSmall: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 22,
            height: 1.25,
            fontWeight: FontWeight.w600,
          ),
          titleLarge: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 20,
            height: 1.3,
            fontWeight: FontWeight.w600,
          ),
          titleMedium: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 16,
            height: 1.35,
            fontWeight: FontWeight.w600,
          ),
          titleSmall: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 14,
            height: 1.4,
            fontWeight: FontWeight.w600,
          ),
          bodyLarge: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 16,
            height: 1.5,
          ),
          bodyMedium: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 14,
            height: 1.45,
          ),
          bodySmall: TextStyle(
            color: softInk,
            fontFamily: 'Sora',
            fontSize: 12,
            height: 1.45,
          ),
          labelLarge: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 14,
            height: 1.3,
            fontWeight: FontWeight.w600,
          ),
          labelMedium: TextStyle(
            color: ink,
            fontFamily: 'Sora',
            fontSize: 12,
            height: 1.35,
            fontWeight: FontWeight.w500,
          ),
          labelSmall: TextStyle(
            color: softInk,
            fontFamily: 'Sora',
            fontSize: 11,
            height: 1.35,
            fontWeight: FontWeight.w500,
          ),
        );
    const controlShape = RoundedRectangleBorder(
      borderRadius: BorderRadius.all(Radius.circular(12)),
    );
    final base = ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      scaffoldBackgroundColor: paper,
      fontFamily: 'Sora',
      textTheme: textTheme,
      visualDensity: VisualDensity.standard,
      appBarTheme: AppBarTheme(
        backgroundColor: paper,
        foregroundColor: ink,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        centerTitle: false,
        titleTextStyle: TextStyle(
          color: ink,
          fontFamily: 'Sora',
          fontSize: 18,
          height: 1.3,
          fontWeight: FontWeight.w600,
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: const Size(48, 48),
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
          shape: controlShape,
          textStyle: textTheme.labelLarge,
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          minimumSize: const Size(48, 48),
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
          shape: controlShape,
          side: BorderSide(color: line),
          textStyle: textTheme.labelLarge,
        ),
      ),
      cardTheme: CardThemeData(
        color: surface,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          side: BorderSide(color: line),
          borderRadius: BorderRadius.circular(16),
        ),
      ),
      dividerTheme: DividerThemeData(color: line, thickness: 1, space: 1),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: surface,
        contentPadding: const EdgeInsets.symmetric(
          horizontal: 16,
          vertical: 16,
        ),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12),
          borderSide: BorderSide(color: line),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12),
          borderSide: BorderSide(color: line),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12),
          borderSide: BorderSide(color: teal, width: 1.5),
        ),
      ),
      tabBarTheme: TabBarThemeData(
        labelColor: teal,
        unselectedLabelColor: softInk,
        labelStyle: textTheme.labelLarge,
        unselectedLabelStyle: textTheme.labelLarge,
        indicatorSize: TabBarIndicatorSize.tab,
        dividerColor: line,
      ),
      snackBarTheme: SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        backgroundColor: ink,
        contentTextStyle: TextStyle(color: paper, fontFamily: 'Sora'),
      ),
    );
    return base.copyWith(
      extensions: <ThemeExtension<dynamic>>[
        AppPalette(
          paper: paper,
          surface: surface,
          ink: ink,
          softInk: softInk,
          line: line,
          surfaceAlt: surfaceAlt,
          teal: teal,
          tealSoft: tealSoft,
          amber: amber,
          amberSoft: amberSoft,
        ),
      ],
    );
  }
}

class AppPalette extends ThemeExtension<AppPalette> {
  const AppPalette({
    required this.paper,
    required this.surface,
    required this.ink,
    required this.softInk,
    required this.line,
    required this.surfaceAlt,
    required this.teal,
    required this.tealSoft,
    required this.amber,
    required this.amberSoft,
  });

  final Color paper;
  final Color surface;
  final Color ink;
  final Color softInk;
  final Color line;
  final Color surfaceAlt;
  final Color teal;
  final Color tealSoft;
  final Color amber;
  final Color amberSoft;

  static AppPalette of(BuildContext context) =>
      Theme.of(context).extension<AppPalette>()!;

  @override
  AppPalette copyWith({
    Color? paper,
    Color? surface,
    Color? ink,
    Color? softInk,
    Color? line,
    Color? surfaceAlt,
    Color? teal,
    Color? tealSoft,
    Color? amber,
    Color? amberSoft,
  }) => AppPalette(
    paper: paper ?? this.paper,
    surface: surface ?? this.surface,
    ink: ink ?? this.ink,
    softInk: softInk ?? this.softInk,
    line: line ?? this.line,
    surfaceAlt: surfaceAlt ?? this.surfaceAlt,
    teal: teal ?? this.teal,
    tealSoft: tealSoft ?? this.tealSoft,
    amber: amber ?? this.amber,
    amberSoft: amberSoft ?? this.amberSoft,
  );

  @override
  AppPalette lerp(covariant AppPalette? other, double t) => other == null
      ? this
      : AppPalette(
          paper: Color.lerp(paper, other.paper, t)!,
          surface: Color.lerp(surface, other.surface, t)!,
          ink: Color.lerp(ink, other.ink, t)!,
          softInk: Color.lerp(softInk, other.softInk, t)!,
          line: Color.lerp(line, other.line, t)!,
          surfaceAlt: Color.lerp(surfaceAlt, other.surfaceAlt, t)!,
          teal: Color.lerp(teal, other.teal, t)!,
          tealSoft: Color.lerp(tealSoft, other.tealSoft, t)!,
          amber: Color.lerp(amber, other.amber, t)!,
          amberSoft: Color.lerp(amberSoft, other.amberSoft, t)!,
        );
}
