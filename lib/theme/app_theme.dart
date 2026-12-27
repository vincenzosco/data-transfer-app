import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

abstract final class AppFonts {
  static const sans = 'Atkinson Hyperlegible Next';
  static const mono = 'Atkinson Hyperlegible Mono';
}

abstract final class AppRadii {
  static const thumb = 8.0;
  static const control = 10.0;
  static const panel = 14.0;
  static const dialog = 16.0;
}

abstract final class AppColors {
  // Light: quiet neutral paper, ink, one deep blue accent.
  static const paper = Color(0xFFF4F4F2);
  static const surface = Color(0xFFFFFFFF);
  static const surfaceAlt = Color(0xFFE9EAE6);
  static const ink = Color(0xFF1C1F21);
  static const softInk = Color(0xFF565D62);
  static const line = Color(0xFFDCDDD8);

  static const accent = Color(0xFF1D4E80);
  static const accentSoft = Color(0xFFE3ECF5);
  static const onAccent = Color(0xFFFFFFFF);

  static const attentionSoft = Color(0xFFF7EFD9);
  static const attentionInk = Color(0xFF6B4E12);
  static const danger = Color(0xFFB3261E);
  static const dangerSoft = Color(0xFFF9E3E0);
  static const onDangerSoft = Color(0xFF5B1510);

  // Dark: graphite workbench with a pale blue accent.
  static const darkPaper = Color(0xFF101214);
  static const darkSurface = Color(0xFF191C1F);
  static const darkSurfaceAlt = Color(0xFF24282C);
  static const darkInk = Color(0xFFECEEEF);
  static const darkSoftInk = Color(0xFFA7ADB3);
  static const darkLine = Color(0xFF30353A);

  static const darkAccent = Color(0xFF89B2DE);
  static const darkAccentSoft = Color(0xFF1C2C3D);
  static const darkOnAccent = Color(0xFF0A1B2D);

  static const darkAttentionSoft = Color(0xFF342D1D);
  static const darkAttentionInk = Color(0xFFE8CE95);
  static const darkDanger = Color(0xFFFF8A80);
  static const darkDangerSoft = Color(0xFF44211E);
  static const darkOnDangerSoft = Color(0xFFFFDAD6);
}

class AppTheme {
  static ThemeData light() => _build(
    brightness: Brightness.light,
    palette: const AppPalette(
      paper: AppColors.paper,
      surface: AppColors.surface,
      surfaceAlt: AppColors.surfaceAlt,
      ink: AppColors.ink,
      softInk: AppColors.softInk,
      line: AppColors.line,
      accent: AppColors.accent,
      accentSoft: AppColors.accentSoft,
      onAccent: AppColors.onAccent,
      attentionSoft: AppColors.attentionSoft,
      attentionInk: AppColors.attentionInk,
      danger: AppColors.danger,
      dangerSoft: AppColors.dangerSoft,
      onDangerSoft: AppColors.onDangerSoft,
    ),
    statusBarIcons: Brightness.dark,
  );

  static ThemeData dark() => _build(
    brightness: Brightness.dark,
    palette: const AppPalette(
      paper: AppColors.darkPaper,
      surface: AppColors.darkSurface,
      surfaceAlt: AppColors.darkSurfaceAlt,
      ink: AppColors.darkInk,
      softInk: AppColors.darkSoftInk,
      line: AppColors.darkLine,
      accent: AppColors.darkAccent,
      accentSoft: AppColors.darkAccentSoft,
      onAccent: AppColors.darkOnAccent,
      attentionSoft: AppColors.darkAttentionSoft,
      attentionInk: AppColors.darkAttentionInk,
      danger: AppColors.darkDanger,
      dangerSoft: AppColors.darkDangerSoft,
      onDangerSoft: AppColors.darkOnDangerSoft,
    ),
    statusBarIcons: Brightness.light,
  );

  static ThemeData _build({
    required Brightness brightness,
    required AppPalette palette,
    required Brightness statusBarIcons,
  }) {
    final isDark = brightness == Brightness.dark;
    final ink = palette.ink;
    final softInk = palette.softInk;
    final line = palette.line;
    final surface = palette.surface;
    final scheme =
        ColorScheme.fromSeed(
          seedColor: palette.accent,
          brightness: brightness,
        ).copyWith(
          primary: palette.accent,
          onPrimary: palette.onAccent,
          primaryContainer: palette.accentSoft,
          onPrimaryContainer: ink,
          secondary: palette.accent,
          onSecondary: palette.onAccent,
          secondaryContainer: palette.accentSoft,
          onSecondaryContainer: ink,
          tertiary: palette.attentionInk,
          onTertiary: palette.attentionSoft,
          tertiaryContainer: palette.attentionSoft,
          onTertiaryContainer: ink,
          error: palette.danger,
          onError: isDark ? const Color(0xFF3B0907) : Colors.white,
          errorContainer: palette.dangerSoft,
          onErrorContainer: palette.onDangerSoft,
          surface: surface,
          onSurface: ink,
          onSurfaceVariant: softInk,
          outline: line,
          outlineVariant: line,
          surfaceTint: Colors.transparent,
          surfaceContainerLowest: surface,
          surfaceContainerLow: surface,
          surfaceContainer: surface,
          surfaceContainerHigh: surface,
          surfaceContainerHighest: palette.surfaceAlt,
          inverseSurface: ink,
          onInverseSurface: palette.paper,
        );

    TextStyle style({
      required double size,
      required FontWeight weight,
      double height = 1.35,
      double letterSpacing = 0,
      Color? color,
    }) => TextStyle(
      fontFamily: AppFonts.sans,
      fontSize: size,
      fontWeight: weight,
      height: height,
      letterSpacing: letterSpacing,
      color: color ?? ink,
    );

    final textTheme = TextTheme(
      displayLarge: style(
        size: 44,
        weight: FontWeight.w600,
        height: 1.08,
        letterSpacing: -0.6,
      ),
      displayMedium: style(
        size: 36,
        weight: FontWeight.w600,
        height: 1.12,
        letterSpacing: -0.4,
      ),
      displaySmall: style(
        size: 30,
        weight: FontWeight.w600,
        height: 1.18,
        letterSpacing: -0.2,
      ),
      headlineLarge: style(
        size: 25,
        weight: FontWeight.w600,
        height: 1.22,
        letterSpacing: -0.2,
      ),
      headlineMedium: style(
        size: 22,
        weight: FontWeight.w600,
        height: 1.26,
        letterSpacing: -0.2,
      ),
      headlineSmall: style(
        size: 19,
        weight: FontWeight.w600,
        height: 1.3,
      ),
      titleLarge: style(size: 18, weight: FontWeight.w600, height: 1.35),
      titleMedium: style(size: 16, weight: FontWeight.w600, height: 1.35),
      titleSmall: style(size: 14.5, weight: FontWeight.w500, height: 1.4),
      bodyLarge: style(size: 16, weight: FontWeight.w400, height: 1.5),
      bodyMedium: style(size: 15, weight: FontWeight.w400, height: 1.45),
      bodySmall: style(
        size: 13,
        weight: FontWeight.w400,
        height: 1.4,
        color: softInk,
      ),
      labelLarge: style(size: 15, weight: FontWeight.w500, height: 1.25),
      labelMedium: style(
        size: 13,
        weight: FontWeight.w500,
        height: 1.3,
        color: softInk,
      ),
      labelSmall: style(
        size: 12,
        weight: FontWeight.w400,
        height: 1.35,
        color: softInk,
      ),
    );

    final controlShape = RoundedRectangleBorder(
      borderRadius: BorderRadius.circular(AppRadii.control),
    );
    final panelShape = RoundedRectangleBorder(
      side: BorderSide(color: line),
      borderRadius: BorderRadius.circular(AppRadii.panel),
    );
    final buttonText = textTheme.labelLarge!;

    final base = ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      scaffoldBackgroundColor: palette.paper,
      canvasColor: palette.paper,
      fontFamily: AppFonts.sans,
      textTheme: textTheme,
      primaryTextTheme: textTheme,
      splashFactory: InkSparkle.splashFactory,
      visualDensity: VisualDensity.standard,
      materialTapTargetSize: MaterialTapTargetSize.padded,
      iconTheme: IconThemeData(color: ink, size: 22),
      appBarTheme: AppBarTheme(
        backgroundColor: palette.paper,
        foregroundColor: ink,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        scrolledUnderElevation: 0,
        centerTitle: false,
        titleTextStyle: style(size: 18, weight: FontWeight.w600, height: 1.3),
        systemOverlayStyle: SystemUiOverlayStyle(
          statusBarColor: Colors.transparent,
          statusBarIconBrightness: statusBarIcons,
          statusBarBrightness: brightness,
          systemNavigationBarColor: palette.paper,
          systemNavigationBarDividerColor: palette.paper,
          systemNavigationBarIconBrightness: statusBarIcons,
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: const Size(48, 52),
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
          backgroundColor: palette.accent,
          foregroundColor: palette.onAccent,
          disabledBackgroundColor: palette.surfaceAlt,
          disabledForegroundColor: softInk,
          elevation: 0,
          shape: controlShape,
          textStyle: buttonText,
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          minimumSize: const Size(48, 52),
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
          foregroundColor: ink,
          backgroundColor: surface,
          side: BorderSide(color: line),
          shape: controlShape,
          textStyle: buttonText,
        ),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(
          minimumSize: const Size(48, 48),
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
          foregroundColor: palette.accent,
          shape: controlShape,
          textStyle: buttonText,
        ),
      ),
      cardTheme: CardThemeData(
        color: surface,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: panelShape,
      ),
      dividerTheme: DividerThemeData(color: line, thickness: 1, space: 1),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: surface,
        contentPadding: const EdgeInsets.symmetric(
          horizontal: 16,
          vertical: 16,
        ),
        hintStyle: textTheme.bodyMedium?.copyWith(color: softInk),
        labelStyle: textTheme.bodyMedium?.copyWith(color: softInk),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(AppRadii.control),
          borderSide: BorderSide(color: line),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(AppRadii.control),
          borderSide: BorderSide(color: line),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(AppRadii.control),
          borderSide: BorderSide(color: palette.accent, width: 1.6),
        ),
      ),
      checkboxTheme: CheckboxThemeData(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(5)),
        side: BorderSide(color: softInk, width: 1.5),
        fillColor: WidgetStateProperty.resolveWith(
          (states) => states.contains(WidgetState.selected)
              ? palette.accent
              : Colors.transparent,
        ),
        checkColor: WidgetStatePropertyAll(palette.onAccent),
      ),
      chipTheme: ChipThemeData(
        backgroundColor: surface,
        selectedColor: palette.accentSoft,
        disabledColor: palette.surfaceAlt,
        checkmarkColor: palette.accent,
        showCheckmark: false,
        side: BorderSide(color: line),
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(AppRadii.control),
        ),
        padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 6),
        labelStyle: textTheme.labelLarge?.copyWith(
          fontSize: 13.5,
          fontWeight: FontWeight.w400,
        ),
        secondaryLabelStyle: textTheme.labelLarge?.copyWith(
          fontSize: 13.5,
          fontWeight: FontWeight.w500,
          color: palette.accent,
        ),
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        pressElevation: 0,
      ),
      tabBarTheme: TabBarThemeData(
        labelColor: palette.accent,
        unselectedLabelColor: softInk,
        labelStyle: textTheme.titleSmall?.copyWith(fontWeight: FontWeight.w600),
        unselectedLabelStyle: textTheme.titleSmall,
        indicatorSize: TabBarIndicatorSize.tab,
        indicatorColor: palette.accent,
        dividerColor: line,
        overlayColor: WidgetStatePropertyAll(
          palette.accent.withValues(alpha: 0.08),
        ),
      ),
      dialogTheme: DialogThemeData(
        backgroundColor: surface,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        shape: RoundedRectangleBorder(
          side: BorderSide(color: line),
          borderRadius: BorderRadius.circular(AppRadii.dialog),
        ),
        titleTextStyle: textTheme.titleLarge,
        contentTextStyle: textTheme.bodyMedium?.copyWith(color: softInk),
      ),
      popupMenuTheme: PopupMenuThemeData(
        color: surface,
        surfaceTintColor: Colors.transparent,
        elevation: 2,
        shadowColor: ink.withValues(alpha: 0.18),
        shape: RoundedRectangleBorder(
          side: BorderSide(color: line),
          borderRadius: BorderRadius.circular(AppRadii.control),
        ),
        textStyle: textTheme.bodyMedium,
        labelTextStyle: WidgetStatePropertyAll(textTheme.bodyMedium),
      ),
      progressIndicatorTheme: ProgressIndicatorThemeData(
        color: palette.accent,
        linearTrackColor: palette.surfaceAlt,
        circularTrackColor: palette.surfaceAlt,
      ),
      snackBarTheme: SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        backgroundColor: ink,
        contentTextStyle: textTheme.bodyMedium?.copyWith(color: palette.paper),
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(AppRadii.control),
        ),
      ),
      listTileTheme: ListTileThemeData(
        iconColor: softInk,
        textColor: ink,
        titleTextStyle: textTheme.titleSmall,
        subtitleTextStyle: textTheme.bodySmall,
        minVerticalPadding: 10,
        contentPadding: const EdgeInsets.symmetric(horizontal: 0, vertical: 4),
      ),
      tooltipTheme: TooltipThemeData(
        decoration: BoxDecoration(
          color: ink,
          borderRadius: BorderRadius.circular(6),
        ),
        textStyle: textTheme.bodySmall?.copyWith(color: palette.paper),
      ),
      textSelectionTheme: TextSelectionThemeData(
        cursorColor: palette.accent,
        selectionColor: palette.accent.withValues(alpha: 0.22),
        selectionHandleColor: palette.accent,
      ),
    );
    return base.copyWith(extensions: <ThemeExtension<dynamic>>[palette]);
  }
}

class AppPalette extends ThemeExtension<AppPalette> {
  const AppPalette({
    required this.paper,
    required this.surface,
    required this.surfaceAlt,
    required this.ink,
    required this.softInk,
    required this.line,
    required this.accent,
    required this.accentSoft,
    required this.onAccent,
    required this.attentionSoft,
    required this.attentionInk,
    required this.danger,
    required this.dangerSoft,
    required this.onDangerSoft,
  });

  final Color paper;
  final Color surface;
  final Color surfaceAlt;
  final Color ink;
  final Color softInk;
  final Color line;
  final Color accent;
  final Color accentSoft;
  final Color onAccent;
  final Color attentionSoft;
  final Color attentionInk;
  final Color danger;
  final Color dangerSoft;
  final Color onDangerSoft;

  static AppPalette of(BuildContext context) =>
      Theme.of(context).extension<AppPalette>()!;

  @override
  AppPalette copyWith({
    Color? paper,
    Color? surface,
    Color? surfaceAlt,
    Color? ink,
    Color? softInk,
    Color? line,
    Color? accent,
    Color? accentSoft,
    Color? onAccent,
    Color? attentionSoft,
    Color? attentionInk,
    Color? danger,
    Color? dangerSoft,
    Color? onDangerSoft,
  }) => AppPalette(
    paper: paper ?? this.paper,
    surface: surface ?? this.surface,
    surfaceAlt: surfaceAlt ?? this.surfaceAlt,
    ink: ink ?? this.ink,
    softInk: softInk ?? this.softInk,
    line: line ?? this.line,
    accent: accent ?? this.accent,
    accentSoft: accentSoft ?? this.accentSoft,
    onAccent: onAccent ?? this.onAccent,
    attentionSoft: attentionSoft ?? this.attentionSoft,
    attentionInk: attentionInk ?? this.attentionInk,
    danger: danger ?? this.danger,
    dangerSoft: dangerSoft ?? this.dangerSoft,
    onDangerSoft: onDangerSoft ?? this.onDangerSoft,
  );

  @override
  AppPalette lerp(covariant AppPalette? other, double t) => other == null
      ? this
      : AppPalette(
          paper: Color.lerp(paper, other.paper, t)!,
          surface: Color.lerp(surface, other.surface, t)!,
          surfaceAlt: Color.lerp(surfaceAlt, other.surfaceAlt, t)!,
          ink: Color.lerp(ink, other.ink, t)!,
          softInk: Color.lerp(softInk, other.softInk, t)!,
          line: Color.lerp(line, other.line, t)!,
          accent: Color.lerp(accent, other.accent, t)!,
          accentSoft: Color.lerp(accentSoft, other.accentSoft, t)!,
          onAccent: Color.lerp(onAccent, other.onAccent, t)!,
          attentionSoft: Color.lerp(
            attentionSoft,
            other.attentionSoft,
            t,
          )!,
          attentionInk: Color.lerp(attentionInk, other.attentionInk, t)!,
          danger: Color.lerp(danger, other.danger, t)!,
          dangerSoft: Color.lerp(dangerSoft, other.dangerSoft, t)!,
          onDangerSoft: Color.lerp(onDangerSoft, other.onDangerSoft, t)!,
        );
}

/// Tabular sans style for counts, sizes, percentages, dates and timers.
TextStyle metricText(
  BuildContext context, {
  double size = 13,
  FontWeight weight = FontWeight.w400,
  Color? color,
  double height = 1.3,
}) => TextStyle(
  fontFamily: AppFonts.sans,
  fontSize: size,
  fontWeight: weight,
  height: height,
  color: color ?? AppPalette.of(context).ink,
  fontFeatures: const [FontFeature.tabularFigures()],
);

/// Monospaced style reserved for the pairing code and its entry field.
TextStyle monoText(
  BuildContext context, {
  double size = 16,
  FontWeight weight = FontWeight.w500,
  Color? color,
  double letterSpacing = 0,
  double height = 1.2,
}) => TextStyle(
  fontFamily: AppFonts.mono,
  fontSize: size,
  fontWeight: weight,
  height: height,
  letterSpacing: letterSpacing,
  color: color ?? AppPalette.of(context).ink,
  fontFeatures: const [FontFeature.tabularFigures()],
);

/// Quiet sentence-case section label.
TextStyle sectionLabelStyle(BuildContext context, {Color? color}) =>
    TextStyle(
      fontFamily: AppFonts.sans,
      fontSize: 13,
      fontWeight: FontWeight.w500,
      height: 1.3,
      color: color ?? AppPalette.of(context).softInk,
    );
