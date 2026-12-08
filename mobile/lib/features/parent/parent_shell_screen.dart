import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../auth/auth_provider.dart';
import 'academics_tab.dart';
import 'attendance_leave_tab.dart';
import 'fees_campus_tabs.dart';
import 'parent_home_tab.dart';
import 'ward_provider.dart';

class ParentShellScreen extends ConsumerStatefulWidget {
  const ParentShellScreen({super.key});

  @override
  ConsumerState<ParentShellScreen> createState() => _ParentShellScreenState();
}

class _ParentShellScreenState extends ConsumerState<ParentShellScreen> {
  int _tabIndex = 0;

  @override
  Widget build(BuildContext context) {
    final auth = ref.watch(authProvider);
    final activeWard = ref.watch(activeWardProvider);
    final selectedIdx = ref.watch(selectedWardIndexProvider);

    final pages = [
      ParentHomeTab(onNavigateTab: (i) => setState(() => _tabIndex = i)),
      const AttendanceLeaveTab(),
      const AcademicsTab(),
      const FeesTab(),
      const CampusDeskTab(),
    ];

    return Scaffold(
      backgroundColor: const Color(0xFFF6F6F2),
      appBar: AppBar(
        backgroundColor: const Color(0xFF0B2B26),
        foregroundColor: Colors.white,
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              auth.collegeName ?? 'RollCall',
              style: const TextStyle(fontSize: 15, fontWeight: FontWeight.bold),
            ),
            if (activeWard != null)
              Text(
                '${activeWard['fullName']} (${activeWard['regNo']})',
                style: TextStyle(fontSize: 11, color: Colors.white.withValues(alpha: 0.78)),
              ),
          ],
        ),
        actions: [
          if (auth.wards.length > 1)
            PopupMenuButton<int>(
              tooltip: 'Switch Ward',
              icon: const Icon(Icons.swap_horiz),
              initialValue: selectedIdx,
              onSelected: (idx) {
                ref.read(selectedWardIndexProvider.notifier).state = idx;
              },
              itemBuilder: (_) => [
                for (int i = 0; i < auth.wards.length; i++)
                  PopupMenuItem(
                    value: i,
                    child: Text('${auth.wards[i]['fullName']} (${auth.wards[i]['regNo']})'),
                  ),
              ],
            ),
          IconButton(
            tooltip: 'Sign Out',
            icon: const Icon(Icons.logout),
            onPressed: () => ref.read(authProvider.notifier).logout(),
          ),
        ],
      ),
      body: pages[_tabIndex],
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tabIndex,
        onDestinationSelected: (i) => setState(() => _tabIndex = i),
        backgroundColor: Colors.white,
        indicatorColor: const Color(0xFFCCFBF1),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.home_outlined), selectedIcon: Icon(Icons.home), label: 'Home'),
          NavigationDestination(icon: Icon(Icons.fact_check_outlined), selectedIcon: Icon(Icons.fact_check), label: 'Attendance'),
          NavigationDestination(icon: Icon(Icons.school_outlined), selectedIcon: Icon(Icons.school), label: 'Academics'),
          NavigationDestination(icon: Icon(Icons.receipt_long_outlined), selectedIcon: Icon(Icons.receipt_long), label: 'Fees'),
          NavigationDestination(icon: Icon(Icons.support_agent_outlined), selectedIcon: Icon(Icons.support_agent), label: 'Campus'),
        ],
      ),
    );
  }
}
