import 'package:flutter/material.dart';

abstract final class AppColors {
  static const ink = Color(0xFF17191E);
  static const inkSoft = Color(0xFF575D66);
  static const paper = Color(0xFFF3F2ED);
  static const surfaceAlt = Color(0xFFE9E7E0);
  static const hairline = Color(0xFFDCD8CD);
  static const teal = Color(0xFF0E7A68);
  static const tealSoft = Color(0xFFD9EFE9);
  static const amber = Color(0xFF9A5A00);
  static const amberSoft = Color(0xFFF3E6CE);
  static const danger = Color(0xFFB3261E);
  static const darkPaper = Color(0xFF101216);
  static const darkSurface = Color(0xFF171A1F);
  static const darkAlt = Color(0xFF1F2329);
  static const darkLine = Color(0xFF2A2F37);
  static const darkTeal = Color(0xFF35B597);
  static const darkAmber = Color(0xFFE8A33D);
}

class AppTheme {
  static ThemeData light() => _build(
    brightness: Brightness.light,
    paper: AppColors.paper,
    surface: Colors.white,
    ink: AppColors.ink,
    softInk: AppColors.inkSoft,
    line: AppColors.hairline,
    teal: AppColors.teal,
    tealSoft: AppColors.tealSoft,
    amber: AppColors.amber,
    amberSoft: AppColors.amberSoft,
  );

  static ThemeData dark() => _build(
    brightness: Brightness.dark,
    paper: AppColors.darkPaper,
    surface: AppColors.darkSurface,
    ink: const Color(0xFFE9EAEC),
    softInk: const Color(0xFFA8AEB8),
    line: AppColors.darkLine,
    teal: AppColors.darkTeal,
    tealSoft: const Color(0xFF12312B),
    amber: AppColors.darkAmber,
    amberSoft: const Color(0xFF3A2D12),
  );

  static ThemeData _build({
    required Brightness brightness,
    required Color paper,
    required Color surface,
    required Color ink,
    required Color softInk,
    required Color line,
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
    final base = ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      scaffoldBackgroundColor: paper,
      fontFamily: 'Sora',
      textTheme: ThemeData(brightness: brightness).textTheme
          .apply(bodyColor: ink, displayColor: ink, fontFamily: 'Sora'),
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
          fontWeight: FontWeight.w600,
        ),
      ),
      cardTheme: CardThemeData(
        color: surface,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          side: BorderSide(color: line),
          borderRadius: BorderRadius.circular(18),
        ),
      ),
      dividerTheme: DividerThemeData(color: line, thickness: 1, space: 1),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: surface,
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: line),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: line),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: teal, width: 1.5),
        ),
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
          teal: Color.lerp(teal, other.teal, t)!,
          tealSoft: Color.lerp(tealSoft, other.tealSoft, t)!,
          amber: Color.lerp(amber, other.amber, t)!,
          amberSoft: Color.lerp(amberSoft, other.amberSoft, t)!,
        );
}
