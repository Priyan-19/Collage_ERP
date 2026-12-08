import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:campus_cloud_parent/core/cache/offline_cache.dart';
import 'package:campus_cloud_parent/features/auth/auth_provider.dart';
import 'package:campus_cloud_parent/features/parent/fees_campus_tabs.dart';
import 'package:campus_cloud_parent/features/parent/parent_home_tab.dart';
import 'package:campus_cloud_parent/features/parent/parent_shell_screen.dart';
import 'package:campus_cloud_parent/features/parent/ward_provider.dart';

class _FakeAuthNotifier extends AuthNotifier {
  _FakeAuthNotifier(AuthState initial, super.api, super.store) {
    state = initial;
  }

  @override
  Future<void> checkSession() async {}
}

void main() {
  test('OfflineCacheService stores and retrieves JSON snapshots', () async {
    final cache = OfflineCacheService();
    await cache.writeJson('dashboard_1', {'overallPercentage': 82.5});
    final loaded = await cache.readJson('dashboard_1');
    expect(loaded['overallPercentage'], 82.5);
  });

  testWidgets('ParentShellScreen switches wards and displays <75% alert on Home', (tester) async {
    final wards = [
      {'studentId': 's1', 'fullName': 'Aarav Kumar', 'regNo': '26CS001', 'accessStatus': 'ACTIVE'},
      {'studentId': 's2', 'fullName': 'Diya Kumar', 'regNo': '26CS002', 'accessStatus': 'ACTIVE'},
    ];

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          authProvider.overrideWith((ref) => _FakeAuthNotifier(
                AuthState(
                  status: AuthStatus.authenticated,
                  collegeId: 'c1',
                  collegeName: 'Demo Engineering College',
                  wards: wards,
                ),
                ref.read(apiClientProvider),
                ref.read(tokenStoreProvider),
              )),
          wardDashboardProvider.overrideWith((ref) async {
            final id = ref.watch(activeWardIdProvider);
            if (id == 's2') {
              return {
                'profile': {'fullName': 'Diya Kumar', 'regNo': '26CS002', 'departmentCode': 'CSE', 'semesterNumber': 2, 'section': 'A'},
                'attendedPeriods': 18,
                'totalPeriods': 20,
                'overallPercentage': 90.0,
                'below75Alert': false,
                'pendingFeeTotal': 0,
                'upcomingEventsCount': 1,
                'todayPeriods': [],
              };
            }
            return {
              'profile': {'fullName': 'Aarav Kumar', 'regNo': '26CS001', 'departmentCode': 'CSE', 'semesterNumber': 2, 'section': 'A'},
              'attendedPeriods': 6,
              'totalPeriods': 10,
              'overallPercentage': 60.0,
              'below75Alert': true,
              'pendingFeeTotal': 25000,
              'upcomingEventsCount': 2,
              'todayPeriods': [
                {'periodNumber': 1, 'courseCode': 'CS201', 'courseName': 'Data Structures', 'status': 'ABSENT', 'topicCovered': 'Trees'},
              ],
            };
          }),
        ],
        child: const MaterialApp(home: ParentShellScreen()),
      ),
    );

    await tester.pumpAndSettle();

    expect(find.text('Aarav Kumar (26CS001)'), findsOneWidget);
    expect(find.text('60.0%'), findsOneWidget);
    expect(find.textContaining('Attendance below 75%'), findsOneWidget);
    expect(find.text('P1'), findsOneWidget);

    // Switch ward via 1-tap switcher
    await tester.tap(find.byIcon(Icons.swap_horiz));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Diya Kumar (26CS002)'));
    await tester.pumpAndSettle();

    expect(find.text('Diya Kumar (26CS002)'), findsOneWidget);
    expect(find.text('90.0%'), findsOneWidget);
    expect(find.textContaining('Attendance below 75%'), findsNothing);
  });

  testWidgets('FeesTab displays pending bills and previous payment history', (tester) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          wardInvoicesProvider.overrideWith((ref) async => [
                {
                  'invoiceNumber': 'INV-2026-001',
                  'grossAmount': 50000,
                  'scholarshipDiscount': 10000,
                  'netAmount': 40000,
                  'paidAmount': 0,
                  'dueDate': '2026-09-30',
                  'status': 'UNPAID',
                },
                {
                  'invoiceNumber': 'INV-2025-002',
                  'grossAmount': 45000,
                  'scholarshipDiscount': 0,
                  'netAmount': 45000,
                  'paidAmount': 45000,
                  'dueDate': '2025-09-30',
                  'status': 'PAID',
                },
              ]),
        ],
        child: const MaterialApp(home: Scaffold(body: FeesTab())),
      ),
    );

    await tester.pumpAndSettle();

    expect(find.text('CURRENT & PENDING BILLS'), findsOneWidget);
    expect(find.text('PREVIOUS BILLS & PAYMENT HISTORY'), findsOneWidget);
    expect(find.text('INV-2026-001'), findsOneWidget);
    expect(find.text('Net Payable: ₹40000'), findsOneWidget);
    expect(find.text('INV-2025-002'), findsOneWidget);
    expect(find.text('Paid: ₹45000'), findsOneWidget);
  });

  testWidgets('ParentHomeTab renders retry card on error', (tester) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          activeWardProvider.overrideWith((ref) => {'studentId': 's1', 'fullName': 'Test'}),
          wardDashboardProvider.overrideWith((ref) async => throw Exception('Network down')),
        ],
        child: MaterialApp(home: Scaffold(body: ParentHomeTab(onNavigateTab: (_) {}))),
      ),
    );

    await tester.pumpAndSettle();
    expect(find.text('Retry'), findsOneWidget);
  });
}
