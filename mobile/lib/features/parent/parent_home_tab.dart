import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'ward_provider.dart';

class ParentHomeTab extends ConsumerWidget {
  final void Function(int tabIndex) onNavigateTab;

  const ParentHomeTab({super.key, required this.onNavigateTab});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final ward = ref.watch(activeWardProvider);
    final dashAsync = ref.watch(wardDashboardProvider);

    return RefreshIndicator(
      onRefresh: () => ref.refresh(wardDashboardProvider.future),
      child: dashAsync.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (err, _) => ListView(
          padding: const EdgeInsets.all(20),
          children: [
            Card(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  children: [
                    const Icon(Icons.cloud_off, size: 36, color: Color(0xFFBE123C)),
                    const SizedBox(height: 8),
                    Text(friendlyApiError(err), textAlign: TextAlign.center, style: const TextStyle(fontSize: 13)),
                    const SizedBox(height: 12),
                    FilledButton(
                      onPressed: () => ref.invalidate(wardDashboardProvider),
                      child: const Text('Retry'),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
        data: (data) {
          final profile = Map<String, dynamic>.from(data['profile'] ?? ward ?? {});
          final overallPct = (data['overallPercentage'] as num?)?.toDouble() ?? 100.0;
          final attended = (data['attendedPeriods'] as num?)?.toInt() ?? 0;
          final total = (data['totalPeriods'] as num?)?.toInt() ?? 0;
          final below75 = data['below75Alert'] == true;
          final pendingFees = (data['pendingFeeTotal'] as num?)?.toDouble() ?? 0.0;
          final upcomingEvents = (data['upcomingEventsCount'] as num?)?.toInt() ?? 0;
          final todayPeriods = List<Map<String, dynamic>>.from(
            (data['todayPeriods'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
          );
          final isOffline = data['_offline'] == true;

          return ListView(
            padding: const EdgeInsets.all(16),
            children: [
              if (isOffline)
                Container(
                  margin: const EdgeInsets.only(bottom: 12),
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                  decoration: BoxDecoration(
                    color: const Color(0xFFFEF3C7),
                    border: Border.all(color: const Color(0xFFF59E0B)),
                  ),
                  child: const Row(
                    children: [
                      Icon(Icons.offline_bolt, size: 16, color: Color(0xFF92400E)),
                      SizedBox(width: 8),
                      Text(
                        'Showing offline cached snapshot',
                        style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: Color(0xFF92400E)),
                      ),
                    ],
                  ),
                ),

              // Ward Profile Card
              Container(
                padding: const EdgeInsets.all(16),
                decoration: const BoxDecoration(
                  gradient: LinearGradient(
                    colors: [Color(0xFF0B2B26), Color(0xFF0F766E)],
                  ),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        CircleAvatar(
                          backgroundColor: Colors.white.withValues(alpha: 0.18),
                          foregroundColor: Colors.white,
                          child: Text(
                            (profile['fullName']?.toString() ?? 'W').substring(0, 1).toUpperCase(),
                            style: const TextStyle(fontWeight: FontWeight.bold),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                profile['fullName']?.toString() ?? 'Student',
                                style: const TextStyle(
                                  color: Colors.white,
                                  fontSize: 16,
                                  fontWeight: FontWeight.bold,
                                ),
                              ),
                              Text(
                                '${profile['regNo'] ?? ''} • ${profile['departmentCode'] ?? ''} Sem ${profile['semesterNumber'] ?? ''} (${profile['section'] ?? 'A'})',
                                style: TextStyle(
                                  color: Colors.white.withValues(alpha: 0.8),
                                  fontSize: 12,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 16),
                    Row(
                      children: [
                        Expanded(
                          child: _SummaryChip(
                            label: 'Attendance',
                            value: '${overallPct.toStringAsFixed(1)}%',
                            sub: '$attended / $total periods',
                          ),
                        ),
                        const SizedBox(width: 10),
                        Expanded(
                          child: _SummaryChip(
                            label: 'Pending Fees',
                            value: '₹${pendingFees.toStringAsFixed(0)}',
                            sub: '$upcomingEvents upcoming events',
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),

              if (below75) ...[
                const SizedBox(height: 12),
                Container(
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(
                    color: const Color(0xFFFFF1F2),
                    border: Border.all(color: const Color(0xFFFECDD3)),
                  ),
                  child: Row(
                    children: [
                      const Icon(Icons.warning_amber_rounded, color: Color(0xFFBE123C)),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Text(
                          'Attendance below 75% (${overallPct.toStringAsFixed(1)}%). Review subject shortage in Attendance.',
                          style: const TextStyle(
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                            color: Color(0xFF9F1239),
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ],

              const SizedBox(height: 16),

              // Quick Actions
              Row(
                children: [
                  Expanded(
                    child: OutlinedButton.icon(
                      onPressed: () => onNavigateTab(1),
                      icon: const Icon(Icons.fact_check_outlined, size: 17),
                      label: const Text(
                        '75% Monitor',
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600),
                      ),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: OutlinedButton.icon(
                      onPressed: () => onNavigateTab(2),
                      icon: const Icon(Icons.calendar_month_outlined, size: 17),
                      label: const Text(
                        'Timetable',
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600),
                      ),
                    ),
                  ),
                ],
              ),

              const SizedBox(height: 20),

              const Text(
                "TODAY'S PERIOD STATUS",
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                  letterSpacing: 0.8,
                  color: Color(0xFF57534E),
                ),
              ),
              const SizedBox(height: 8),

              if (todayPeriods.isEmpty)
                Container(
                  padding: const EdgeInsets.all(20),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    border: Border.all(color: const Color(0xFFE7E5E4)),
                  ),
                  child: const Text(
                    'No periods marked today yet.',
                    textAlign: TextAlign.center,
                    style: TextStyle(fontSize: 12, color: Color(0xFF78716C)),
                  ),
                )
              else
                ...todayPeriods.map((p) {
                  final status = p['status']?.toString() ?? 'PRESENT';
                  final isAbsent = status == 'ABSENT';
                  return Container(
                    margin: const EdgeInsets.only(bottom: 8),
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      border: Border.all(color: const Color(0xFFE7E5E4)),
                    ),
                    child: Row(
                      children: [
                        Container(
                          width: 34,
                          height: 34,
                          alignment: Alignment.center,
                          color: const Color(0xFFF0FDFA),
                          child: Text(
                            'P${p['periodNumber']}',
                            style: const TextStyle(
                              fontWeight: FontWeight.bold,
                              fontSize: 12,
                              color: Color(0xFF0F766E),
                            ),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                '${p['courseCode']} • ${p['courseName']}',
                                style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13),
                              ),
                              if ((p['topicCovered']?.toString() ?? '').isNotEmpty)
                                Text(
                                  p['topicCovered'].toString(),
                                  style: const TextStyle(fontSize: 11, color: Color(0xFF78716C)),
                                ),
                            ],
                          ),
                        ),
                        Container(
                          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                          color: isAbsent ? const Color(0xFFFFE4E6) : const Color(0xFFECFDF5),
                          child: Text(
                            status,
                            style: TextStyle(
                              fontSize: 10,
                              fontWeight: FontWeight.bold,
                              color: isAbsent ? const Color(0xFFBE123C) : const Color(0xFF047857),
                            ),
                          ),
                        ),
                      ],
                    ),
                  );
                }),

              const SizedBox(height: 20),

              const Text(
                'STUDENT PROFILE & DETAILS',
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                  letterSpacing: 0.8,
                  color: Color(0xFF57534E),
                ),
              ),
              const SizedBox(height: 8),
              Container(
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
                          child: _ProfileDetailRow(
                            label: 'Register No',
                            value: _val(profile['regNo']),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Roll No',
                            value: _val(profile['rollNo']),
                          ),
                        ),
                      ],
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    Row(
                      children: [
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Department',
                            value: _val(profile['departmentName'] ?? profile['departmentCode']),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Batch & Section',
                            value: '${_val(profile['batchName'])} • Sem ${profile['semesterNumber'] ?? '-'} (${_val(profile['section'])})',
                          ),
                        ),
                      ],
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    Row(
                      children: [
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Date of Birth',
                            value: _val(profile['dateOfBirth']),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Gender',
                            value: _val(profile['gender']),
                          ),
                        ),
                      ],
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    Row(
                      children: [
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Blood Group',
                            value: _val(profile['bloodGroup']),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Portal Status',
                            value: _val(profile['accessStatus']),
                          ),
                        ),
                      ],
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    Row(
                      children: [
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Student Mobile',
                            value: _val(profile['studentPhone']),
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: _ProfileDetailRow(
                            label: 'Student Email',
                            value: _val(profile['studentEmail']),
                          ),
                        ),
                      ],
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    _ProfileDetailRow(
                      label: 'Emergency Contact',
                      value: _val(profile['emergencyContact']),
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    _ProfileDetailRow(
                      label: 'Residential Address',
                      value: _val(profile['address']),
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    _ProfileDetailRow(
                      label: 'Schooling',
                      value: _val(profile['schoolingDetails']),
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    _ProfileDetailRow(
                      label: 'Previous Semesters & Marks',
                      value: _val(profile['previousSemDetails']),
                    ),
                    const Divider(height: 16, color: Color(0xFFF5F5F4)),
                    _ProfileDetailRow(
                      label: 'Extracurricular Activities',
                      value: _val(profile['extracurricularActivities']),
                    ),
                  ],
                ),
              ),
            ],
          );
        },
      ),
    );
  }

  static String _val(dynamic raw) {
    final s = (raw?.toString() ?? '').trim();
    return s.isEmpty ? 'Not updated' : s;
  }
}

class _ProfileDetailRow extends StatelessWidget {
  final String label;
  final String value;

  const _ProfileDetailRow({required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          label.toUpperCase(),
          style: const TextStyle(
            fontSize: 10,
            fontWeight: FontWeight.w700,
            letterSpacing: 0.6,
            color: Color(0xFF78716C),
          ),
        ),
        const SizedBox(height: 3),
        Text(
          value,
          style: const TextStyle(
            fontSize: 13,
            fontWeight: FontWeight.w500,
            color: Color(0xFF1C1917),
          ),
        ),
      ],
    );
  }
}

class _SummaryChip extends StatelessWidget {
  final String label;
  final String value;
  final String sub;

  const _SummaryChip({required this.label, required this.value, required this.sub});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(10),
      color: Colors.white.withValues(alpha: 0.12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(label, style: TextStyle(color: Colors.white.withValues(alpha: 0.75), fontSize: 11)),
          const SizedBox(height: 2),
          Text(value, style: const TextStyle(color: Colors.white, fontSize: 18, fontWeight: FontWeight.bold)),
          Text(sub, style: TextStyle(color: Colors.white.withValues(alpha: 0.75), fontSize: 10)),
        ],
      ),
    );
  }
}
