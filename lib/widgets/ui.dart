import 'package:flutter/material.dart';

import '../theme/app_theme.dart';

/// Flat surface panel: one hairline border, no shadow.
class SurfacePanel extends StatelessWidget {
  const SurfacePanel({
    super.key,
    required this.child,
    this.padding = EdgeInsets.zero,
    this.color,
  });

  final Widget child;
  final EdgeInsetsGeometry padding;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    return Material(
      color: color ?? palette.surface,
      shape: RoundedRectangleBorder(
        side: BorderSide(color: palette.line),
        borderRadius: BorderRadius.circular(AppRadii.panel),
      ),
      clipBehavior: Clip.antiAlias,
      child: padding == EdgeInsets.zero
          ? child
          : Padding(padding: padding, child: child),
    );
  }
}

class EndpointField extends StatelessWidget {
  const EndpointField({
    super.key,
    required this.label,
    required this.title,
    this.detail,
    this.alignEnd = false,
  });

  final String label;
  final String title;
  final String? detail;
  final bool alignEnd;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final palette = AppPalette.of(context);
    final align = alignEnd ? TextAlign.end : TextAlign.start;
    return Column(
      crossAxisAlignment: alignEnd
          ? CrossAxisAlignment.end
          : CrossAxisAlignment.start,
      children: [
        Text(
          label,
          textAlign: align,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: sectionLabelStyle(
            context,
          ).copyWith(fontSize: 12.5, fontWeight: FontWeight.w400),
        ),
        const SizedBox(height: 3),
        Text(
          title,
          textAlign: align,
          maxLines: 2,
          overflow: TextOverflow.ellipsis,
          style: theme.textTheme.titleMedium?.copyWith(
            fontWeight: FontWeight.w600,
          ),
        ),
        if (detail != null && detail!.isNotEmpty) ...[
          const SizedBox(height: 2),
          Text(
            detail!,
            textAlign: align,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: metricText(
              context,
              size: 12.5,
              color: palette.softInk,
            ),
          ),
        ],
      ],
    );
  }
}

/// The two phones named side by side. When [progress] is set, a single thin
/// line underneath fills from sender to receiver.
class RouteEndpoints extends StatelessWidget {
  const RouteEndpoints({
    super.key,
    required this.leftLabel,
    required this.leftTitle,
    this.leftDetail,
    required this.rightLabel,
    required this.rightTitle,
    this.rightDetail,
    this.progress,
    this.trackLabel,
  });

  final String leftLabel;
  final String leftTitle;
  final String? leftDetail;
  final String rightLabel;
  final String rightTitle;
  final String? rightDetail;
  final double? progress;
  final String? trackLabel;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Expanded(
              child: EndpointField(
                label: leftLabel,
                title: leftTitle,
                detail: leftDetail,
              ),
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(10, 16, 10, 0),
              child: Icon(
                Icons.arrow_forward_rounded,
                size: 18,
                color: palette.softInk,
              ),
            ),
            Expanded(
              child: EndpointField(
                label: rightLabel,
                title: rightTitle,
                detail: rightDetail,
                alignEnd: true,
              ),
            ),
          ],
        ),
        if (progress != null) ...[
          const SizedBox(height: 14),
          _RouteProgress(progress: progress!, semanticLabel: trackLabel),
        ],
      ],
    );
  }
}

class _RouteProgress extends StatelessWidget {
  const _RouteProgress({required this.progress, this.semanticLabel});

  final double progress;
  final String? semanticLabel;

  @override
  Widget build(BuildContext context) {
    final palette = AppPalette.of(context);
    final reduceMotion = MediaQuery.disableAnimationsOf(context);
    final target = progress.isFinite ? progress.clamp(0.0, 1.0) : 0.0;
    return Semantics(
      label: semanticLabel,
      value: '${(target * 100).round()}%',
      child: ExcludeSemantics(
        child: TweenAnimationBuilder<double>(
          tween: Tween<double>(begin: 0, end: target),
          duration: reduceMotion
              ? Duration.zero
              : const Duration(milliseconds: 300),
          curve: Curves.easeOutCubic,
          builder: (context, value, _) => ClipRRect(
            borderRadius: BorderRadius.circular(3),
            child: LinearProgressIndicator(
              value: value,
              minHeight: 6,
              backgroundColor: palette.surfaceAlt,
              color: palette.accent,
            ),
          ),
        ),
      ),
    );
  }
}

class SectionLabel extends StatelessWidget {
  const SectionLabel(this.text, {super.key, this.color});

  final String text;
  final Color? color;

  @override
  Widget build(BuildContext context) =>
      Text(text, style: sectionLabelStyle(context, color: color));
}

enum NoticeTone { attention, error, info }

class NoticeCard extends StatelessWidget {
  const NoticeCard({
    super.key,
    required this.icon,
    required this.title,
    required this.detail,
    this.tone = NoticeTone.info,
    this.actionLabel,
    this.onAction,
  });

  final IconData icon;
  final String title;
  final String detail;
  final NoticeTone tone;
  final String? actionLabel;
  final VoidCallback? onAction;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final palette = AppPalette.of(context);
    final (
      background,
      border,
      accent,
      titleColor,
      detailColor,
    ) = switch (tone) {
      NoticeTone.attention => (
        palette.attentionSoft,
        palette.attentionInk.withValues(alpha: 0.16),
        palette.attentionInk,
        palette.ink,
        palette.softInk,
      ),
      NoticeTone.error => (
        palette.dangerSoft,
        palette.danger.withValues(alpha: 0.2),
        palette.danger,
        palette.onDangerSoft,
        palette.onDangerSoft,
      ),
      NoticeTone.info => (
        palette.accentSoft,
        palette.accent.withValues(alpha: 0.14),
        palette.accent,
        palette.ink,
        palette.softInk,
      ),
    };
    final hasAction = actionLabel != null && onAction != null;
    return Container(
      padding: EdgeInsets.fromLTRB(14, 14, 14, hasAction ? 4 : 14),
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(AppRadii.panel),
        border: Border.all(color: border),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Padding(
            padding: const EdgeInsets.only(top: 1),
            child: Icon(icon, size: 20, color: accent),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: theme.textTheme.titleSmall?.copyWith(
                    color: titleColor,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                const SizedBox(height: 3),
                Text(
                  detail,
                  style: theme.textTheme.bodySmall?.copyWith(
                    color: detailColor,
                  ),
                ),
                if (hasAction)
                  Padding(
                    padding: const EdgeInsets.only(top: 2),
                    child: TextButton(
                      onPressed: onAction,
                      style: TextButton.styleFrom(
                        foregroundColor: tone == NoticeTone.error
                            ? palette.danger
                            : (tone == NoticeTone.attention
                                  ? palette.attentionInk
                                  : palette.accent),
                        padding: const EdgeInsets.symmetric(horizontal: 4),
                        minimumSize: const Size(48, 48),
                        tapTargetSize: MaterialTapTargetSize.padded,
                      ),
                      child: Text(actionLabel!),
                    ),
                  ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
