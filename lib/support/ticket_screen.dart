import 'package:flutter/material.dart';

import '../data/support_api.dart';
import '../l10n/app_localizations.dart';
import '../theme/app_theme.dart';

/// Status shown for a report: resolved, answered, or still in review.
String ticketStatus(AppLocalizations t, SupportThread thread) {
  if (thread.resolved) return t.supportTicketResolved;
  if (thread.replies.isNotEmpty) return t.supportTicketAnswered;
  return t.supportTicketInReview;
}

/// One report in "Mis reportes": folio, date, status, and a mark when the
/// team answered since Soporte was last opened.
class TicketCard extends StatelessWidget {
  const TicketCard({
    super.key,
    required this.thread,
    required this.isNew,
    required this.onTap,
  });

  final SupportThread thread;
  final bool isNew;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context);
    final date = thread.createdAt;
    return Material(
      color: AppColors.surface,
      borderRadius: BorderRadius.circular(kRadius),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(kRadius),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
          child: Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      thread.folio,
                      style: const TextStyle(
                        fontSize: 15,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      [
                        if (date != null) t.supportTicketDate(date),
                        ticketStatus(t, thread),
                      ].join(' · '),
                      style: const TextStyle(
                        color: AppColors.textSecondary,
                        fontSize: 13,
                      ),
                    ),
                  ],
                ),
              ),
              if (isNew) _NewMark(label: t.supportTicketNewReply),
              const SizedBox(width: 6),
              const Icon(
                Icons.chevron_right_rounded,
                color: AppColors.textMuted,
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _NewMark extends StatelessWidget {
  const _NewMark({required this.label});

  final String label;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
    decoration: BoxDecoration(
      color: AppColors.accent,
      borderRadius: BorderRadius.circular(kRadius),
    ),
    child: Text(
      label,
      style: const TextStyle(
        color: AppColors.background,
        fontSize: 12,
        fontWeight: FontWeight.w700,
      ),
    ),
  );
}

/// A report and the support team's replies, oldest first.
class TicketScreen extends StatelessWidget {
  const TicketScreen({super.key, required this.thread});

  final SupportThread thread;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context);
    final text = thread.userText;
    final replies = [...thread.replies]
      ..sort(
        (a, b) =>
            (a.createdAt ?? DateTime(0)).compareTo(b.createdAt ?? DateTime(0)),
      );
    return Scaffold(
      appBar: AppBar(
        backgroundColor: AppColors.background,
        title: Text(thread.folio),
      ),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
          children: [
            Text(
              ticketStatus(t, thread),
              style: const TextStyle(color: AppColors.textSecondary),
            ),
            const SizedBox(height: 16),
            _Bubble(
              title: t.supportTicketYourReport,
              date: thread.createdAt,
              body: text ?? '—',
              mine: true,
            ),
            for (final r in replies) ...[
              const SizedBox(height: 12),
              _Bubble(
                title: t.supportTicketReplyFrom,
                date: r.createdAt,
                body: r.body,
                mine: false,
              ),
            ],
            if (replies.isEmpty) ...[
              const SizedBox(height: 16),
              Text(
                t.supportTicketNoReply,
                style: const TextStyle(
                  color: AppColors.textMuted,
                  fontSize: 13,
                  height: 1.4,
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _Bubble extends StatelessWidget {
  const _Bubble({
    required this.title,
    required this.body,
    required this.mine,
    this.date,
  });

  final String title;
  final String body;
  final bool mine;
  final DateTime? date;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context);
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: mine ? AppColors.surface : AppColors.surfaceHigh,
        borderRadius: BorderRadius.circular(kRadius),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            [title, if (date != null) t.supportTicketDate(date!)].join(' · '),
            style: const TextStyle(
              color: AppColors.textSecondary,
              fontSize: 13,
              fontWeight: FontWeight.w600,
            ),
          ),
          const SizedBox(height: 8),
          SelectableText(
            body,
            style: const TextStyle(fontSize: 15, height: 1.4),
          ),
        ],
      ),
    );
  }
}
