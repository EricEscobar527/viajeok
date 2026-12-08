import 'dart:io';

import 'package:flutter/services.dart';

/// Tells the ad network (Meta) that someone started a trial or subscribed,
/// so campaigns can be measured (and later optimized) by subscriptions, not
/// only installs. Only the event, the plan and its price: never trip data.
abstract interface class AdEvents {
  /// [trial]: started the free trial; otherwise paid right away [value] in
  /// [currency] for a plan of [months].
  Future<void> subscribed({
    required bool trial,
    required String productId,
    int? months,
    double? value,
    String? currency,
  });
}

/// Meta's SDK (facebook-core, native), over the `viajeok/reader` channel.
/// Debug builds have the SDK off, so nothing is sent from them.
class MetaAdEvents implements AdEvents {
  const MetaAdEvents();

  static const _channel = MethodChannel('viajeok/reader');

  @override
  Future<void> subscribed({
    required bool trial,
    required String productId,
    int? months,
    double? value,
    String? currency,
  }) async {
    if (!Platform.isAndroid) return;
    await _channel.invokeMethod<bool>('logSubscription', {
      'trial': trial,
      'productId': productId,
      'months': ?months,
      'value': ?value,
      'currency': ?currency,
    });
  }
}
