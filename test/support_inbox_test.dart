import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:viajeok/data/app_prefs.dart';
import 'package:viajeok/data/support_api.dart';
import 'package:viajeok/l10n/app_localizations.dart';
import 'package:viajeok/support/support_inbox.dart';
import 'package:viajeok/support/support_screen.dart';

class _ListApi implements SupportApi {
  _ListApi(this.threads);

  List<SupportThread> threads;
  int calls = 0;

  @override
  Future<SupportReceipt> submit(SupportTicket ticket) async =>
      const SupportReceipt();

  @override
  Future<List<SupportThread>> myTickets(String installId) async {
    calls++;
    return threads;
  }
}

SupportThread _thread(String folio, {DateTime? replyAt}) => SupportThread(
  folio: folio,
  status: 'en_proceso',
  replies: [
    if (replyAt != null) SupportReply(body: 'Hola', createdAt: replyAt),
  ],
);

void main() {
  test('lists this install\'s reports, newest first, with replies', () async {
    late Uri asked;
    final api = HttpSupportApi(
      Uri.parse('https://example.test/api'),
      token: 't',
      client: MockClient((request) async {
        asked = request.url;
        expect(request.headers['Authorization'], 'Bearer t');
        return http.Response(
          jsonEncode({
            'tickets': [
              {
                'folio': 'SOP-000001',
                'status': 'resuelto',
                'created_at': '2026-12-01T10:00:00Z',
                'message': 'No sale\n\nApp de viajes: DiDi',
                'replies': [
                  {'body': 'Ya quedó', 'created_at': '2026-12-02T10:00:00Z'},
                ],
              },
              {
                'folio': 'SOP-000002',
                'status': 'nuevo',
                'created_at': '2026-12-05T10:00:00Z',
              },
            ],
          }),
          200,
          headers: {'content-type': 'application/json; charset=utf-8'},
        );
      }),
    );

    final threads = await api.myTickets('abc');

    expect(asked.path, '/api/support/tickets');
    expect(asked.queryParameters['install_id'], 'abc');
    expect(threads.map((t) => t.folio), ['SOP-000002', 'SOP-000001']);
    expect(threads.last.resolved, isTrue);
    expect(threads.last.replies.single.body, 'Ya quedó');
    expect(threads.first.replies, isEmpty);
    expect(threads.first.resolved, isFalse);
  });

  test('also accepts a bare list', () async {
    final api = HttpSupportApi(
      Uri.parse('https://example.test/api'),
      token: 't',
      client: MockClient(
        (_) async => http.Response(
          jsonEncode([
            {'folio': 'SOP-000003', 'status': 'nuevo'},
          ]),
          200,
        ),
      ),
    );
    expect((await api.myTickets('abc')).single.folio, 'SOP-000003');
  });

  test('a backend without the endpoint is an error, not an empty list', () {
    final api = HttpSupportApi(
      Uri.parse('https://example.test/api'),
      token: 't',
      client: MockClient((_) async => http.Response('Not Found', 404)),
    );
    expect(api.myTickets('abc'), throwsA(isA<SupportApiException>()));
  });

  test('shows only what the user wrote, not the app or diagnostics', () {
    const thread = SupportThread(
      folio: 'SOP-1',
      status: 'nuevo',
      message:
          'No sale en Uber\n\nDesde ayer\n\nApp de viajes: Uber\n\n'
          '--- Diagnóstico automático ---\nLectura de pantalla activada: sí',
    );
    expect(thread.userText, 'No sale en Uber\n\nDesde ayer');
    const onlyApp = SupportThread(
      folio: 'SOP-2',
      status: 'nuevo',
      message: 'App de viajes: DiDi\n\n--- Diagnóstico automático ---',
    );
    expect(onlyApp.userText, isNull);
  });

  testWidgets('Soporte lists the reports and opens the team\'s reply', (
    tester,
  ) async {
    SharedPreferences.setMockInitialValues({});
    final prefs = await AppPrefs.load();
    await prefs.setSupportTicketSent();
    final inbox = SupportInbox(
      prefs: prefs,
      api: _ListApi([
        SupportThread(
          folio: 'SOP-000040',
          status: 'en_proceso',
          createdAt: DateTime(2026, 12, 6),
          message: 'No sale la alerta\n\nApp de viajes: DiDi',
          replies: [
            SupportReply(
              body: 'Activa la batería sin restricciones.',
              createdAt: DateTime(2026, 12, 7),
            ),
          ],
        ),
      ]),
    );
    await tester.pumpWidget(
      MaterialApp(
        locale: const Locale('es'),
        supportedLocales: AppLocalizations.supportedLocales,
        localizationsDelegates: const [
          ...AppLocalizations.localizationsDelegates,
          GlobalMaterialLocalizations.delegate,
        ],
        home: SupportScreen(inbox: inbox),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('SOP-000040'), findsOneWidget);
    expect(find.text('Respuesta nueva'), findsOneWidget);
    // Opening Soporte counts as seen: no dot on (?) afterwards.
    expect(inbox.hasNewReply, isFalse);

    await tester.tap(find.text('SOP-000040'));
    await tester.pumpAndSettle();
    expect(find.text('No sale la alerta'), findsOneWidget);
    expect(find.textContaining('App de viajes'), findsNothing);
    expect(find.text('Activa la batería sin restricciones.'), findsOneWidget);
  });

  group('SupportInbox', () {
    late AppPrefs prefs;

    setUp(() async {
      SharedPreferences.setMockInitialValues({});
      prefs = await AppPrefs.load();
    });

    test('asks nothing until a report was sent', () async {
      final api = _ListApi([_thread('SOP-1')]);
      final inbox = SupportInbox(prefs: prefs, api: api);
      await inbox.refresh();
      expect(api.calls, 0);
      expect(inbox.threads, isEmpty);

      await prefs.setSupportTicketSent();
      await inbox.refresh();
      expect(api.calls, 1);
      expect(inbox.threads.single.folio, 'SOP-1');
    });

    test('a reply is new until Soporte is opened', () async {
      await prefs.setSupportTicketSent();
      final api = _ListApi([_thread('SOP-1', replyAt: DateTime(2026, 12, 2))]);
      final inbox = SupportInbox(prefs: prefs, api: api);
      await inbox.refresh();
      expect(inbox.hasNewReply, isTrue);

      await inbox.markSeen();
      expect(inbox.hasNewReply, isFalse);

      api.threads = [_thread('SOP-1', replyAt: DateTime(2026, 12, 3))];
      await inbox.refresh();
      expect(inbox.hasNewReply, isTrue);
    });

    test('a failure leaves the list as it was', () async {
      await prefs.setSupportTicketSent();
      final inbox = SupportInbox(
        prefs: prefs,
        api: const UnconfiguredSupportApi(),
      );
      await inbox.refresh();
      expect(inbox.threads, isEmpty);
    });
  });
}
