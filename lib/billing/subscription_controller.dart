import 'dart:async';
import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:in_app_purchase/in_app_purchase.dart';

import '../data/app_prefs.dart';
import '../data/support_api.dart' show SupportApiConfig;
import '../platform/ad_events.dart';
import '../platform/trip_reader.dart';
import 'billing_api.dart';
import 'store.dart';

enum SubscriptionError {
  /// Play couldn't complete the purchase.
  purchaseFailed,

  /// Play charged, but the backend couldn't confirm it yet; Restaurar
  /// compra retries.
  verifyFailed,
}

enum ProductState { loading, ready, unavailable }

/// Decides whether the app is unlocked. The backend's remote config is the
/// switch (`paywall_enabled`); Google Play sells the subscription and the
/// backend verifies it. Both the config and the verified status are cached,
/// so the app behaves the same offline.
class SubscriptionController extends ChangeNotifier {
  SubscriptionController({
    required AppPrefs prefs,
    required this._backend,
    required this._store,
    this.appBuild,
    DateTime Function()? clock,
    this._adEvents = const MetaAdEvents(),
  }) : _prefs = prefs,
       _clock = clock ?? DateTime.now {
    _config =
        _decode(prefs.remoteConfigJson, RemoteConfig.fromJson) ??
        const RemoteConfig();
    _entitlement =
        _decode(prefs.entitlementJson, Entitlement.fromJson) ??
        Entitlement.none;
  }

  /// Once a subscription's paid period ends, the native service keeps
  /// analysing this long, so a renewal the app hasn't re-verified yet
  /// (phone offline, app not opened) doesn't cut a driver off mid-shift.
  static const lockGrace = Duration(days: 1);

  final AppPrefs _prefs;
  final BillingBackend _backend;
  final Store _store;
  final DateTime Function() _clock;
  final AdEvents _adEvents;

  /// This build's number (pubspec `+N`); null when unknown (tests, non-
  /// Android), which never forces an update.
  final int? appBuild;

  late RemoteConfig _config;
  late Entitlement _entitlement;
  List<StoreProduct> _plans = const [];
  StoreProduct? _product;
  ProductState _productState = ProductState.loading;
  bool _busy = false;
  SubscriptionError? _error;
  StreamSubscription<List<PurchaseDetails>>? _purchaseSub;

  RemoteConfig get config => _config;
  Entitlement get entitlement => _entitlement;

  /// The plan [buy] subscribes to (the one the user picked).
  StoreProduct? get product => _product;

  /// Every plan Play offers (monthly, every 3 months, yearly), shortest first.
  List<StoreProduct> get plans => _plans;
  ProductState get productState => _productState;

  void select(StoreProduct plan) {
    if (identical(plan, _product) || busy) return;
    _product = plan;
    _error = null;
    notifyListeners();
  }

  /// A purchase is being processed.
  bool get busy => _busy;

  /// Last purchase problem, for the subscription screen.
  SubscriptionError? get error => _error;

  bool get isSubscribed => _entitlement.isValidAt(_clock());

  /// Analysis is locked: billing is on and there's no valid subscription.
  bool get needsSubscription => _paywall && !isSubscribed;

  /// Only for a local test build (`--dart-define=FREE_TEST=true`): billing
  /// stays off on that phone so the owner can test reading without paying.
  /// Play builds never pass it.
  static const freeTest = bool.fromEnvironment('FREE_TEST');

  bool get _paywall => _config.paywallEnabled && !freeTest;

  /// The backend says this build is too old to keep using.
  bool get updateRequired =>
      appBuild != null && _config.minSupportedBuild > appBuild!;

  /// Free-beta notice text, while billing is off.
  String? get betaMessage =>
      _config.paywallEnabled ? null : _config.betaMessage;

  /// The free launch period ends on this day (the user switches billing on
  /// the night before). The backend's `beta_ends_at` overrides it.
  static final defaultFreeUntil = DateTime(2026, 12, 7);

  /// Last free day, for the note in Soporte; null once the backend turns
  /// billing on, which is the only thing that hides it (no date checks).
  DateTime? get freeUntil {
    if (_config.paywallEnabled) return null;
    final until = (_config.betaEndsAt ?? defaultFreeUntil).toLocal();
    return DateTime(until.year, until.month, until.day);
  }

  /// Call once at startup: listens to purchases, refreshes the remote
  /// config and re-verifies the subscription Play has for this account
  /// (picks up renewals, and refunds the backend reports as inactive).
  /// Any failure keeps the cached state.
  Future<void> start() async {
    _purchaseSub ??= _store.purchases.listen(_onPurchases);
    await _pushLock();
    await refreshConfig();
    await _pushBilling();
    if (_config.paywallEnabled) await restore();
  }

  Future<void> refreshConfig() async {
    try {
      _config = await _backend.fetchConfig();
      await _prefs.setRemoteConfigJson(jsonEncode(_config.toJson()));
      await _pushLock();
      notifyListeners();
    } on Exception catch (e) {
      debugPrint('Remote config not refreshed, using cached: $e');
    }
  }

  /// Loads the subscription's plans and prices for the subscription screen.
  /// The plan with a free trial (the monthly one) starts selected.
  Future<void> loadProduct() async {
    // Only on a retry: the first call runs during the screen's first build.
    if (_productState != ProductState.loading) {
      _productState = ProductState.loading;
      notifyListeners();
    }
    try {
      if (await _store.isAvailable()) {
        _plans = await _store.plans(_config.productId);
        _product =
            _plans.where((p) => p.trialPeriod != null).firstOrNull ??
            _plans.firstOrNull;
      }
    } on Exception catch (e) {
      debugPrint('Subscription product not loaded: $e');
    }
    _productState = _product == null
        ? ProductState.unavailable
        : ProductState.ready;
    notifyListeners();
  }

  /// Opens Play's purchase sheet; the result arrives on the purchase stream.
  Future<void> buy() async {
    final product = _product;
    if (product == null) return;
    _setBusy(true, error: null);
    try {
      await _store.buy(product);
    } on Exception catch (e) {
      debugPrint('Purchase not started: $e');
      _setBusy(false, error: SubscriptionError.purchaseFailed);
    }
  }

  /// Asks Play for purchases this account already owns; each one is
  /// verified with the backend like a new purchase.
  Future<void> restore() async {
    try {
      if (!await _store.isAvailable()) return;
      await _store.restore();
    } on Exception catch (e) {
      debugPrint('Restore failed: $e');
    }
  }

  Future<void> _onPurchases(List<PurchaseDetails> purchases) async {
    for (final p in purchases) {
      switch (p.status) {
        case PurchaseStatus.pending:
          _setBusy(true);
        case PurchaseStatus.purchased || PurchaseStatus.restored:
          await _verify(p);
        case PurchaseStatus.error:
          debugPrint('Purchase error: ${p.error}');
          _setBusy(false, error: SubscriptionError.purchaseFailed);
        case PurchaseStatus.canceled:
          _setBusy(false, error: null);
      }
      // Completed even when our backend is down: the user did pay, and an
      // unacknowledged purchase is refunded by Play after 3 days.
      if (p.pendingCompletePurchase) {
        await _store.complete(p);
      }
    }
  }

  Future<void> _verify(PurchaseDetails p) async {
    try {
      final result = await _backend.verify(
        productId: p.productID,
        purchaseToken: p.verificationData.serverVerificationData,
        installId: await _prefs.installId(),
      );
      _entitlement = result;
      await _prefs.setEntitlementJson(jsonEncode(result.toJson()));
      await _pushLock();
      await _pushBilling(
        productId: p.productID,
        purchaseToken: p.verificationData.serverVerificationData,
      );
      // A new purchase (not one restored at launch) the backend confirmed.
      if (p.status == PurchaseStatus.purchased && result.isValidAt(_clock())) {
        await _reportToAds(p, result);
      }
      _setBusy(false, error: null);
    } on Exception catch (e) {
      debugPrint('Purchase not verified: $e');
      _setBusy(false, error: SubscriptionError.verifyFailed);
    }
  }

  /// Tells Meta about a new trial or subscription, once per purchase, so ad
  /// campaigns can be measured by subscriptions. Renewals happen inside
  /// Play and aren't reported. A failure here never affects the purchase.
  Future<void> _reportToAds(PurchaseDetails p, Entitlement result) async {
    final id = p.purchaseID ?? p.verificationData.serverVerificationData;
    if (_prefs.adReportedPurchases.contains(id)) return;
    try {
      await _prefs.addAdReportedPurchase(id);
      final plan = _product;
      final raw = plan?.raw;
      final price = plan == null || plan.priceMicros == 0
          ? null
          : plan.priceMicros / 1000000;
      await _adEvents.subscribed(
        trial: result.inTrial,
        productId: p.productID,
        months: plan?.months,
        value: result.inTrial ? null : price,
        currency: raw is ProductDetails ? raw.currencyCode : null,
      );
    } on Exception catch (e) {
      debugPrint('Subscription not reported to Meta: $e');
    }
  }

  /// When the native service must stop analysing by itself.
  @visibleForTesting
  DateTime? get lockAt {
    if (!_paywall) return null;
    if (!isSubscribed) return _clock();
    return _entitlement.expiresAt?.add(lockGrace);
  }

  Future<void> _pushLock() => TripReader.setLockAt(lockAt);

  /// Re-sends the lock before ▶ starts the analysis: the service's own
  /// billing check may have stored an older one (a check with a lapsed
  /// purchase that finished right after a new purchase).
  Future<void> syncLock() => _pushLock();

  /// Lets the native service re-check billing while the app stays closed
  /// (renewals, billing switched on), with this install's purchase token
  /// once one was verified.
  Future<void> _pushBilling({String? productId, String? purchaseToken}) async {
    if (!SupportApiConfig.isConfigured) return;
    try {
      final base = SupportApiConfig.baseUrl;
      await TripReader.setBilling(
        // A blank base turns the service's own check off (freeTest builds).
        apiBase: freeTest
            ? ''
            : base.endsWith('/')
            ? base.substring(0, base.length - 1)
            : base,
        apiToken: SupportApiConfig.token,
        productId: productId ?? _config.productId,
        installId: await _prefs.installId(),
        purchaseToken: purchaseToken,
      );
    } on Exception catch (e) {
      debugPrint('Billing info not pushed: $e');
    }
  }

  void _setBusy(bool value, {Object? error = _keep}) {
    _busy = value;
    if (!identical(error, _keep)) _error = error as SubscriptionError?;
    notifyListeners();
  }

  static const _keep = Object();

  static T? _decode<T>(String? json, T Function(Map<String, Object?>) parse) {
    if (json == null) return null;
    try {
      final decoded = jsonDecode(json);
      return decoded is Map<String, Object?> ? parse(decoded) : null;
    } on FormatException {
      return null;
    }
  }

  @override
  void dispose() {
    _purchaseSub?.cancel();
    super.dispose();
  }
}
