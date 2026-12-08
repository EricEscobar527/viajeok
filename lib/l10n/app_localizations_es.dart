// ignore: unused_import
import 'package:intl/intl.dart' as intl;

import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Spanish Castilian (`es`).
class AppLocalizationsEs extends AppLocalizations {
  AppLocalizationsEs([String locale = 'es']) : super(locale);

  @override
  String welcomeTitle(String appName) {
    return 'Bienvenido a\n$appName';
  }

  @override
  String get welcomeText =>
      'Te decimos al instante si una oferta de DiDi, Uber, Rappi o inDrive te conviene.';

  @override
  String get featureReadTitle =>
      'Lee cada oferta de DiDi, Uber, Rappi e inDrive';

  @override
  String get featureReadText =>
      'Precio, distancia y tiempo, sin que hagas nada';

  @override
  String get featureVerdictTitle => 'Verde o rojo al instante';

  @override
  String get featureVerdictText => 'Según los mínimos que tú defines';

  @override
  String get featureOverlayTitle => 'Sin salir de tu app';

  @override
  String get featureOverlayText => 'Un aviso pequeño encima de la oferta';

  @override
  String get btnStart => 'Empezar';

  @override
  String get supportTitle => 'Soporte';

  @override
  String get btnStartAnalysis => 'Iniciar análisis';

  @override
  String get btnStopAnalysis => 'Detener análisis';

  @override
  String get panelHintIdle =>
      'Después abre DiDi, Uber, Rappi o inDrive; te avisamos en cada oferta.';

  @override
  String get panelRunning => 'Analizando ofertas';

  @override
  String get panelHintRunning =>
      'Abre DiDi, Uber, Rappi o inDrive. Aquí te confirmamos cuando leamos tu primera oferta.';

  @override
  String get panelHintWorking => '✓ Funcionando: ya leímos tu primera oferta.';

  @override
  String get sampleAlertLabel => 'Ejemplo · así te saldrá en cada oferta';

  @override
  String get filtersTitle => 'Mis mínimos';

  @override
  String get filtersSubtitle =>
      'La oferta sale en verde si cumple todos los que actives.';

  @override
  String filtersActive(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count activos',
      one: '1 activo',
      zero: 'Ninguno activo',
    );
    return '$_temp0';
  }

  @override
  String get filterPerHour => 'Por hora';

  @override
  String get filterPerKm => 'Por km';

  @override
  String get filterMaxPickup => 'Pickup máx.';

  @override
  String get filterPerHourHint =>
      'Ganancia mínima por hora, contando el tiempo para recoger. No aplica en Rappi, que no muestra el tiempo.';

  @override
  String get filterPerKmHint =>
      'Ganancia mínima por km, contando los km para recoger.';

  @override
  String get filterMaxPickupHint =>
      'Distancia máxima que manejas sin cobrar para recoger. No aplica en Rappi.';

  @override
  String filterMaxPickupValue(String value) {
    return '$value km máx.';
  }

  @override
  String get filterOff => 'Apagado';

  @override
  String get dialogCancel => 'Ahora no';

  @override
  String get supportIssueLabel => '¿Qué problema tienes?';

  @override
  String get supportIssueWrongCalculation =>
      'Los cálculos se muestran incorrectos';

  @override
  String get supportIssueAlertNotShown =>
      'No sale la alerta en DiDi, Uber, Rappi o inDrive aunque ViajeOK está encendido';

  @override
  String get supportIssueOther => 'Otro problema';

  @override
  String get supportIssueRequired => 'Selecciona qué problema tienes';

  @override
  String get supportRideApp => '¿En qué app pasa?';

  @override
  String get supportRideAppOther => 'Otra';

  @override
  String get supportRideAppRequired => 'Selecciona la app';

  @override
  String get supportComment => 'Cuéntanos qué pasó (opcional)';

  @override
  String get supportCommentHint =>
      'Ej. me llegan ofertas de Uber y no sale nada';

  @override
  String get supportDiagnosticsNote =>
      'Con tu reporte enviamos el estado de ViajeOK en tu celular: si la lectura de pantalla y el análisis están activos, si la batería lo limita y qué apps de viaje tienes instaladas. Nunca enviamos datos de tus viajes.';

  @override
  String get supportPhoneModel => 'Modelo del celular';

  @override
  String get supportPhoneModelHint => 'Ej. Samsung Galaxy A54';

  @override
  String get supportScreenshots => 'Capturas de pantalla';

  @override
  String get supportAddScreenshot => 'Agregar';

  @override
  String get supportRemoveScreenshot => 'Quitar captura';

  @override
  String supportScreenshotsHint(int max) {
    return 'Hasta $max imágenes. Ayudan a encontrar el problema más rápido.';
  }

  @override
  String get supportEmail => 'Correo electrónico';

  @override
  String get supportEmailHint => 'tucorreo@ejemplo.com';

  @override
  String get supportEmailInvalid => 'Escribe un correo válido';

  @override
  String get supportDescription => '¿Qué problema tuviste?';

  @override
  String get supportDescriptionHint => 'Cuéntanos qué pasó';

  @override
  String get supportFieldRequired => 'Este campo es obligatorio';

  @override
  String get supportSend => 'Enviar';

  @override
  String get supportSending => 'Enviando…';

  @override
  String get supportSendError =>
      'No se pudo enviar. Revisa tu conexión e inténtalo de nuevo.';

  @override
  String get supportSentTitle => 'Estamos revisando la información';

  @override
  String get supportSentText =>
      'El tiempo promedio de respuesta es de 12 horas.';

  @override
  String get supportSentOk => 'Entendido';

  @override
  String supportFreeUntil(DateTime date) {
    final intl.DateFormat dateDateFormat = intl.DateFormat.yMMMMd(localeName);
    final String dateString = dateDateFormat.format(date);

    return 'ViajeOK es gratis hasta el $dateString.';
  }

  @override
  String supportPriceAfter(String prices) {
    return 'Después, la suscripción costará $prices.';
  }

  @override
  String get supportPricesDefault =>
      '\$90 al mes, \$200 cada 3 meses o \$500 al año';

  @override
  String get warnServiceOffTitle => 'Falta activar la lectura de pantalla';

  @override
  String get warnServiceOffText =>
      'Sin ella ViajeOK no puede ver tus ofertas. En Ajustes, busca ViajeOK en Accesibilidad (puede estar en «Aplicaciones instaladas» o «Servicios descargados») y actívalo.';

  @override
  String get warnServiceOffAction => 'Activar';

  @override
  String get warnServiceStoppedTitle =>
      'Tu celular detuvo la lectura de pantalla';

  @override
  String get warnServiceStoppedText =>
      'Está activada pero Android no la está ejecutando. En Accesibilidad, desactiva ViajeOK y vuelve a activarlo.';

  @override
  String get warnBatteryTitle => 'Tu celular puede apagar ViajeOK';

  @override
  String get warnBatteryText =>
      'Para ahorrar batería, tu celular puede detener ViajeOK y no te saldría la alerta. En Batería elige «Sin restricciones», y si ves «Inicio automático», actívalo.';

  @override
  String get warnBatteryDone => 'Ya lo hice';

  @override
  String get warnOpenSettings => 'Abrir ajustes';

  @override
  String get serviceOnTitle => 'Lectura de pantalla activa';

  @override
  String get serviceOnText =>
      'Si una app de banco no te deja entrar, desactívala aquí.';

  @override
  String get btnDisableService => 'Desactivar';

  @override
  String get dialogDisableServiceTitle => '¿Desactivar la Lectura de pantalla?';

  @override
  String get dialogDisableServiceText =>
      'Algunas apps de banco (como Nu) no abren mientras está activa. Al desactivarla también se detiene el análisis.\n\nPara volver a usarlo, presiona Iniciar análisis y actívala otra vez en Ajustes.';

  @override
  String get serviceDisabledNotice =>
      'Lectura de pantalla desactivada. Ya puedes abrir tu app de banco.';

  @override
  String supportSentFolio(String folio) {
    return 'Tu folio es $folio.';
  }

  @override
  String get supportSendRateLimited =>
      'Enviaste demasiados reportes. Intenta de nuevo más tarde.';

  @override
  String get supportSendInvalid =>
      'No se pudo enviar: revisa los datos y las imágenes.';

  @override
  String get supportImageFormat =>
      'Algunas imágenes no se agregaron: usa capturas JPG o PNG.';

  @override
  String get disclosureTitle => 'Antes de activar';

  @override
  String get disclosureIntro =>
      'ViajeOK usa el Servicio de Accesibilidad de Android para leer la información de las ofertas de viaje que aparecen en tu pantalla en Uber, DiDi, Rappi e inDrive.';

  @override
  String get disclosureDataTitle => 'Qué datos lee';

  @override
  String get disclosureDataText =>
      'Mientras el análisis está activo y Uber, DiDi, Rappi o inDrive están en pantalla, ViajeOK captura y procesa en tu teléfono la pantalla de esas apps para extraer los datos de la oferta de viaje: tarifa, distancia, tiempo estimado y zona de origen y destino. Todo lo demás que aparezca en la pantalla se descarta. No captura otras apps.';

  @override
  String get disclosureUseTitle => 'Para qué los usa';

  @override
  String get disclosureUseText =>
      'Para calcular al instante cuánto ganarías por kilómetro y mostrarte si el viaje te conviene según tus criterios. ViajeOK no acepta, rechaza ni toca nada en Uber, DiDi, Rappi o inDrive; la decisión siempre es tuya.';

  @override
  String get disclosureStorageTitle => 'Si se guardan o comparten';

  @override
  String get disclosureStorageText =>
      'La información se procesa en tu teléfono. No se envía a nuestros servidores ni se comparte con terceros. Los datos de las ofertas no se guardan: se descartan al cerrarse la oferta.';

  @override
  String get disclosureControlTitle => 'Cómo desactivarlo';

  @override
  String get disclosureControlText =>
      'Puedes desactivar el permiso en cualquier momento en Ajustes > Accesibilidad > ViajeOK. Si lo desactivas, la app deja de evaluar viajes.';

  @override
  String get disclosureAccept => 'Acepto';

  @override
  String get disclosureDecline => 'No acepto';

  @override
  String get subTitle => 'Suscripción ViajeOK';

  @override
  String get subSubtitle =>
      'Sigue sabiendo al instante si cada viaje te conviene.';

  @override
  String get subFeatureAnalysis => 'Alerta en cada oferta';

  @override
  String get subFeatureAnalysisText =>
      'Verde o roja sobre DiDi, Uber, Rappi e inDrive, según tus mínimos.';

  @override
  String get subFeatureFilters => 'Tus mínimos';

  @override
  String get subFeatureFiltersText => 'Por hora, por km y pickup máximo.';

  @override
  String get subFeatureCancel => 'Sin plazos forzosos';

  @override
  String get subFeatureCancelText =>
      'Cancela cuando quieras desde Google Play.';

  @override
  String subPricePerMonth(String price) {
    return '$price al mes';
  }

  @override
  String subTrialDays(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count días gratis',
      one: '1 día gratis',
    );
    return '$_temp0';
  }

  @override
  String subTrialWeeks(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count semanas gratis',
      one: '1 semana gratis',
    );
    return '$_temp0';
  }

  @override
  String subTrialMonths(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count meses gratis',
      one: '1 mes gratis',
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
    return 'Después, $price';
  }

  @override
  String get btnStartTrial => 'Empezar prueba gratis';

  @override
  String get btnSubscribe => 'Suscribirme';

  @override
  String get btnRestorePurchase => 'Restaurar compra';

  @override
  String get btnManageSubscription => 'Administrar';

  @override
  String get btnRetry => 'Reintentar';

  @override
  String get subRenewalNote =>
      'Se renueva automáticamente al terminar cada periodo (mes, 3 meses o año) hasta que la canceles. Cancela cuando quieras en Google Play › Pagos y suscripciones; si cancelas durante la prueba gratis, no se te cobra nada.';

  @override
  String get subUnavailable =>
      'No se pudo conectar con Google Play. Revisa tu conexión e intenta de nuevo.';

  @override
  String get subErrorPurchase =>
      'No se pudo completar la compra. Intenta de nuevo.';

  @override
  String get subErrorVerify =>
      'Google Play registró tu pago, pero aún no pudimos confirmarlo. Toca Restaurar compra en un momento.';

  @override
  String subActiveUntil(DateTime date) {
    final intl.DateFormat dateDateFormat = intl.DateFormat.yMMMMd(localeName);
    final String dateString = dateDateFormat.format(date);

    return 'Suscripción activa hasta el $dateString';
  }

  @override
  String subTrialUntil(DateTime date) {
    final intl.DateFormat dateDateFormat = intl.DateFormat.yMMMMd(localeName);
    final String dateString = dateDateFormat.format(date);

    return 'Prueba gratis hasta el $dateString';
  }

  @override
  String get subActive => 'Suscripción activa';

  @override
  String get updateTitle => 'Actualiza ViajeOK';

  @override
  String get updateText =>
      'Esta versión ya no es compatible. Descarga la más reciente en Google Play para seguir usando la app.';

  @override
  String get btnUpdate => 'Actualizar';

  @override
  String get privacyPolicy => 'Política de privacidad';

  @override
  String get settingsTitle => 'Configuración';

  @override
  String get labelsTitle => 'Etiquetas';

  @override
  String get labelsOn => 'Activo';

  @override
  String get labelsOff => 'Inactivo';

  @override
  String get labelsHint =>
      'Tus propias frases arriba de la alerta, emojis incluidos. En cada alerta sale una al azar.';

  @override
  String get labelsAccepted => 'Alertas aceptadas';

  @override
  String get labelsRejected => 'Alertas canceladas';

  @override
  String get labelsAcceptedExample => 'Ej. ¡Este sí conviene! 🚀';

  @override
  String get labelsRejectedExample => 'Ej. Mejor el que sigue 😴';

  @override
  String get labelsAdd => 'Agregar texto';

  @override
  String get labelsRemove => 'Quitar';

  @override
  String labelsCount(int count, int max) {
    return '$count de $max';
  }

  @override
  String get supportMyTickets => 'Mis reportes';

  @override
  String get supportTicketNewReply => 'Respuesta nueva';

  @override
  String get supportTicketAnswered => 'Respondido';

  @override
  String get supportTicketInReview => 'En revisión';

  @override
  String get supportTicketResolved => 'Resuelto';

  @override
  String supportTicketDate(DateTime date) {
    final intl.DateFormat dateDateFormat = intl.DateFormat.yMMMd(localeName);
    final String dateString = dateDateFormat.format(date);

    return '$dateString';
  }

  @override
  String get supportTicketYourReport => 'Tu reporte';

  @override
  String get supportTicketReplyFrom => 'Equipo ViajeOK';

  @override
  String get supportTicketNoReply =>
      'Aún no hay respuesta. El tiempo promedio de respuesta es de 12 horas.';

  @override
  String get supportNewReplyTooltip => 'Soporte: tienes una respuesta nueva';
}
