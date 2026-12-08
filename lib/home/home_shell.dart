import 'package:flutter/material.dart';

import '../app_info.dart';
import '../billing/subscription_controller.dart';
import '../data/app_prefs.dart';
import '../l10n/app_localizations.dart';
import '../settings/settings_screen.dart';
import '../support/support_inbox.dart';
import '../support/support_screen.dart';
import '../theme/app_theme.dart';
import 'panel_screen.dart';

/// Main screen after onboarding: header + the analysis panel. Support is
/// reached from the header instead of a bottom bar.
class HomeShell extends StatefulWidget {
  const HomeShell({
    super.key,
    required this.prefs,
    required this.subscriptions,
  });

  final AppPrefs prefs;
  final SubscriptionController subscriptions;

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  // Replies to this install's reports: one request per launch, and only
  // once a report was sent (SupportInbox.refresh).
  late final SupportInbox _inbox = SupportInbox(prefs: widget.prefs);

  @override
  void initState() {
    super.initState();
    _inbox.refresh();
  }

  @override
  void dispose() {
    _inbox.dispose();
    super.dispose();
  }

  void _openSupport() => Navigator.of(context).push(
    MaterialPageRoute<void>(
      builder: (_) =>
          SupportScreen(subscriptions: widget.subscriptions, inbox: _inbox),
    ),
  );

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context);
    final prefs = widget.prefs;
    final subscriptions = widget.subscriptions;
    return Scaffold(
      body: SafeArea(
        child: Column(
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(20, 12, 8, 4),
              child: Row(
                children: [
                  const Expanded(
                    child: Text(
                      AppInfo.name,
                      style: TextStyle(
                        fontSize: 22,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                  ),
                  IconButton(
                    tooltip: t.settingsTitle,
                    icon: const Icon(
                      Icons.settings_outlined,
                      color: AppColors.textSecondary,
                    ),
                    onPressed: () => Navigator.of(context).push(
                      MaterialPageRoute<void>(
                        builder: (_) => SettingsScreen(prefs: prefs),
                      ),
                    ),
                  ),
                  ListenableBuilder(
                    listenable: _inbox,
                    builder: (context, _) {
                      final news = _inbox.hasNewReply;
                      return IconButton(
                        tooltip: news
                            ? t.supportNewReplyTooltip
                            : t.supportTitle,
                        icon: Badge(
                          isLabelVisible: news,
                          backgroundColor: AppColors.accent,
                          smallSize: 8,
                          child: const Icon(
                            Icons.help_outline_rounded,
                            color: AppColors.textSecondary,
                          ),
                        ),
                        onPressed: _openSupport,
                      );
                    },
                  ),
                ],
              ),
            ),
            Expanded(
              child: PanelScreen(prefs: prefs, subscriptions: subscriptions),
            ),
          ],
        ),
      ),
    );
  }
}
