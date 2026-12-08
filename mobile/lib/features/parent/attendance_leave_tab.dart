import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'ward_provider.dart';

class AttendanceLeaveTab extends ConsumerWidget {
  const AttendanceLeaveTab({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final wardId = ref.watch(activeWardIdProvider);
    final attAsync = ref.watch(wardAttendanceProvider);
    final leaveAsync = ref.watch(wardLeaveOdProvider);

    return Scaffold(
      backgroundColor: const Color(0xFFF6F6F2),
      floatingActionButton: wardId == null
          ? null
          : FloatingActionButton.extended(
              shape: const RoundedRectangleBorder(borderRadius: BorderRadius.zero),
              backgroundColor: const Color(0xFF0F766E),
              foregroundColor: Colors.white,
              onPressed: () => _openApplyLeaveSheet(context, ref, wardId),
              icon: const Icon(Icons.add),
              label: const Text('Apply Leave / OD'),
            ),
      body: RefreshIndicator(
        onRefresh: () async {
          ref.invalidate(wardAttendanceProvider);
          ref.invalidate(wardLeaveOdProvider);
        },
        child: ListView(
          padding: const EdgeInsets.fromLTRB(16, 16, 16, 88),
          children: [
            const Text(
              'SUBJECT-WISE ATTENDANCE (75% MONITOR)',
              style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: Color(0xFF57534E)),
            ),
            const SizedBox(height: 8),
            attAsync.when(
              loading: () => const Padding(
                padding: EdgeInsets.all(24),
                child: Center(child: CircularProgressIndicator()),
              ),
              error: (err, _) => Container(
                padding: const EdgeInsets.all(14),
                color: Colors.white,
                child: Text(friendlyApiError(err), style: const TextStyle(fontSize: 12, color: Color(0xFFBE123C))),
              ),
              data: (data) {
                final subjects = List<Map<String, dynamic>>.from(
                  (data['subjects'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
                );
                if (subjects.isEmpty) {
                  return Container(
                    padding: const EdgeInsets.all(18),
                    color: Colors.white,
                    child: const Text('No attendance records yet.', style: TextStyle(fontSize: 12)),
                  );
                }
                return Column(
                  children: subjects.map((s) {
                    final pct = (s['percentage'] as num?)?.toDouble() ?? 100.0;
                    final status = s['thresholdStatus']?.toString() ?? 'SAFE';
                    final needed = (s['classesNeededFor75'] as num?)?.toInt() ?? 0;
                    final isDanger = status == 'DANGER';

                    return Container(
                      margin: const EdgeInsets.only(bottom: 8),
                      padding: const EdgeInsets.all(14),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        border: Border.all(color: const Color(0xFFE7E5E4)),
                      ),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            children: [
                              Expanded(
                                child: Text(
                                  '${s['courseCode']} • ${s['courseName']}',
                                  style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13),
                                ),
                              ),
                              Text(
                                '${pct.toStringAsFixed(1)}%',
                                style: TextStyle(
                                  fontWeight: FontWeight.bold,
                                  fontSize: 14,
                                  color: isDanger ? const Color(0xFFBE123C) : const Color(0xFF047857),
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 6),
                          LinearProgressIndicator(
                            value: (pct / 100.0).clamp(0.0, 1.0),
                            color: isDanger ? const Color(0xFFBE123C) : const Color(0xFF0F766E),
                            backgroundColor: const Color(0xFFE7E5E4),
                          ),
                          const SizedBox(height: 6),
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(
                                '${s['attendedPeriods']} / ${s['totalPeriods']} periods',
                                style: const TextStyle(fontSize: 11, color: Color(0xFF78716C)),
                              ),
                              if (needed > 0)
                                Text(
                                  'Attend next $needed class(es) for 75%',
                                  style: const TextStyle(
                                    fontSize: 11,
                                    fontWeight: FontWeight.w600,
                                    color: Color(0xFFBE123C),
                                  ),
                                ),
                            ],
                          ),
                        ],
                      ),
                    );
                  }).toList(),
                );
              },
            ),
            const SizedBox(height: 20),
            const Text(
              'LEAVE & ON-DUTY (OD) REQUESTS',
              style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: Color(0xFF57534E)),
            ),
            const SizedBox(height: 8),
            leaveAsync.when(
              loading: () => const Center(child: CircularProgressIndicator()),
              error: (err, _) => Container(
                padding: const EdgeInsets.all(14),
                color: Colors.white,
                child: Text(friendlyApiError(err), style: const TextStyle(fontSize: 12, color: Color(0xFFBE123C))),
              ),
              data: (items) {
                if (items.isEmpty) {
                  return Container(
                    padding: const EdgeInsets.all(18),
                    color: Colors.white,
                    child: const Text('No Leave or OD requests submitted.', style: TextStyle(fontSize: 12)),
                  );
                }
                return Column(
                  children: items.map((r) {
                    final stage = r['approvalStage']?.toString() ?? 'PENDING_MENTOR';
                    return Container(
                      margin: const EdgeInsets.only(bottom: 8),
                      padding: const EdgeInsets.all(12),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        border: Border.all(color: const Color(0xFFE7E5E4)),
                      ),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(
                                r['requestType']?.toString().replaceAll('_', ' ') ?? 'LEAVE',
                                style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 12),
                              ),
                              Container(
                                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                                color: stage == 'APPROVED'
                                    ? const Color(0xFFECFDF5)
                                    : stage == 'REJECTED'
                                        ? const Color(0xFFFFE4E6)
                                        : const Color(0xFFF0FDFA),
                                child: Text(
                                  stage,
                                  style: TextStyle(
                                    fontSize: 10,
                                    fontWeight: FontWeight.bold,
                                    color: stage == 'APPROVED'
                                        ? const Color(0xFF047857)
                                        : stage == 'REJECTED'
                                            ? const Color(0xFFBE123C)
                                            : const Color(0xFF0F766E),
                                  ),
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 4),
                          Text(
                            '${r['fromDate']} to ${r['toDate']}',
                            style: const TextStyle(fontSize: 11, color: Color(0xFF78716C)),
                          ),
                          const SizedBox(height: 4),
                          Text(r['reason']?.toString() ?? '', style: const TextStyle(fontSize: 12)),
                        ],
                      ),
                    );
                  }).toList(),
                );
              },
            ),
          ],
        ),
      ),
    );
  }

  void _openApplyLeaveSheet(BuildContext context, WidgetRef ref, String studentId) {
    String requestType = 'MEDICAL_LEAVE';
    final today = DateTime.now().toIso8601String().substring(0, 10);
    final fromCtrl = TextEditingController(text: today);
    final toCtrl = TextEditingController(text: today);
    final reasonCtrl = TextEditingController();

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) => Padding(
          padding: EdgeInsets.fromLTRB(16, 20, 16, MediaQuery.of(ctx).viewInsets.bottom + 20),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              const Text('Apply Leave / On-Duty', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              DropdownButtonFormField<String>(
                initialValue: requestType,
                decoration: const InputDecoration(labelText: 'Request Type', border: OutlineInputBorder()),
                items: const [
                  DropdownMenuItem(value: 'MEDICAL_LEAVE', child: Text('Medical Leave')),
                  DropdownMenuItem(value: 'PERSONAL_LEAVE', child: Text('Personal Leave')),
                  DropdownMenuItem(value: 'ON_DUTY', child: Text('On-Duty (OD)')),
                ],
                onChanged: (v) => setModalState(() => requestType = v ?? 'MEDICAL_LEAVE'),
              ),
              const SizedBox(height: 10),
              Row(
                children: [
                  Expanded(
                    child: TextField(
                      controller: fromCtrl,
                      decoration: const InputDecoration(labelText: 'From (YYYY-MM-DD)', border: OutlineInputBorder()),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: TextField(
                      controller: toCtrl,
                      decoration: const InputDecoration(labelText: 'To (YYYY-MM-DD)', border: OutlineInputBorder()),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              TextField(
                controller: reasonCtrl,
                maxLines: 3,
                decoration: const InputDecoration(labelText: 'Reason', border: OutlineInputBorder()),
              ),
              const SizedBox(height: 14),
              FilledButton(
                style: FilledButton.styleFrom(backgroundColor: const Color(0xFF0F766E)),
                onPressed: () async {
                  if (reasonCtrl.text.trim().isEmpty) return;
                  await ref.read(parentRepositoryProvider).submitLeaveOd(
                        studentId: studentId,
                        requestType: requestType,
                        fromDate: fromCtrl.text.trim(),
                        toDate: toCtrl.text.trim(),
                        reason: reasonCtrl.text.trim(),
                      );
                  ref.invalidate(wardLeaveOdProvider);
                  if (ctx.mounted) Navigator.pop(ctx);
                },
                child: const Text('Submit Request'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
