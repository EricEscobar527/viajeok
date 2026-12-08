import 'dart:async';
import 'dart:io';

import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';

import '../billing/subscription_controller.dart';
import '../data/support_api.dart';
import '../l10n/app_localizations.dart';
import '../platform/device_info.dart';
import '../platform/reader_diagnostics.dart';
import '../theme/app_theme.dart';
import '../widgets/common.dart';
import 'support_inbox.dart';
import 'ticket_screen.dart';

/// Support form: pick the problem, fill the fields it needs, send.
class SupportScreen extends StatefulWidget {
  SupportScreen({super.key, SupportApi? api, this.subscriptions, this.inbox})
    : api = api ?? inbox?.api ?? SupportApi.create();

  final SupportApi api;

  /// This install's earlier reports and their replies ("Mis reportes");
  /// null hides them.
  final SupportInbox? inbox;

  /// For the "free until" note under the privacy link; null hides it.
  final SubscriptionController? subscriptions;

  @override
  State<SupportScreen> createState() => _SupportScreenState();
}

class _SupportScreenState extends State<SupportScreen> {
  static const _maxScreenshots = 5;
  static final _emailPattern = RegExp(r'^[^@\s]+@[^@\s]+\.[^@\s]+$');

  final _form = GlobalKey<FormState>();
  final _phoneModel = TextEditingController();
  final _email = TextEditingController();
  final _description = TextEditingController();
  final _comment = TextEditingController();

  SupportIssue? _issue;
  RideApp? _rideApp;
  List<XFile> _screenshots = [];
  bool _sending = false;

  /// Replies newer than this are marked "Respuesta nueva" during this visit.
  DateTime? _seenBefore;

  bool _isNew(SupportThread thread) {
    final last = thread.lastReplyAt;
    final seen = _seenBefore;
    return last != null && (seen == null || last.isAfter(seen));
  }

  @override
  void initState() {
    super.initState();
    final inbox = widget.inbox;
    if (inbox != null) {
      _seenBefore = inbox.prefs.supportRepliesSeenAt;
      inbox.refresh().then((_) => inbox.markSeen());
    }
  }

  @override
  void dispose() {
    _phoneModel.dispose();
    _email.dispose();
    _description.dispose();
    _comment.dispose();
    super.dispose();
  }

  Future<void> _pickScreenshots() async {
    final picked = await ImagePicker().pickMultiImage(
      limit: _maxScreenshots,
      imageQuality: 85,
    );
    if (picked.isEmpty) return;
    // The backend takes JPG/PNG/WEBP/GIF only (some phones save HEIC).
    final usable = [
      for (final f in picked)
        if (HttpSupportApi.imageTypes.containsKey(
          f.path.split('.').last.toLowerCase(),
        ))
          f,
    ];
    if (usable.length < picked.length && mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(AppLocalizations.of(context).supportImageFormat),
        ),
      );
    }
    setState(() {
      _screenshots = [
        ..._screenshots,
        ...usable,
      ].take(_maxScreenshots).toList();
    });
  }

  Future<void> _send() async {
    final t = AppLocalizations.of(context);
    if (!_form.currentState!.validate()) return;
    final issue = _issue!;
    final detailed = issue.needsDeviceDetails;
    final text = (detailed ? _comment.text : _description.text).trim();

    setState(() => _sending = true);
    final SupportReceipt receipt;
    try {
      receipt = await widget.api.submit(
        SupportTicket(
          issue: issue,
          sentAt: DateTime.now(),
          device: await DeviceInfo.load(),
          diagnostics: await ReaderDiagnostics.load(),
          phoneModel: detailed ? _phoneModel.text.trim() : null,
          email: _email.text.trim(),
          rideApp: detailed ? _rideApp : null,
          message: text.isEmpty ? null : text,
          installId: await widget.inbox?.prefs.installId(),
          screenshotPaths: detailed
              ? [for (final s in _screenshots) s.path]
              : const [],
        ),
      );
    } on Exception catch (e) {
      if (!mounted) return;
      setState(() => _sending = false);
      final failure = e is SupportApiException
          ? e.failure
          : SupportFailure.unavailable;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(switch (failure) {
            SupportFailure.rateLimited => t.supportSendRateLimited,
            SupportFailure.invalid => t.supportSendInvalid,
            SupportFailure.unavailable => t.supportSendError,
          }),
        ),
      );
      return;
    }
    if (widget.inbox case final inbox?) {
      await inbox.prefs.setSupportTicketSent();
      unawaited(inbox.refresh());
    }
    if (!mounted) return;
    setState(() => _sending = false);

    await showDialog<void>(
      context: context,
      builder: (context) => AlertDialog(
        icon: const Icon(Icons.mark_email_read_outlined),
        title: Text(t.supportSentTitle),
        content: Text(
          receipt.folio == null
              ? t.supportSentText
              : '${t.supportSentText}\n\n${t.supportSentFolio(receipt.folio!)}',
        ),
        actions: [
          FilledButton(
            onPressed: () => Navigator.pop(context),
            child: Text(t.supportSentOk),
          ),
        ],
      ),
    );
    if (mounted) Navigator.of(context).maybePop();
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context);
    final issue = _issue;

    return Scaffold(
      appBar: AppBar(
        backgroundColor: AppColors.background,
        title: Text(t.supportTitle),
      ),
      body: SafeArea(
        child: Form(
          key: _form,
          child: ListView(
            padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
            children: [
              if (widget.inbox case final inbox?)
                ListenableBuilder(
                  listenable: inbox,
                  builder: (context, _) => inbox.threads.isEmpty
                      ? const SizedBox.shrink()
                      : Padding(
                          padding: const EdgeInsets.only(bottom: 20),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              _Label(t.supportMyTickets),
                              for (final thread in inbox.threads)
                                Padding(
                                  padding: const EdgeInsets.only(bottom: 8),
                                  child: TicketCard(
                                    thread: thread,
                                    isNew: _isNew(thread),
                                    onTap: () => Navigator.of(context).push(
                                      MaterialPageRoute<void>(
                                        builder: (_) =>
                                            TicketScreen(thread: thread),
                                      ),
                                    ),
                                  ),
                                ),
                            ],
                          ),
                        ),
                ),
              _Label(t.supportIssueLabel),
              FormField<SupportIssue>(
                validator: (_) =>
                    _issue == null ? t.supportIssueRequired : null,
                builder: (field) => Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    for (final i in SupportIssue.values)
                      Padding(
                        padding: const EdgeInsets.only(bottom: 10),
                        child: _IssueOption(
                          icon: _issueIcon(i),
                          label: _issueLabel(t, i),
                          selected: issue == i,
                          onTap: () {
                            setState(() => _issue = i);
                            field.didChange(i);
                          },
                        ),
                      ),
                    if (field.hasError)
                      Text(
                        field.errorText!,
                        style: const TextStyle(
                          color: AppColors.red,
                          fontSize: 13,
                        ),
                      ),
                  ],
                ),
              ),
              if (issue != null && issue.needsDeviceDetails) ...[
                const SizedBox(height: 20),
                _Label(t.supportRideApp),
                FormField<RideApp>(
                  validator: (_) =>
                      _rideApp == null ? t.supportRideAppRequired : null,
                  builder: (field) => Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Wrap(
                        spacing: 8,
                        runSpacing: 8,
                        children: [
                          for (final app in RideApp.values)
                            ChoiceChip(
                              label: Text(
                                app == RideApp.other
                                    ? t.supportRideAppOther
                                    : app.label,
                              ),
                              selected: _rideApp == app,
                              showCheckmark: false,
                              backgroundColor: AppColors.surface,
                              selectedColor: AppColors.surfaceHigh,
                              side: BorderSide(
                                color: _rideApp == app
                                    ? AppColors.accent
                                    : Colors.transparent,
                                width: 1.5,
                              ),
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(kRadius),
                              ),
                              onSelected: (_) {
                                setState(() => _rideApp = app);
                                field.didChange(app);
                              },
                            ),
                        ],
                      ),
                      if (field.hasError)
                        Padding(
                          padding: const EdgeInsets.only(top: 6),
                          child: Text(
                            field.errorText!,
                            style: const TextStyle(
                              color: AppColors.red,
                              fontSize: 13,
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
                const SizedBox(height: 20),
                _Label(t.supportPhoneModel),
                TextFormField(
                  controller: _phoneModel,
                  textCapitalization: TextCapitalization.words,
                  decoration: _inputDecoration(hint: t.supportPhoneModelHint),
                  validator: (v) =>
                      (v ?? '').trim().isEmpty ? t.supportFieldRequired : null,
                ),
                const SizedBox(height: 20),
                _Label(t.supportComment),
                TextFormField(
                  controller: _comment,
                  minLines: 2,
                  maxLines: 6,
                  maxLength: 1000,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: _inputDecoration(hint: t.supportCommentHint),
                ),
                const SizedBox(height: 12),
                _Label(t.supportScreenshots),
                _ScreenshotPicker(
                  files: _screenshots,
                  max: _maxScreenshots,
                  onAdd: _pickScreenshots,
                  onRemove: (f) => setState(
                    () => _screenshots = [..._screenshots]..remove(f),
                  ),
                ),
              ],
              if (issue == SupportIssue.other) ...[
                const SizedBox(height: 20),
                _Label(t.supportDescription),
                TextFormField(
                  controller: _description,
                  minLines: 4,
                  maxLines: 8,
                  maxLength: 1000,
                  textCapitalization: TextCapitalization.sentences,
                  decoration: _inputDecoration(hint: t.supportDescriptionHint),
                  validator: (v) =>
                      (v ?? '').trim().isEmpty ? t.supportFieldRequired : null,
                ),
              ],
              // Every report needs a way to answer it.
              if (issue != null) ...[
                const SizedBox(height: 20),
                _Label(t.supportEmail),
                TextFormField(
                  controller: _email,
                  keyboardType: TextInputType.emailAddress,
                  autocorrect: false,
                  decoration: _inputDecoration(hint: t.supportEmailHint),
                  validator: (v) {
                    final email = (v ?? '').trim();
                    if (email.isEmpty) return t.supportFieldRequired;
                    return _emailPattern.hasMatch(email)
                        ? null
                        : t.supportEmailInvalid;
                  },
                ),
              ],
              if (issue != null) ...[
                const SizedBox(height: 16),
                Text(
                  t.supportDiagnosticsNote,
                  style: const TextStyle(
                    color: AppColors.textMuted,
                    fontSize: 12,
                    height: 1.4,
                  ),
                ),
              ],
              const SizedBox(height: 28),
              PrimaryButton(
                label: _sending ? t.supportSending : t.supportSend,
                icon: Icons.send_rounded,
                onPressed: _sending ? null : _send,
              ),
              const SizedBox(height: 12),
              const PrivacyPolicyLink(),
              if (widget.subscriptions case final subs?)
                FreeUntilNote(subscriptions: subs),
            ],
          ),
        ),
      ),
    );
  }

  IconData _issueIcon(SupportIssue i) => switch (i) {
    SupportIssue.wrongCalculation => Icons.calculate_outlined,
    SupportIssue.alertNotShown => Icons.notifications_off_outlined,
    SupportIssue.other => Icons.chat_bubble_outline_rounded,
  };

  String _issueLabel(AppLocalizations t, SupportIssue i) => switch (i) {
    SupportIssue.wrongCalculation => t.supportIssueWrongCalculation,
    SupportIssue.alertNotShown => t.supportIssueAlertNotShown,
    SupportIssue.other => t.supportIssueOther,
  };

  InputDecoration _inputDecoration({String? hint}) => InputDecoration(
    hintText: hint,
    hintStyle: const TextStyle(color: AppColors.textMuted),
    filled: true,
    fillColor: AppColors.surface,
    contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
    border: OutlineInputBorder(
      borderRadius: BorderRadius.circular(kRadius),
      borderSide: BorderSide.none,
    ),
    focusedBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(kRadius),
      borderSide: const BorderSide(color: AppColors.accent),
    ),
    errorBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(kRadius),
      borderSide: const BorderSide(color: AppColors.red),
    ),
    focusedErrorBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(kRadius),
      borderSide: const BorderSide(color: AppColors.red),
    ),
  );
}

/// One selectable problem: icon, full text, and a check when chosen.
class _IssueOption extends StatelessWidget {
  const _IssueOption({
    required this.icon,
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      selected: selected,
      button: true,
      child: Material(
        color: selected ? AppColors.surfaceHigh : AppColors.surface,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(kRadius),
          side: BorderSide(
            color: selected ? AppColors.accent : Colors.transparent,
            width: 1.5,
          ),
        ),
        child: InkWell(
          onTap: onTap,
          borderRadius: BorderRadius.circular(kRadius),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
            child: Row(
              children: [
                IconTile(
                  icon: icon,
                  color: selected ? AppColors.accent : AppColors.textSecondary,
                ),
                const SizedBox(width: 14),
                Expanded(
                  child: Text(
                    label,
                    style: TextStyle(
                      fontSize: 15,
                      height: 1.3,
                      fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
                      color: selected
                          ? AppColors.textPrimary
                          : AppColors.textSecondary,
                    ),
                  ),
                ),
                const SizedBox(width: 10),
                AnimatedSwitcher(
                  duration: const Duration(milliseconds: 150),
                  child: Icon(
                    selected
                        ? Icons.check_circle_rounded
                        : Icons.radio_button_unchecked_rounded,
                    key: ValueKey(selected),
                    color: selected ? AppColors.accent : AppColors.textMuted,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _Label extends StatelessWidget {
  const _Label(this.text);

  final String text;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.only(bottom: 8),
    child: Text(
      text,
      style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700),
    ),
  );
}

/// Thumbnails of the picked screenshots plus an "add" tile.
class _ScreenshotPicker extends StatelessWidget {
  const _ScreenshotPicker({
    required this.files,
    required this.max,
    required this.onAdd,
    required this.onRemove,
  });

  final List<XFile> files;
  final int max;
  final VoidCallback onAdd;
  final ValueChanged<XFile> onRemove;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Wrap(
          spacing: 10,
          runSpacing: 10,
          children: [
            for (final f in files)
              Stack(
                clipBehavior: Clip.none,
                children: [
                  ClipRRect(
                    borderRadius: BorderRadius.circular(10),
                    child: Image.file(
                      File(f.path),
                      width: 76,
                      height: 120,
                      fit: BoxFit.cover,
                      cacheWidth: 228,
                    ),
                  ),
                  Positioned(
                    top: -8,
                    right: -8,
                    child: IconButton.filled(
                      tooltip: t.supportRemoveScreenshot,
                      visualDensity: VisualDensity.compact,
                      iconSize: 16,
                      style: IconButton.styleFrom(
                        backgroundColor: AppColors.surfaceHigh,
                        foregroundColor: AppColors.textPrimary,
                      ),
                      onPressed: () => onRemove(f),
                      icon: const Icon(Icons.close_rounded),
                    ),
                  ),
                ],
              ),
            if (files.length < max)
              Material(
                color: AppColors.surface,
                borderRadius: BorderRadius.circular(10),
                child: InkWell(
                  onTap: onAdd,
                  borderRadius: BorderRadius.circular(10),
                  child: SizedBox(
                    width: 76,
                    height: 120,
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        const Icon(
                          Icons.add_photo_alternate_outlined,
                          color: AppColors.textSecondary,
                        ),
                        const SizedBox(height: 6),
                        Text(
                          t.supportAddScreenshot,
                          textAlign: TextAlign.center,
                          style: const TextStyle(
                            color: AppColors.textSecondary,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
          ],
        ),
        const SizedBox(height: 6),
        Text(
          t.supportScreenshotsHint(max),
          style: const TextStyle(color: AppColors.textMuted, fontSize: 13),
        ),
      ],
    );
  }
}

/// Small note while the app is free at launch: until when, and what the
/// plans will cost (fixed text; the user chose not to query Play for it).
/// Hidden only once the backend turns billing on.
class FreeUntilNote extends StatelessWidget {
  const FreeUntilNote({super.key, required this.subscriptions});

  final SubscriptionController subscriptions;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context);
    return ListenableBuilder(
      listenable: subscriptions,
      builder: (context, _) {
        final until = subscriptions.freeUntil;
        if (until == null) return const SizedBox.shrink();
        final text =
            '${t.supportFreeUntil(until)} '
            '${t.supportPriceAfter(t.supportPricesDefault)}';
        return Padding(
          padding: const EdgeInsets.fromLTRB(12, 4, 12, 0),
          child: Text(
            text,
            textAlign: TextAlign.center,
            style: const TextStyle(color: AppColors.textMuted, fontSize: 12),
          ),
        );
      },
    );
  }
}
