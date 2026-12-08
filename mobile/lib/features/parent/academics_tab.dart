import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'ward_provider.dart';

class AcademicsTab extends ConsumerStatefulWidget {
  const AcademicsTab({super.key});

  @override
  ConsumerState<AcademicsTab> createState() => _AcademicsTabState();
}

class _AcademicsTabState extends ConsumerState<AcademicsTab> with SingleTickerProviderStateMixin {
  late final TabController _tabCtrl;

  @override
  void initState() {
    super.initState();
    _tabCtrl = TabController(length: 4, vsync: this);
  }

  @override
  void dispose() {
    _tabCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Material(
          color: Colors.white,
          child: TabBar(
            controller: _tabCtrl,
            isScrollable: true,
            labelColor: const Color(0xFF0F766E),
            indicatorColor: const Color(0xFF0F766E),
            tabs: const [
              Tab(text: 'Marks & CGPA'),
              Tab(text: 'Timetable'),
              Tab(text: 'Circulars'),
              Tab(text: 'Assignments'),
            ],
          ),
        ),
        Expanded(
          child: TabBarView(
            controller: _tabCtrl,
            children: const [
              _MarksView(),
              _TimetableCalendarView(),
              _CircularsView(),
              _AssignmentsView(),
            ],
          ),
        ),
      ],
    );
  }
}

class _MarksView extends ConsumerWidget {
  const _MarksView();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final summaryAsync = ref.watch(wardExamSummaryProvider);

    return summaryAsync.when(
      loading: () => const Center(child: CircularProgressIndicator()),
      error: (e, _) => Center(
        child: Padding(
          padding: const EdgeInsets.all(20),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.error_outline, color: Color(0xFFBE123C), size: 32),
              const SizedBox(height: 8),
              Text(friendlyApiError(e), textAlign: TextAlign.center, style: const TextStyle(fontSize: 13)),
              const SizedBox(height: 12),
              FilledButton(
                onPressed: () => ref.invalidate(wardExamSummaryProvider),
                child: const Text('Retry'),
              ),
            ],
          ),
        ),
      ),
      data: (sum) {
        final marks = List<Map<String, dynamic>>.from(
          (sum['results'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
        );
        return RefreshIndicator(
          onRefresh: () => ref.refresh(wardExamSummaryProvider.future),
          child: ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Container(
                padding: const EdgeInsets.all(16),
                color: const Color(0xFF0B2B26),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceAround,
                  children: [
                    _MetricCol('CGPA', '${sum['cgpa'] ?? '0.00'}'),
                    _MetricCol('Latest SGPA', '${sum['latestSgpa'] ?? '0.00'}'),
                    _MetricCol('Arrears', '${sum['activeArrears'] ?? 0}'),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              if (marks.isEmpty)
                Container(
                  padding: const EdgeInsets.all(20),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    border: Border.all(color: const Color(0xFFE7E5E4)),
                  ),
                  child: const Text(
                    'No published exam marks yet.',
                    textAlign: TextAlign.center,
                    style: TextStyle(fontSize: 12, color: Color(0xFF78716C)),
                  ),
                )
              else
                ...marks.map((m) {
                  final arrear = m['arrear'] == true;
                  final absent = m['absent'] == true;
                  return Container(
                    margin: const EdgeInsets.only(bottom: 8),
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      border: Border.all(color: const Color(0xFFE7E5E4)),
                    ),
                    child: Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                m['title']?.toString() ?? 'Exam',
                                style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                '${m['examType'] ?? ''} • Grade Point: ${m['gradePoint'] ?? '-'}',
                                style: const TextStyle(fontSize: 11, color: Color(0xFF78716C)),
                              ),
                            ],
                          ),
                        ),
                        Column(
                          crossAxisAlignment: CrossAxisAlignment.end,
                          children: [
                            Text(
                              absent ? 'ABSENT' : '${m['marksObtained']} / ${m['maxMarks']}',
                              style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13),
                            ),
                            const SizedBox(height: 2),
                            Text(
                              '${m['gradeLetter'] ?? '-'} • ${arrear ? 'ARREAR' : 'PASS'}',
                              style: TextStyle(
                                fontSize: 11,
                                fontWeight: FontWeight.bold,
                                color: arrear ? const Color(0xFFBE123C) : const Color(0xFF047857),
                              ),
                            ),
                          ],
                        ),
                      ],
                    ),
                  );
                }),
            ],
          ),
        );
      },
    );
  }
}

class _MetricCol extends StatelessWidget {
  final String label;
  final String val;
  const _MetricCol(this.label, this.val);

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Text(val, style: const TextStyle(color: Colors.white, fontSize: 20, fontWeight: FontWeight.bold)),
        Text(label, style: TextStyle(color: Colors.white.withValues(alpha: 0.75), fontSize: 11)),
      ],
    );
  }
}

class _TimetableCalendarView extends ConsumerWidget {
  const _TimetableCalendarView();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final ttAsync = ref.watch(wardTimetableProvider);
    final calAsync = ref.watch(wardCalendarProvider);

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        const Text('WEEKLY TIMETABLE', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
        const SizedBox(height: 8),
        ttAsync.when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (e, _) => Text('Failed to load timetable: $e'),
          data: (slots) {
            if (slots.isEmpty) {
              return Container(
                padding: const EdgeInsets.all(16),
                color: Colors.white,
                child: const Text('No timetable configured.', style: TextStyle(fontSize: 12)),
              );
            }
            return Column(
              children: slots
                  .map((s) => Container(
                        margin: const EdgeInsets.only(bottom: 6),
                        padding: const EdgeInsets.all(12),
                        color: Colors.white,
                        child: Row(
                          children: [
                            SizedBox(
                              width: 64,
                              child: Text(
                                '${s['dayOfWeek']} P${s['periodNumber']}',
                                style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 12, color: Color(0xFF0F766E)),
                              ),
                            ),
                            Expanded(
                              child: Text('${s['courseCode']} • ${s['courseName']}', style: const TextStyle(fontSize: 12)),
                            ),
                            if (s['roomCode'] != null)
                              Text(s['roomCode'].toString(), style: const TextStyle(fontSize: 11, color: Color(0xFF78716C))),
                          ],
                        ),
                      ))
                  .toList(),
            );
          },
        ),
        const SizedBox(height: 16),
        const Text('ACADEMIC CALENDAR', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
        const SizedBox(height: 8),
        calAsync.when(
          loading: () => const SizedBox.shrink(),
          error: (_, __) => const SizedBox.shrink(),
          data: (events) => Column(
            children: events
                .map((e) => Container(
                      margin: const EdgeInsets.only(bottom: 6),
                      padding: const EdgeInsets.all(12),
                      color: Colors.white,
                      child: Row(
                        children: [
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(e['title']?.toString() ?? '', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 12)),
                                Text('${e['startDate']} → ${e['endDate']}', style: const TextStyle(fontSize: 11, color: Color(0xFF78716C))),
                              ],
                            ),
                          ),
                          Text(e['eventType']?.toString() ?? '', style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Color(0xFF0F766E))),
                        ],
                      ),
                    ))
                .toList(),
          ),
        ),
      ],
    );
  }
}

class _CircularsView extends ConsumerWidget {
  const _CircularsView();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final circAsync = ref.watch(parentCircularsProvider);
    return circAsync.when(
      loading: () => const Center(child: CircularProgressIndicator()),
      error: (e, _) => Center(child: Text('Failed to load circulars: $e')),
      data: (list) {
        if (list.isEmpty) {
          return const Center(child: Text('No circulars published.', style: TextStyle(fontSize: 12)));
        }
        return ListView.builder(
          padding: const EdgeInsets.all(16),
          itemCount: list.length,
          itemBuilder: (_, i) {
            final c = list[i];
            return Container(
              margin: const EdgeInsets.only(bottom: 10),
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color: Colors.white,
                border: Border.all(color: const Color(0xFFE7E5E4)),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    '${c['category']} • ${c['targetAudience']}',
                    style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Color(0xFF0F766E)),
                  ),
                  const SizedBox(height: 4),
                  Text(c['title']?.toString() ?? '', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14)),
                  const SizedBox(height: 4),
                  Text(c['content']?.toString() ?? '', style: const TextStyle(fontSize: 12, color: Color(0xFF57534E))),
                ],
              ),
            );
          },
        );
      },
    );
  }
}

class _AssignmentsView extends ConsumerWidget {
  const _AssignmentsView();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final assignAsync = ref.watch(wardAssignmentsProvider);
    return assignAsync.when(
      loading: () => const Center(child: CircularProgressIndicator()),
      error: (e, _) => Center(child: Text('Failed to load assignments: $e')),
      data: (list) {
        if (list.isEmpty) {
          return const Center(child: Text('No coursework assignments posted.', style: TextStyle(fontSize: 12)));
        }
        return ListView.builder(
          padding: const EdgeInsets.all(16),
          itemCount: list.length,
          itemBuilder: (_, i) {
            final a = list[i];
            return Container(
              margin: const EdgeInsets.only(bottom: 10),
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color: Colors.white,
                border: Border.all(color: const Color(0xFFE7E5E4)),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('${a['courseCode']} • ${a['courseName']}', style: const TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Color(0xFF0F766E))),
                  const SizedBox(height: 4),
                  Text(a['title']?.toString() ?? '', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14)),
                  const SizedBox(height: 4),
                  Text(a['description']?.toString() ?? '', style: const TextStyle(fontSize: 12, color: Color(0xFF57534E))),
                  if (a['dueDate'] != null) ...[
                    const SizedBox(height: 6),
                    Text('Due: ${a['dueDate']} • Max Marks: ${a['maxMarks'] ?? '-'}', style: const TextStyle(fontSize: 11, color: Color(0xFF78716C))),
                  ],
                ],
              ),
            );
          },
        );
      },
    );
  }
}
