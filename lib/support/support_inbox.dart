import 'package:flutter/foundation.dart';

import '../data/app_prefs.dart';
import '../data/support_api.dart';

/// This install's support reports and the team's replies, for "Mis
/// reportes" in Soporte and the dot on the header's (?) icon.
///
/// Nothing is asked of the backend until this install has sent a report,
/// and any failure (no connection, a backend without the endpoint yet)
/// just leaves the list empty: support keeps working as before.
class SupportInbox extends ChangeNotifier {
  SupportInbox({required this.prefs, SupportApi? api})
    : api = api ?? SupportApi.create();

  final AppPrefs prefs;
  final SupportApi api;

  List<SupportThread> _threads = const [];
  List<SupportThread> get threads => _threads;

  Future<void>? _pending;

  /// Replies after the last time Soporte was opened.
  bool get hasNewReply => _threads.any(isNew);

  bool isNew(SupportThread t) {
    final last = t.lastReplyAt;
    final seen = prefs.supportRepliesSeenAt;
    return last != null && (seen == null || last.isAfter(seen));
  }

  /// A call while a request is in flight waits for that one instead of
  /// sending another (e.g. Soporte opened right after launch).
  Future<void> refresh() {
    if (!prefs.supportTicketSent) return Future.value();
    return _pending ??= _load().whenComplete(() => _pending = null);
  }

  Future<void> _load() async {
    try {
      _threads = await api.myTickets(await prefs.installId());
      notifyListeners();
    } on Exception catch (e) {
      debugPrint('Support reports not loaded: $e');
    }
  }

  /// Soporte was opened: the replies there now count as seen.
  Future<void> markSeen() async {
    final latest = _threads
        .map((t) => t.lastReplyAt)
        .nonNulls
        .fold<DateTime?>(null, (a, b) => a == null || b.isAfter(a) ? b : a);
    if (latest == null) return;
    final seen = prefs.supportRepliesSeenAt;
    if (seen != null && !latest.isAfter(seen)) return;
    await prefs.setSupportRepliesSeenAt(latest);
    notifyListeners();
  }
}
