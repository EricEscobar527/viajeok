import 'dart:math';

import 'package:shared_preferences/shared_preferences.dart';

import 'trip_filters.dart';

/// Small persisted settings. Load once with [AppPrefs.load] at startup.
class AppPrefs {
  AppPrefs._(this._prefs);

  final SharedPreferences _prefs;

  static Future<AppPrefs> load() async =>
      AppPrefs._(await SharedPreferences.getInstance());

  static const _onboardingDoneKey = 'onboarding_done';

  bool get onboardingDone => _prefs.getBool(_onboardingDoneKey) ?? false;
  Future<void> setOnboardingDone() => _prefs.setBool(_onboardingDoneKey, true);

  /// Set when ▶ sends the user to Android's settings for the accessibility
  /// permission, so the analysis starts by itself once they come back with
  /// it on (they already pressed ▶ once and wouldn't think to press it again).
  bool get startAfterPermission =>
      _prefs.getBool('start_after_permission') ?? false;
  Future<void> setStartAfterPermission(bool v) =>
      _prefs.setBool('start_after_permission', v);

  /// The user said they already fixed the battery setting; some phones keep
  /// reporting it as limited, so the warning mustn't nag forever.
  bool get batteryHintDismissed =>
      _prefs.getBool('battery_hint_dismissed') ?? false;
  Future<void> setBatteryHintDismissed() =>
      _prefs.setBool('battery_hint_dismissed', true);

  // Filters are stored as `filter_<kind>_on` / `filter_<kind>_value`.
  List<TripFilter> get filters => [
    for (final k in FilterKind.values)
      TripFilter(
        kind: k,
        enabled: _prefs.getBool('filter_${k.name}_on') ?? false,
        value: _prefs.getDouble('filter_${k.name}_value') ?? k.defaultValue,
      ),
  ];

  Future<void> setFilter(TripFilter f) async {
    await _prefs.setBool('filter_${f.kind.name}_on', f.enabled);
    await _prefs.setDouble('filter_${f.kind.name}_value', f.value);
  }

  // Popup labels (Configuración): the user's own short texts, one picked at
  // random for the top of each green or red popup.
  static const maxLabels = 5;
  static const maxLabelLength = 30;

  bool get labelsEnabled => _prefs.getBool('labels_on') ?? false;
  Future<void> setLabelsEnabled(bool on) => _prefs.setBool('labels_on', on);

  /// [accept] = texts for green popups; otherwise for red ones. May hold
  /// empty entries the user is still typing; [TripReader] drops those.
  List<String> labels({required bool accept}) =>
      _prefs.getStringList(accept ? 'labels_accept' : 'labels_reject') ?? [];
  Future<void> setLabels(List<String> texts, {required bool accept}) =>
      _prefs.setStringList(accept ? 'labels_accept' : 'labels_reject', texts);

  // Billing state (lib/billing/): the last remote config and subscription
  // status, kept as JSON so the app works offline.
  static const _remoteConfigKey = 'remote_config';
  static const _entitlementKey = 'entitlement';
  static const _installIdKey = 'install_id';

  String? get remoteConfigJson => _prefs.getString(_remoteConfigKey);
  Future<void> setRemoteConfigJson(String json) =>
      _prefs.setString(_remoteConfigKey, json);

  String? get entitlementJson => _prefs.getString(_entitlementKey);
  Future<void> setEntitlementJson(String json) =>
      _prefs.setString(_entitlementKey, json);

  // Support inbox (lib/support/support_inbox.dart): reports are only looked
  // up once this install has sent one, and replies newer than the last one
  // seen mark the (?) icon.
  /// Purchases (Play order ids) already reported to Meta, so a purchase is
  /// counted once. Only the last few are kept.
  List<String> get adReportedPurchases =>
      _prefs.getStringList('ad_reported_purchases') ?? const [];
  Future<void> addAdReportedPurchase(String id) {
    final ids = [...adReportedPurchases.where((p) => p != id), id];
    return _prefs.setStringList(
      'ad_reported_purchases',
      ids.length > 10 ? ids.sublist(ids.length - 10) : ids,
    );
  }

  bool get supportTicketSent => _prefs.getBool('support_ticket_sent') ?? false;
  Future<void> setSupportTicketSent() =>
      _prefs.setBool('support_ticket_sent', true);

  DateTime? get supportRepliesSeenAt =>
      DateTime.tryParse(_prefs.getString('support_replies_seen_at') ?? '');
  Future<void> setSupportRepliesSeenAt(DateTime at) =>
      _prefs.setString('support_replies_seen_at', at.toUtc().toIso8601String());

  /// Random UUID v4 generated once per install; sent with purchase checks
  /// and support reports.
  Future<String> installId() async {
    final existing = _prefs.getString(_installIdKey);
    if (existing != null && existing.length == 36) return existing;
    final rnd = Random.secure();
    final b = List.generate(16, (_) => rnd.nextInt(256));
    b[6] = (b[6] & 0x0f) | 0x40; // version 4
    b[8] = (b[8] & 0x3f) | 0x80; // RFC 4122 variant
    final hex = b.map((x) => x.toRadixString(16).padLeft(2, '0')).join();
    final id =
        '${hex.substring(0, 8)}-${hex.substring(8, 12)}-'
        '${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20)}';
    await _prefs.setString(_installIdKey, id);
    return id;
  }
}
