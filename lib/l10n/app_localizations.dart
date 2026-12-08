import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/intl.dart' as intl;

import 'app_localizations_en.dart';
import 'app_localizations_es.dart';

// ignore_for_file: type=lint

/// Callers can lookup localized strings with an instance of AppLocalizations
/// returned by `AppLocalizations.of(context)`.
///
/// Applications need to include `AppLocalizations.delegate()` in their app's
/// `localizationDelegates` list, and the locales they support in the app's
/// `supportedLocales` list. For example:
///
/// ```dart
/// import 'l10n/app_localizations.dart';
///
/// return MaterialApp(
///   localizationsDelegates: AppLocalizations.localizationsDelegates,
///   supportedLocales: AppLocalizations.supportedLocales,
///   home: MyApplicationHome(),
/// );
/// ```
///
/// ## Update pubspec.yaml
///
/// Please make sure to update your pubspec.yaml to include the following
/// packages:
///
/// ```yaml
/// dependencies:
///   # Internationalization support.
///   flutter_localizations:
///     sdk: flutter
///   intl: any # Use the pinned version from flutter_localizations
///
///   # Rest of dependencies
/// ```
///
/// ## iOS Applications
///
/// iOS applications define key application metadata, including supported
/// locales, in an Info.plist file that is built into the application bundle.
/// To configure the locales supported by your app, you’ll need to edit this
/// file.
///
/// First, open your project’s ios/Runner.xcworkspace Xcode workspace file.
/// Then, in the Project Navigator, open the Info.plist file under the Runner
/// project’s Runner folder.
///
/// Next, select the Information Property List item, select Add Item from the
/// Editor menu, then select Localizations from the pop-up menu.
///
/// Select and expand the newly-created Localizations item then, for each
/// locale your application supports, add a new item and select the locale
/// you wish to add from the pop-up menu in the Value field. This list should
/// be consistent with the languages listed in the AppLocalizations.supportedLocales
/// property.
abstract class AppLocalizations {
  AppLocalizations(String locale)
    : localeName = intl.Intl.canonicalizedLocale(locale.toString());

  final String localeName;

  static AppLocalizations of(BuildContext context) {
    return Localizations.of<AppLocalizations>(context, AppLocalizations)!;
  }

  static const LocalizationsDelegate<AppLocalizations> delegate =
      _AppLocalizationsDelegate();

  /// A list of this localizations delegate along with the default localizations
  /// delegates.
  ///
  /// Returns a list of localizations delegates containing this delegate along with
  /// GlobalMaterialLocalizations.delegate, GlobalCupertinoLocalizations.delegate,
  /// and GlobalWidgetsLocalizations.delegate.
  ///
  /// Additional delegates can be added by appending to this list in
  /// MaterialApp. This list does not have to be used at all if a custom list
  /// of delegates is preferred or required.
  static const List<LocalizationsDelegate<dynamic>> localizationsDelegates =
      <LocalizationsDelegate<dynamic>>[
        delegate,
        GlobalMaterialLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
      ];

  /// A list of this localizations delegate's supported locales.
  static const List<Locale> supportedLocales = <Locale>[
    Locale('en'),
    Locale('es'),
  ];

  /// No description provided for @welcomeTitle.
  ///
  /// In es, this message translates to:
  /// **'Bienvenido a\n{appName}'**
  String welcomeTitle(String appName);

  /// No description provided for @welcomeText.
  ///
  /// In es, this message translates to:
  /// **'Te decimos al instante si una oferta de DiDi, Uber, Rappi o inDrive te conviene.'**
  String get welcomeText;

  /// No description provided for @featureReadTitle.
  ///
  /// In es, this message translates to:
  /// **'Lee cada oferta de DiDi, Uber, Rappi e inDrive'**
  String get featureReadTitle;

  /// No description provided for @featureReadText.
  ///
  /// In es, this message translates to:
  /// **'Precio, distancia y tiempo, sin que hagas nada'**
  String get featureReadText;

  /// No description provided for @featureVerdictTitle.
  ///
  /// In es, this message translates to:
  /// **'Verde o rojo al instante'**
  String get featureVerdictTitle;

  /// No description provided for @featureVerdictText.
  ///
  /// In es, this message translates to:
  /// **'Según los mínimos que tú defines'**
  String get featureVerdictText;

  /// No description provided for @featureOverlayTitle.
  ///
  /// In es, this message translates to:
  /// **'Sin salir de tu app'**
  String get featureOverlayTitle;

  /// No description provided for @featureOverlayText.
  ///
  /// In es, this message translates to:
  /// **'Un aviso pequeño encima de la oferta'**
  String get featureOverlayText;

  /// No description provided for @btnStart.
  ///
  /// In es, this message translates to:
  /// **'Empezar'**
  String get btnStart;

  /// No description provided for @supportTitle.
  ///
  /// In es, this message translates to:
  /// **'Soporte'**
  String get supportTitle;

  /// No description provided for @btnStartAnalysis.
  ///
  /// In es, this message translates to:
  /// **'Iniciar análisis'**
  String get btnStartAnalysis;

  /// No description provided for @btnStopAnalysis.
  ///
  /// In es, this message translates to:
  /// **'Detener análisis'**
  String get btnStopAnalysis;

  /// No description provided for @panelHintIdle.
  ///
  /// In es, this message translates to:
  /// **'Después abre DiDi, Uber, Rappi o inDrive; te avisamos en cada oferta.'**
  String get panelHintIdle;

  /// No description provided for @panelRunning.
  ///
  /// In es, this message translates to:
  /// **'Analizando ofertas'**
  String get panelRunning;

  /// No description provided for @panelHintRunning.
  ///
  /// In es, this message translates to:
  /// **'Abre DiDi, Uber, Rappi o inDrive. Aquí te confirmamos cuando leamos tu primera oferta.'**
  String get panelHintRunning;

  /// No description provided for @panelHintWorking.
  ///
  /// In es, this message translates to:
  /// **'✓ Funcionando: ya leímos tu primera oferta.'**
  String get panelHintWorking;

  /// No description provided for @sampleAlertLabel.
  ///
  /// In es, this message translates to:
  /// **'Ejemplo · así te saldrá en cada oferta'**
  String get sampleAlertLabel;

  /// No description provided for @filtersTitle.
  ///
  /// In es, this message translates to:
  /// **'Mis mínimos'**
  String get filtersTitle;

  /// No description provided for @filtersSubtitle.
  ///
  /// In es, this message translates to:
  /// **'La oferta sale en verde si cumple todos los que actives.'**
  String get filtersSubtitle;

  /// No description provided for @filtersActive.
  ///
  /// In es, this message translates to:
  /// **'{count, plural, =0{Ninguno activo} =1{1 activo} other{{count} activos}}'**
  String filtersActive(int count);

  /// No description provided for @filterPerHour.
  ///
  /// In es, this message translates to:
  /// **'Por hora'**
  String get filterPerHour;

  /// No description provided for @filterPerKm.
  ///
  /// In es, this message translates to:
  /// **'Por km'**
  String get filterPerKm;

  /// No description provided for @filterMaxPickup.
  ///
  /// In es, this message translates to:
  /// **'Pickup máx.'**
  String get filterMaxPickup;

  /// No description provided for @filterPerHourHint.
  ///
  /// In es, this message translates to:
  /// **'Ganancia mínima por hora, contando el tiempo para recoger. No aplica en Rappi, que no muestra el tiempo.'**
  String get filterPerHourHint;

  /// No description provided for @filterPerKmHint.
  ///
  /// In es, this message translates to:
  /// **'Ganancia mínima por km, contando los km para recoger.'**
  String get filterPerKmHint;

  /// No description provided for @filterMaxPickupHint.
  ///
  /// In es, this message translates to:
  /// **'Distancia máxima que manejas sin cobrar para recoger. No aplica en Rappi.'**
  String get filterMaxPickupHint;

  /// No description provided for @filterMaxPickupValue.
  ///
  /// In es, this message translates to:
  /// **'{value} km máx.'**
  String filterMaxPickupValue(String value);

  /// No description provided for @filterOff.
  ///
  /// In es, this message translates to:
  /// **'Apagado'**
  String get filterOff;

  /// No description provided for @dialogCancel.
  ///
  /// In es, this message translates to:
  /// **'Ahora no'**
  String get dialogCancel;

  /// No description provided for @supportIssueLabel.
  ///
  /// In es, this message translates to:
  /// **'¿Qué problema tienes?'**
  String get supportIssueLabel;

  /// No description provided for @supportIssueWrongCalculation.
  ///
  /// In es, this message translates to:
  /// **'Los cálculos se muestran incorrectos'**
  String get supportIssueWrongCalculation;

  /// No description provided for @supportIssueAlertNotShown.
  ///
  /// In es, this message translates to:
  /// **'No sale la alerta en DiDi, Uber, Rappi o inDrive aunque ViajeOK está encendido'**
  String get supportIssueAlertNotShown;

  /// No description provided for @supportIssueOther.
  ///
  /// In es, this message translates to:
  /// **'Otro problema'**
  String get supportIssueOther;

  /// No description provided for @supportIssueRequired.
  ///
  /// In es, this message translates to:
  /// **'Selecciona qué problema tienes'**
  String get supportIssueRequired;

  /// No description provided for @supportRideApp.
  ///
  /// In es, this message translates to:
  /// **'¿En qué app pasa?'**
  String get supportRideApp;

  /// No description provided for @supportRideAppOther.
  ///
  /// In es, this message translates to:
  /// **'Otra'**
  String get supportRideAppOther;

  /// No description provided for @supportRideAppRequired.
  ///
  /// In es, this message translates to:
  /// **'Selecciona la app'**
  String get supportRideAppRequired;

  /// No description provided for @supportComment.
  ///
  /// In es, this message translates to:
  /// **'Cuéntanos qué pasó (opcional)'**
  String get supportComment;

  /// No description provided for @supportCommentHint.
  ///
  /// In es, this message translates to:
  /// **'Ej. me llegan ofertas de Uber y no sale nada'**
  String get supportCommentHint;

  /// No description provided for @supportDiagnosticsNote.
  ///
  /// In es, this message translates to:
  /// **'Con tu reporte enviamos el estado de ViajeOK en tu celular: si la lectura de pantalla y el análisis están activos, si la batería lo limita y qué apps de viaje tienes instaladas. Nunca enviamos datos de tus viajes.'**
  String get supportDiagnosticsNote;

  /// No description provided for @supportPhoneModel.
  ///
  /// In es, this message translates to:
  /// **'Modelo del celular'**
  String get supportPhoneModel;

  /// No description provided for @supportPhoneModelHint.
  ///
  /// In es, this message translates to:
  /// **'Ej. Samsung Galaxy A54'**
  String get supportPhoneModelHint;

  /// No description provided for @supportScreenshots.
  ///
  /// In es, this message translates to:
  /// **'Capturas de pantalla'**
  String get supportScreenshots;

  /// No description provided for @supportAddScreenshot.
  ///
  /// In es, this message translates to:
  /// **'Agregar'**
  String get supportAddScreenshot;

  /// No description provided for @supportRemoveScreenshot.
  ///
  /// In es, this message translates to:
  /// **'Quitar captura'**
  String get supportRemoveScreenshot;

  /// No description provided for @supportScreenshotsHint.
  ///
  /// In es, this message translates to:
  /// **'Hasta {max} imágenes. Ayudan a encontrar el problema más rápido.'**
  String supportScreenshotsHint(int max);

  /// No description provided for @supportEmail.
  ///
  /// In es, this message translates to:
  /// **'Correo electrónico'**
  String get supportEmail;

  /// No description provided for @supportEmailHint.
  ///
  /// In es, this message translates to:
  /// **'tucorreo@ejemplo.com'**
  String get supportEmailHint;

  /// No description provided for @supportEmailInvalid.
  ///
  /// In es, this message translates to:
  /// **'Escribe un correo válido'**
  String get supportEmailInvalid;

  /// No description provided for @supportDescription.
  ///
  /// In es, this message translates to:
  /// **'¿Qué problema tuviste?'**
  String get supportDescription;

  /// No description provided for @supportDescriptionHint.
  ///
  /// In es, this message translates to:
  /// **'Cuéntanos qué pasó'**
  String get supportDescriptionHint;

  /// No description provided for @supportFieldRequired.
  ///
  /// In es, this message translates to:
  /// **'Este campo es obligatorio'**
  String get supportFieldRequired;

  /// No description provided for @supportSend.
  ///
  /// In es, this message translates to:
  /// **'Enviar'**
  String get supportSend;

  /// No description provided for @supportSending.
  ///
  /// In es, this message translates to:
  /// **'Enviando…'**
  String get supportSending;

  /// No description provided for @supportSendError.
  ///
  /// In es, this message translates to:
  /// **'No se pudo enviar. Revisa tu conexión e inténtalo de nuevo.'**
  String get supportSendError;

  /// No description provided for @supportSentTitle.
  ///
  /// In es, this message translates to:
  /// **'Estamos revisando la información'**
  String get supportSentTitle;

  /// No description provided for @supportSentText.
  ///
  /// In es, this message translates to:
  /// **'El tiempo promedio de respuesta es de 12 horas.'**
  String get supportSentText;

  /// No description provided for @supportSentOk.
  ///
  /// In es, this message translates to:
  /// **'Entendido'**
  String get supportSentOk;

  /// No description provided for @supportFreeUntil.
  ///
  /// In es, this message translates to:
  /// **'ViajeOK es gratis hasta el {date}.'**
  String supportFreeUntil(DateTime date);

  /// No description provided for @supportPriceAfter.
  ///
  /// In es, this message translates to:
  /// **'Después, la suscripción costará {prices}.'**
  String supportPriceAfter(String prices);

  /// No description provided for @supportPricesDefault.
  ///
  /// In es, this message translates to:
  /// **'\$90 al mes, \$200 cada 3 meses o \$500 al año'**
  String get supportPricesDefault;

  /// No description provided for @warnServiceOffTitle.
  ///
  /// In es, this message translates to:
  /// **'Falta activar la lectura de pantalla'**
  String get warnServiceOffTitle;

  /// No description provided for @warnServiceOffText.
  ///
  /// In es, this message translates to:
  /// **'Sin ella ViajeOK no puede ver tus ofertas. En Ajustes, busca ViajeOK en Accesibilidad (puede estar en «Aplicaciones instaladas» o «Servicios descargados») y actívalo.'**
  String get warnServiceOffText;

  /// No description provided for @warnServiceOffAction.
  ///
  /// In es, this message translates to:
  /// **'Activar'**
  String get warnServiceOffAction;

  /// No description provided for @warnServiceStoppedTitle.
  ///
  /// In es, this message translates to:
  /// **'Tu celular detuvo la lectura de pantalla'**
  String get warnServiceStoppedTitle;

  /// No description provided for @warnServiceStoppedText.
  ///
  /// In es, this message translates to:
  /// **'Está activada pero Android no la está ejecutando. En Accesibilidad, desactiva ViajeOK y vuelve a activarlo.'**
  String get warnServiceStoppedText;

  /// No description provided for @warnBatteryTitle.
  ///
  /// In es, this message translates to:
  /// **'Tu celular puede apagar ViajeOK'**
  String get warnBatteryTitle;

  /// No description provided for @warnBatteryText.
  ///
  /// In es, this message translates to:
  /// **'Para ahorrar batería, tu celular puede detener ViajeOK y no te saldría la alerta. En Batería elige «Sin restricciones», y si ves «Inicio automático», actívalo.'**
  String get warnBatteryText;

  /// No description provided for @warnBatteryDone.
  ///
  /// In es, this message translates to:
  /// **'Ya lo hice'**
  String get warnBatteryDone;

  /// No description provided for @warnOpenSettings.
  ///
  /// In es, this message translates to:
  /// **'Abrir ajustes'**
  String get warnOpenSettings;

  /// No description provided for @serviceOnTitle.
  ///
  /// In es, this message translates to:
  /// **'Lectura de pantalla activa'**
  String get serviceOnTitle;

  /// No description provided for @serviceOnText.
  ///
  /// In es, this message translates to:
  /// **'Si una app de banco no te deja entrar, desactívala aquí.'**
  String get serviceOnText;

  /// No description provided for @btnDisableService.
  ///
  /// In es, this message translates to:
  /// **'Desactivar'**
  String get btnDisableService;

  /// No description provided for @dialogDisableServiceTitle.
  ///
  /// In es, this message translates to:
  /// **'¿Desactivar la Lectura de pantalla?'**
  String get dialogDisableServiceTitle;

  /// No description provided for @dialogDisableServiceText.
  ///
  /// In es, this message translates to:
  /// **'Algunas apps de banco (como Nu) no abren mientras está activa. Al desactivarla también se detiene el análisis.\n\nPara volver a usarlo, presiona Iniciar análisis y actívala otra vez en Ajustes.'**
  String get dialogDisableServiceText;

  /// No description provided for @serviceDisabledNotice.
  ///
  /// In es, this message translates to:
  /// **'Lectura de pantalla desactivada. Ya puedes abrir tu app de banco.'**
  String get serviceDisabledNotice;

  /// No description provided for @supportSentFolio.
  ///
  /// In es, this message translates to:
  /// **'Tu folio es {folio}.'**
  String supportSentFolio(String folio);

  /// No description provided for @supportSendRateLimited.
  ///
  /// In es, this message translates to:
  /// **'Enviaste demasiados reportes. Intenta de nuevo más tarde.'**
  String get supportSendRateLimited;

  /// No description provided for @supportSendInvalid.
  ///
  /// In es, this message translates to:
  /// **'No se pudo enviar: revisa los datos y las imágenes.'**
  String get supportSendInvalid;

  /// No description provided for @supportImageFormat.
  ///
  /// In es, this message translates to:
  /// **'Algunas imágenes no se agregaron: usa capturas JPG o PNG.'**
  String get supportImageFormat;

  /// No description provided for @disclosureTitle.
  ///
  /// In es, this message translates to:
  /// **'Antes de activar'**
  String get disclosureTitle;

  /// No description provided for @disclosureIntro.
  ///
  /// In es, this message translates to:
  /// **'ViajeOK usa el Servicio de Accesibilidad de Android para leer la información de las ofertas de viaje que aparecen en tu pantalla en Uber, DiDi, Rappi e inDrive.'**
  String get disclosureIntro;

  /// No description provided for @disclosureDataTitle.
  ///
  /// In es, this message translates to:
  /// **'Qué datos lee'**
  String get disclosureDataTitle;

  /// No description provided for @disclosureDataText.
  ///
  /// In es, this message translates to:
  /// **'Mientras el análisis está activo y Uber, DiDi, Rappi o inDrive están en pantalla, ViajeOK captura y procesa en tu teléfono la pantalla de esas apps para extraer los datos de la oferta de viaje: tarifa, distancia, tiempo estimado y zona de origen y destino. Todo lo demás que aparezca en la pantalla se descarta. No captura otras apps.'**
  String get disclosureDataText;

  /// No description provided for @disclosureUseTitle.
  ///
  /// In es, this message translates to:
  /// **'Para qué los usa'**
  String get disclosureUseTitle;

  /// No description provided for @disclosureUseText.
  ///
  /// In es, this message translates to:
  /// **'Para calcular al instante cuánto ganarías por kilómetro y mostrarte si el viaje te conviene según tus criterios. ViajeOK no acepta, rechaza ni toca nada en Uber, DiDi, Rappi o inDrive; la decisión siempre es tuya.'**
  String get disclosureUseText;

  /// No description provided for @disclosureStorageTitle.
  ///
  /// In es, this message translates to:
  /// **'Si se guardan o comparten'**
  String get disclosureStorageTitle;

  /// No description provided for @disclosureStorageText.
  ///
  /// In es, this message translates to:
  /// **'La información se procesa en tu teléfono. No se envía a nuestros servidores ni se comparte con terceros. Los datos de las ofertas no se guardan: se descartan al cerrarse la oferta.'**
  String get disclosureStorageText;

  /// No description provided for @disclosureControlTitle.
  ///
  /// In es, this message translates to:
  /// **'Cómo desactivarlo'**
  String get disclosureControlTitle;

  /// No description provided for @disclosureControlText.
  ///
  /// In es, this message translates to:
  /// **'Puedes desactivar el permiso en cualquier momento en Ajustes > Accesibilidad > ViajeOK. Si lo desactivas, la app deja de evaluar viajes.'**
  String get disclosureControlText;

  /// No description provided for @disclosureAccept.
  ///
  /// In es, this message translates to:
  /// **'Acepto'**
  String get disclosureAccept;

  /// No description provided for @disclosureDecline.
  ///
  /// In es, this message translates to:
  /// **'No acepto'**
  String get disclosureDecline;

  /// No description provided for @subTitle.
  ///
  /// In es, this message translates to:
  /// **'Suscripción ViajeOK'**
  String get subTitle;

  /// No description provided for @subSubtitle.
  ///
  /// In es, this message translates to:
  /// **'Sigue sabiendo al instante si cada viaje te conviene.'**
  String get subSubtitle;

  /// No description provided for @subFeatureAnalysis.
  ///
  /// In es, this message translates to:
  /// **'Alerta en cada oferta'**
  String get subFeatureAnalysis;

  /// No description provided for @subFeatureAnalysisText.
  ///
  /// In es, this message translates to:
  /// **'Verde o roja sobre DiDi, Uber, Rappi e inDrive, según tus mínimos.'**
  String get subFeatureAnalysisText;

  /// No description provided for @subFeatureFilters.
  ///
  /// In es, this message translates to:
  /// **'Tus mínimos'**
  String get subFeatureFilters;

  /// No description provided for @subFeatureFiltersText.
  ///
  /// In es, this message translates to:
  /// **'Por hora, por km y pickup máximo.'**
  String get subFeatureFiltersText;

  /// No description provided for @subFeatureCancel.
  ///
  /// In es, this message translates to:
  /// **'Sin plazos forzosos'**
  String get subFeatureCancel;

  /// No description provided for @subFeatureCancelText.
  ///
  /// In es, this message translates to:
  /// **'Cancela cuando quieras desde Google Play.'**
  String get subFeatureCancelText;

  /// No description provided for @subPricePerMonth.
  ///
  /// In es, this message translates to:
  /// **'{price} al mes'**
  String subPricePerMonth(String price);

  /// No description provided for @subTrialDays.
  ///
  /// In es, this message translates to:
  /// **'{count, plural, =1{1 día gratis} other{{count} días gratis}}'**
  String subTrialDays(int count);

  /// No description provided for @subTrialWeeks.
  ///
  /// In es, this message translates to:
  /// **'{count, plural, =1{1 semana gratis} other{{count} semanas gratis}}'**
  String subTrialWeeks(int count);

  /// No description provided for @subTrialMonths.
  ///
  /// In es, this message translates to:
  /// **'{count, plural, =1{1 mes gratis} other{{count} meses gratis}}'**
  String subTrialMonths(int count);

  /// No description provided for @subPlanMonthly.
  ///
  /// In es, this message translates to:
  /// **'Mensual'**
  String get subPlanMonthly;

  /// No description provided for @subPlanQuarterly.
  ///
  /// In es, this message translates to:
  /// **'Trimestral'**
  String get subPlanQuarterly;

  /// No description provided for @subPlanYearly.
  ///
  /// In es, this message translates to:
  /// **'Anual'**
  String get subPlanYearly;

  /// No description provided for @subPlanMonths.
  ///
  /// In es, this message translates to:
  /// **'{count} meses'**
  String subPlanMonths(int count);

  /// No description provided for @subPriceEveryMonths.
  ///
  /// In es, this message translates to:
  /// **'{price} cada {count} meses'**
  String subPriceEveryMonths(String price, int count);

  /// No description provided for @subPricePerYear.
  ///
  /// In es, this message translates to:
  /// **'{price} al año'**
  String subPricePerYear(String price);

  /// No description provided for @subSave.
  ///
  /// In es, this message translates to:
  /// **'Ahorras {percent}%'**
  String subSave(int percent);

  /// No description provided for @subTrialThen.
  ///
  /// In es, this message translates to:
  /// **'Después, {price}'**
  String subTrialThen(String price);

  /// No description provided for @btnStartTrial.
  ///
  /// In es, this message translates to:
  /// **'Empezar prueba gratis'**
  String get btnStartTrial;

  /// No description provided for @btnSubscribe.
  ///
  /// In es, this message translates to:
  /// **'Suscribirme'**
  String get btnSubscribe;

  /// No description provided for @btnRestorePurchase.
  ///
  /// In es, this message translates to:
  /// **'Restaurar compra'**
  String get btnRestorePurchase;

  /// No description provided for @btnManageSubscription.
  ///
  /// In es, this message translates to:
  /// **'Administrar'**
  String get btnManageSubscription;

  /// No description provided for @btnRetry.
  ///
  /// In es, this message translates to:
  /// **'Reintentar'**
  String get btnRetry;

  /// No description provided for @subRenewalNote.
  ///
  /// In es, this message translates to:
  /// **'Se renueva automáticamente al terminar cada periodo (mes, 3 meses o año) hasta que la canceles. Cancela cuando quieras en Google Play › Pagos y suscripciones; si cancelas durante la prueba gratis, no se te cobra nada.'**
  String get subRenewalNote;

  /// No description provided for @subUnavailable.
  ///
  /// In es, this message translates to:
  /// **'No se pudo conectar con Google Play. Revisa tu conexión e intenta de nuevo.'**
  String get subUnavailable;

  /// No description provided for @subErrorPurchase.
  ///
  /// In es, this message translates to:
  /// **'No se pudo completar la compra. Intenta de nuevo.'**
  String get subErrorPurchase;

  /// No description provided for @subErrorVerify.
  ///
  /// In es, this message translates to:
  /// **'Google Play registró tu pago, pero aún no pudimos confirmarlo. Toca Restaurar compra en un momento.'**
  String get subErrorVerify;

  /// No description provided for @subActiveUntil.
  ///
  /// In es, this message translates to:
  /// **'Suscripción activa hasta el {date}'**
  String subActiveUntil(DateTime date);

  /// No description provided for @subTrialUntil.
  ///
  /// In es, this message translates to:
  /// **'Prueba gratis hasta el {date}'**
  String subTrialUntil(DateTime date);

  /// No description provided for @subActive.
  ///
  /// In es, this message translates to:
  /// **'Suscripción activa'**
  String get subActive;

  /// No description provided for @updateTitle.
  ///
  /// In es, this message translates to:
  /// **'Actualiza ViajeOK'**
  String get updateTitle;

  /// No description provided for @updateText.
  ///
  /// In es, this message translates to:
  /// **'Esta versión ya no es compatible. Descarga la más reciente en Google Play para seguir usando la app.'**
  String get updateText;

  /// No description provided for @btnUpdate.
  ///
  /// In es, this message translates to:
  /// **'Actualizar'**
  String get btnUpdate;

  /// No description provided for @privacyPolicy.
  ///
  /// In es, this message translates to:
  /// **'Política de privacidad'**
  String get privacyPolicy;

  /// No description provided for @settingsTitle.
  ///
  /// In es, this message translates to:
  /// **'Configuración'**
  String get settingsTitle;

  /// No description provided for @labelsTitle.
  ///
  /// In es, this message translates to:
  /// **'Etiquetas'**
  String get labelsTitle;

  /// No description provided for @labelsOn.
  ///
  /// In es, this message translates to:
  /// **'Activo'**
  String get labelsOn;

  /// No description provided for @labelsOff.
  ///
  /// In es, this message translates to:
  /// **'Inactivo'**
  String get labelsOff;

  /// No description provided for @labelsHint.
  ///
  /// In es, this message translates to:
  /// **'Tus propias frases arriba de la alerta, emojis incluidos. En cada alerta sale una al azar.'**
  String get labelsHint;

  /// No description provided for @labelsAccepted.
  ///
  /// In es, this message translates to:
  /// **'Alertas aceptadas'**
  String get labelsAccepted;

  /// No description provided for @labelsRejected.
  ///
  /// In es, this message translates to:
  /// **'Alertas canceladas'**
  String get labelsRejected;

  /// No description provided for @labelsAcceptedExample.
  ///
  /// In es, this message translates to:
  /// **'Ej. ¡Este sí conviene! 🚀'**
  String get labelsAcceptedExample;

  /// No description provided for @labelsRejectedExample.
  ///
  /// In es, this message translates to:
  /// **'Ej. Mejor el que sigue 😴'**
  String get labelsRejectedExample;

  /// No description provided for @labelsAdd.
  ///
  /// In es, this message translates to:
  /// **'Agregar texto'**
  String get labelsAdd;

  /// No description provided for @labelsRemove.
  ///
  /// In es, this message translates to:
  /// **'Quitar'**
  String get labelsRemove;

  /// No description provided for @labelsCount.
  ///
  /// In es, this message translates to:
  /// **'{count} de {max}'**
  String labelsCount(int count, int max);

  /// No description provided for @supportMyTickets.
  ///
  /// In es, this message translates to:
  /// **'Mis reportes'**
  String get supportMyTickets;

  /// No description provided for @supportTicketNewReply.
  ///
  /// In es, this message translates to:
  /// **'Respuesta nueva'**
  String get supportTicketNewReply;

  /// No description provided for @supportTicketAnswered.
  ///
  /// In es, this message translates to:
  /// **'Respondido'**
  String get supportTicketAnswered;

  /// No description provided for @supportTicketInReview.
  ///
  /// In es, this message translates to:
  /// **'En revisión'**
  String get supportTicketInReview;

  /// No description provided for @supportTicketResolved.
  ///
  /// In es, this message translates to:
  /// **'Resuelto'**
  String get supportTicketResolved;

  /// No description provided for @supportTicketDate.
  ///
  /// In es, this message translates to:
  /// **'{date}'**
  String supportTicketDate(DateTime date);

  /// No description provided for @supportTicketYourReport.
  ///
  /// In es, this message translates to:
  /// **'Tu reporte'**
  String get supportTicketYourReport;

  /// No description provided for @supportTicketReplyFrom.
  ///
  /// In es, this message translates to:
  /// **'Equipo ViajeOK'**
  String get supportTicketReplyFrom;

  /// No description provided for @supportTicketNoReply.
  ///
  /// In es, this message translates to:
  /// **'Aún no hay respuesta. El tiempo promedio de respuesta es de 12 horas.'**
  String get supportTicketNoReply;

  /// No description provided for @supportNewReplyTooltip.
  ///
  /// In es, this message translates to:
  /// **'Soporte: tienes una respuesta nueva'**
  String get supportNewReplyTooltip;
}

class _AppLocalizationsDelegate
    extends LocalizationsDelegate<AppLocalizations> {
  const _AppLocalizationsDelegate();

  @override
  Future<AppLocalizations> load(Locale locale) {
    return SynchronousFuture<AppLocalizations>(lookupAppLocalizations(locale));
  }

  @override
  bool isSupported(Locale locale) =>
      <String>['en', 'es'].contains(locale.languageCode);

  @override
  bool shouldReload(_AppLocalizationsDelegate old) => false;
}

AppLocalizations lookupAppLocalizations(Locale locale) {
  // Lookup logic when only language code is specified.
  switch (locale.languageCode) {
    case 'en':
      return AppLocalizationsEn();
    case 'es':
      return AppLocalizationsEs();
  }

  throw FlutterError(
    'AppLocalizations.delegate failed to load unsupported locale "$locale". This is likely '
    'an issue with the localizations generation tool. Please file an issue '
    'on GitHub with a reproducible sample app and the gen-l10n configuration '
    'that was used.',
  );
}
