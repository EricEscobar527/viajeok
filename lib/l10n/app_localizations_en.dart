// ignore: unused_import
import 'package:intl/intl.dart' as intl;

import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for English (`en`).
class AppLocalizationsEn extends AppLocalizations {
  AppLocalizationsEn([String locale = 'en']) : super(locale);

  @override
  String welcomeTitle(String appName) {
    return 'Welcome to\n$appName';
  }

  @override
  String get welcomeText =>
      'We tell you instantly whether a DiDi, Uber, Rappi or inDrive offer is worth it.';

  @override
  String get featureReadTitle =>
      'Reads every DiDi, Uber, Rappi and inDrive offer';

  @override
  String get featureReadText => 'Price, distance and time, hands-free';

  @override
  String get featureVerdictTitle => 'Green or red, instantly';

  @override
  String get featureVerdictText => 'Based on the minimums you set';

  @override
  String get featureOverlayTitle => 'Without leaving your app';

  @override
  String get featureOverlayText => 'A small notice on top of the offer';

  @override
  String get btnStart => 'Get started';

  @override
  String get supportTitle => 'Support';

  @override
  String get btnStartAnalysis => 'Start analysis';

  @override
  String get btnStopAnalysis => 'Stop analysis';

  @override
  String get panelHintIdle =>
      'Then open DiDi, Uber, Rappi or inDrive; we\'ll flag every offer.';

  @override
  String get panelRunning => 'Analyzing offers';

  @override
  String get panelHintRunning =>
      'Open DiDi, Uber, Rappi or inDrive. We\'ll confirm here when we read your first offer.';

  @override
  String get panelHintWorking => '✓ Working: we\'ve read your first offer.';

  @override
  String get sampleAlertLabel => 'Example · this is how every offer will look';

  @override
  String get filtersTitle => 'My minimums';

  @override
  String get filtersSubtitle =>
      'An offer turns green if it meets every one you turn on.';

  @override
  String filtersActive(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count on',
      one: '1 on',
      zero: 'None on',
    );
    return '$_temp0';
  }

  @override
  String get filterPerHour => 'Per hour';

  @override
  String get filterPerKm => 'Per km';

  @override
  String get filterMaxPickup => 'Max pickup';

  @override
  String get filterPerHourHint =>
      'Minimum earnings per hour, including the time to pick up. Not used for Rappi, which shows no time.';

  @override
  String get filterPerKmHint =>
      'Minimum earnings per km, including the km to pick up.';

  @override
  String get filterMaxPickupHint =>
      'Maximum distance you drive unpaid to pick up. Not used for Rappi.';

  @override
  String filterMaxPickupValue(String value) {
    return '$value km max';
  }

  @override
  String get filterOff => 'Off';

  @override
  String get dialogCancel => 'Not now';

  @override
  String get supportIssueLabel => 'What\'s the problem?';

  @override
  String get supportIssueWrongCalculation => 'The calculations are wrong';

  @override
  String get supportIssueAlertNotShown =>
      'The alert doesn\'t show in DiDi, Uber, Rappi or inDrive even though ViajeOK is on';

  @override
  String get supportIssueOther => 'Another problem';

  @override
  String get supportIssueRequired => 'Choose what the problem is';

  @override
  String get supportRideApp => 'Which app does it happen in?';

  @override
  String get supportRideAppOther => 'Other';

  @override
  String get supportRideAppRequired => 'Choose the app';

  @override
  String get supportComment => 'Tell us what happened (optional)';

  @override
  String get supportCommentHint =>
      'e.g. I get Uber offers and nothing shows up';

  @override
  String get supportDiagnosticsNote =>
      'Your report includes ViajeOK\'s status on your phone: whether screen reading and the analysis are on, whether the battery limits it, and which ride apps you have installed. We never send anything about your trips.';

  @override
  String get supportPhoneModel => 'Phone model';

  @override
  String get supportPhoneModelHint => 'e.g. Samsung Galaxy A54';

  @override
  String get supportScreenshots => 'Screenshots';

  @override
  String get supportAddScreenshot => 'Add';

  @override
  String get supportRemoveScreenshot => 'Remove screenshot';

  @override
  String supportScreenshotsHint(int max) {
    return 'Up to $max images. They help us find the problem faster.';
  }

  @override
  String get supportEmail => 'Email';

  @override
  String get supportEmailHint => 'you@example.com';

  @override
  String get supportEmailInvalid => 'Enter a valid email';

  @override
  String get supportDescription => 'What happened?';

  @override
  String get supportDescriptionHint => 'Tell us what happened';

  @override
  String get supportFieldRequired => 'This field is required';

  @override
  String get supportSend => 'Send';

  @override
  String get supportSending => 'Sending…';

  @override
  String get supportSendError =>
      'Couldn\'t send it. Check your connection and try again.';

  @override
  String get supportSentTitle => 'We\'re reviewing the information';

  @override
  String get supportSentText => 'The average response time is 12 hours.';

  @override
  String get supportSentOk => 'Got it';

  @override
  String supportFreeUntil(DateTime date) {
    final intl.DateFormat dateDateFormat = intl.DateFormat.yMMMMd(localeName);
    final String dateString = dateDateFormat.format(date);

    return 'ViajeOK is free until $dateString.';
  }

  @override
  String supportPriceAfter(String prices) {
    return 'After that, the subscription will cost $prices.';
  }

  @override
  String get supportPricesDefault =>
      '\$90 per month, \$200 every 3 months or \$500 per year';

  @override
  String get warnServiceOffTitle => 'Screen reading isn\'t on yet';

  @override
  String get warnServiceOffText =>
      'Without it ViajeOK can\'t see your offers. In Settings, find ViajeOK under Accessibility (it may be under \"Installed apps\" or \"Downloaded services\") and turn it on.';

  @override
  String get warnServiceOffAction => 'Turn on';

  @override
  String get warnServiceStoppedTitle => 'Your phone stopped screen reading';

  @override
  String get warnServiceStoppedText =>
      'It\'s on, but Android isn\'t running it. In Accessibility, turn ViajeOK off and on again.';

  @override
  String get warnBatteryTitle => 'Your phone may shut ViajeOK down';

  @override
  String get warnBatteryText =>
      'To save battery, your phone may stop ViajeOK and the alert wouldn\'t show. Under Battery choose \"Unrestricted\", and if you see \"Autostart\", turn it on.';

  @override
  String get warnBatteryDone => 'Done';

  @override
  String get warnOpenSettings => 'Open settings';

  @override
  String get serviceOnTitle => 'Screen reading is on';

  @override
  String get serviceOnText =>
      'If a banking app won\'t let you in, turn it off here.';

  @override
  String get btnDisableService => 'Turn off';

  @override
  String get dialogDisableServiceTitle => 'Turn off Screen reading?';

  @override
  String get dialogDisableServiceText =>
      'Some banking apps (like Nu) won\'t open while it\'s on. Turning it off also stops the analysis.\n\nTo use it again, press Start analysis and turn it back on in Settings.';

  @override
  String get serviceDisabledNotice =>
      'Screen reading is off. You can open your banking app now.';

  @override
  String supportSentFolio(String folio) {
    return 'Your ticket number is $folio.';
  }

  @override
  String get supportSendRateLimited =>
      'You\'ve sent too many reports. Try again later.';

  @override
  String get supportSendInvalid =>
      'Couldn\'t send it: check the details and images.';

  @override
  String get supportImageFormat =>
      'Some images weren\'t added: use JPG or PNG screenshots.';

  @override
  String get disclosureTitle => 'Before you turn it on';

  @override
  String get disclosureIntro => '[PENDIENTE]';

  @override
  String get disclosureDataTitle => '[PENDIENTE]';

  @override
  String get disclosureDataText => '[PENDIENTE]';

  @override
  String get disclosureUseTitle => '[PENDIENTE]';

  @override
  String get disclosureUseText => '[PENDIENTE]';

  @override
  String get disclosureStorageTitle => '[PENDIENTE]';

  @override
  String get disclosureStorageText => '[PENDIENTE]';

  @override
  String get disclosureControlTitle => '[PENDIENTE]';

  @override
  String get disclosureControlText => '[PENDIENTE]';

  @override
  String get disclosureAccept => 'I agree';

  @override
  String get disclosureDecline => 'I don\'t agree';

  @override
  String get subTitle => 'ViajeOK subscription';

  @override
  String get subSubtitle =>
      'Keep knowing instantly whether each trip is worth it.';

  @override
  String get subFeatureAnalysis => 'An alert on every offer';

  @override
  String get subFeatureAnalysisText =>
      'Green or red over DiDi, Uber, Rappi and inDrive, based on your minimums.';

  @override
  String get subFeatureFilters => 'Your minimums';

  @override
  String get subFeatureFiltersText => 'Per hour, per km and max pickup.';

  @override
  String get subFeatureCancel => 'No commitment';

  @override
  String get subFeatureCancelText => 'Cancel anytime from Google Play.';

  @override
  String subPricePerMonth(String price) {
    return '$price per month';
  }

  @override
  String subTrialDays(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count days free',
      one: '1 day free',
    );
    return '$_temp0';
  }

  @override
  String subTrialWeeks(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count weeks free',
      one: '1 week free',
    );
    return '$_temp0';
  }

  @override
  String subTrialMonths(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count months free',
      one: '1 month free',
    );
    return '$_temp0';
  }

  @override
  String get subPlanMonthly => 'Mensual';

  @override
  String get subPlanQuarterly => 'Trimestral';

  @override
  String get subPlanYearly => 'Anual';

  @override
  String subPlanMonths(int count) {
    return '$count meses';
  }

  @override
  String subPriceEveryMonths(String price, int count) {
    return '$price cada $count meses';
  }

  @override
  String subPricePerYear(String price) {
    return '$price al año';
  }

  @override
  String subSave(int percent) {
    return 'Ahorras $percent%';
  }

  @override
  String subTrialThen(String price) {
    return 'Then $price per month';
  }

  @override
  String get btnStartTrial => 'Start free trial';

  @override
  String get btnSubscribe => 'Subscribe';

  @override
  String get btnRestorePurchase => 'Restore purchase';

  @override
  String get btnManageSubscription => 'Manage';

  @override
  String get btnRetry => 'Retry';

  @override
  String get subRenewalNote =>
      'Renews automatically at the end of each period (month, 3 months or year) until you cancel. Cancel anytime in Google Play › Payments & subscriptions; cancel during the free trial and you won\'t be charged.';

  @override
  String get subUnavailable =>
      'Couldn\'t connect to Google Play. Check your connection and try again.';

  @override
  String get subErrorPurchase =>
      'The purchase couldn\'t be completed. Please try again.';

  @override
  String get subErrorVerify =>
      'Google Play recorded your payment, but we couldn\'t confirm it yet. Tap Restore purchase in a moment.';

  @override
  String subActiveUntil(DateTime date) {
    final intl.DateFormat dateDateFormat = intl.DateFormat.yMMMMd(localeName);
    final String dateString = dateDateFormat.format(date);

    return 'Subscription active until $dateString';
  }

  @override
  String subTrialUntil(DateTime date) {
    final intl.DateFormat dateDateFormat = intl.DateFormat.yMMMMd(localeName);
    final String dateString = dateDateFormat.format(date);

    return 'Free trial until $dateString';
  }

  @override
  String get subActive => 'Subscription active';

  @override
  String get updateTitle => 'Update ViajeOK';

  @override
  String get updateText =>
      'This version is no longer supported. Get the latest one on Google Play to keep using the app.';

  @override
  String get btnUpdate => 'Update';

  @override
  String get privacyPolicy => 'Privacy policy';

  @override
  String get settingsTitle => 'Settings';

  @override
  String get labelsTitle => 'Labels';

  @override
  String get labelsOn => 'On';

  @override
  String get labelsOff => 'Off';

  @override
  String get labelsHint =>
      'Your own phrases on top of the alert, emojis included. Each alert shows one at random.';

  @override
  String get labelsAccepted => 'Accepted alerts';

  @override
  String get labelsRejected => 'Rejected alerts';

  @override
  String get labelsAcceptedExample => 'E.g. This one\'s worth it! 🚀';

  @override
  String get labelsRejectedExample => 'E.g. Wait for the next one 😴';

  @override
  String get labelsAdd => 'Add text';

  @override
  String get labelsRemove => 'Remove';

  @override
  String labelsCount(int count, int max) {
    return '$count of $max';
  }

  @override
  String get supportMyTickets => 'My reports';

  @override
  String get supportTicketNewReply => 'New reply';

  @override
  String get supportTicketAnswered => 'Answered';

  @override
  String get supportTicketInReview => 'In review';

  @override
  String get supportTicketResolved => 'Resolved';

  @override
  String supportTicketDate(DateTime date) {
    final intl.DateFormat dateDateFormat = intl.DateFormat.yMMMd(localeName);
    final String dateString = dateDateFormat.format(date);

    return '$dateString';
  }

  @override
  String get supportTicketYourReport => 'Your report';

  @override
  String get supportTicketReplyFrom => 'ViajeOK team';

  @override
  String get supportTicketNoReply =>
      'No reply yet. We answer in 12 hours on average.';

  @override
  String get supportNewReplyTooltip => 'Support: you have a new reply';
}
