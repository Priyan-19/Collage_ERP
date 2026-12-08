import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'ward_provider.dart';

class FeesTab extends ConsumerWidget {
  const FeesTab({super.key});

  double _toDouble(dynamic val) {
    if (val is num) return val.toDouble();
    return double.tryParse(val?.toString() ?? '') ?? 0;
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final invoicesAsync = ref.watch(wardInvoicesProvider);

    return RefreshIndicator(
      onRefresh: () => ref.refresh(wardInvoicesProvider.future),
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          invoicesAsync.when(
            loading: () => const Center(child: CircularProgressIndicator()),
            error: (e, _) => Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: Colors.white,
                border: Border.all(color: const Color(0xFFE7E5E4)),
              ),
              child: Column(
                children: [
                  Text(friendlyApiError(e), textAlign: TextAlign.center, style: const TextStyle(fontSize: 13)),
                  const SizedBox(height: 10),
                  FilledButton(onPressed: () => ref.invalidate(wardInvoicesProvider), child: const Text('Retry')),
                ],
              ),
            ),
            data: (list) {
              final pendingBills = list.where((inv) => inv['status'] != 'PAID').toList();
              final previousBills = list
                  .where((inv) => inv['status'] == 'PAID' || _toDouble(inv['paidAmount']) > 0)
                  .toList();

              final totalPending = pendingBills.fold<double>(
                0,
                (sum, inv) => sum + (_toDouble(inv['netAmount']) - _toDouble(inv['paidAmount'])).clamp(0, double.infinity),
              );
              final totalPaid = list.fold<double>(
                0,
                (sum, inv) =>
                    sum +
                    (inv['status'] == 'PAID' && _toDouble(inv['paidAmount']) == 0
                        ? _toDouble(inv['netAmount'])
                        : _toDouble(inv['paidAmount'])),
              );

              return Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Container(
                          padding: const EdgeInsets.all(12),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            border: Border.all(color: const Color(0xFFE7E5E4)),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Text('PENDING DUES', style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Color(0xFF78716C))),
                              const SizedBox(height: 4),
                              Text('₹${totalPending.toStringAsFixed(0)}', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Color(0xFFBE123C))),
                            ],
                          ),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Container(
                          padding: const EdgeInsets.all(12),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            border: Border.all(color: const Color(0xFFE7E5E4)),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Text('TOTAL PAID', style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Color(0xFF78716C))),
                              const SizedBox(height: 4),
                              Text('₹${totalPaid.toStringAsFixed(0)}', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Color(0xFF047857))),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  const Text('CURRENT & PENDING BILLS', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if (pendingBills.isEmpty)
                    Container(
                      padding: const EdgeInsets.all(16),
                      decoration: BoxDecoration(color: Colors.white, border: Border.all(color: const Color(0xFFE7E5E4))),
                      child: const Text('All current fee bills are cleared.', style: TextStyle(fontSize: 12, color: Color(0xFF78716C))),
                    )
                  else
                    ...pendingBills.map((inv) => _InvoiceCard(inv: inv, isHistory: false)),
                  const SizedBox(height: 16),
                  const Text('PREVIOUS BILLS & PAYMENT HISTORY', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if (previousBills.isEmpty)
                    Container(
                      padding: const EdgeInsets.all(16),
                      decoration: BoxDecoration(color: Colors.white, border: Border.all(color: const Color(0xFFE7E5E4))),
                      child: const Text('No previous paid bills recorded yet.', style: TextStyle(fontSize: 12, color: Color(0xFF78716C))),
                    )
                  else
                    ...previousBills.map((inv) => _InvoiceCard(inv: inv, isHistory: true)),
                ],
              );
            },
          ),
        ],
      ),
    );
  }
}

class _InvoiceCard extends StatelessWidget {
  final Map<String, dynamic> inv;
  final bool isHistory;

  const _InvoiceCard({required this.inv, required this.isHistory});

  @override
  Widget build(BuildContext context) {
    final paid = inv['status'] == 'PAID';
    final paidAmt = inv['paidAmount'];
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
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                inv['invoiceNumber']?.toString() ?? 'INV',
                style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13),
              ),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                color: paid ? const Color(0xFFECFDF5) : const Color(0xFFFFE4E6),
                child: Text(
                  inv['status']?.toString() ?? 'PENDING',
                  style: TextStyle(
                    fontSize: 10,
                    fontWeight: FontWeight.bold,
                    color: paid ? const Color(0xFF047857) : const Color(0xFFBE123C),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
          Text('Gross: ₹${inv['grossAmount']} • Scholarship: -₹${inv['scholarshipDiscount']}'),
          const SizedBox(height: 4),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                isHistory
                    ? 'Paid: ₹${paidAmt ?? inv['netAmount']}'
                    : 'Net Payable: ₹${inv['netAmount']}',
                style: TextStyle(
                  fontWeight: FontWeight.bold,
                  fontSize: 14,
                  color: paid ? const Color(0xFF047857) : const Color(0xFF0F766E),
                ),
              ),
              Text('Due: ${inv['dueDate']}', style: const TextStyle(fontSize: 11, color: Color(0xFF78716C))),
            ],
          ),
        ],
      ),
    );
  }
}

class CampusDeskTab extends ConsumerWidget {
  const CampusDeskTab({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final wardId = ref.watch(activeWardIdProvider);
    final libAsync = ref.watch(wardLibraryProvider);
    final dirAsync = ref.watch(campusDirectoryProvider);
    final grievAsync = ref.watch(parentGrievancesProvider);
    final placementsAsync = ref.watch(wardPlacementsProvider);

    return Scaffold(
      backgroundColor: const Color(0xFFF6F6F2),
      floatingActionButton: wardId == null
          ? null
          : FloatingActionButton.extended(
              shape: const RoundedRectangleBorder(borderRadius: BorderRadius.zero),
              backgroundColor: const Color(0xFF0F766E),
              foregroundColor: Colors.white,
              onPressed: () => _openGrievanceSheet(context, ref, wardId),
              icon: const Icon(Icons.feedback_outlined),
              label: const Text('Send Feedback'),
            ),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 16, 16, 88),
        children: [
          const Text('CAMPUS PLACEMENTS', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          placementsAsync.when(
            loading: () => const Center(child: Padding(padding: EdgeInsets.all(12), child: CircularProgressIndicator())),
            error: (e, _) => Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(color: Colors.white, border: Border.all(color: const Color(0xFFE7E5E4))),
              child: Text(friendlyApiError(e), style: const TextStyle(fontSize: 12, color: Color(0xFFBE123C))),
            ),
            data: (pdata) {
              final apps = List<Map<String, dynamic>>.from(
                (pdata['applications'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
              );
              return Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Row(
                    children: [
                      _PlacementStatBox(label: 'Companies', value: '${pdata['companiesAttended'] ?? 0}', color: const Color(0xFF0B2B26)),
                      const SizedBox(width: 6),
                      _PlacementStatBox(label: 'Rounds Cleared', value: '${pdata['totalRoundsCleared'] ?? 0}', color: const Color(0xFF0F766E)),
                      const SizedBox(width: 6),
                      _PlacementStatBox(label: 'Offers', value: '${pdata['offerLettersCount'] ?? 0}', color: const Color(0xFF047857)),
                      const SizedBox(width: 6),
                      _PlacementStatBox(label: 'Eliminated', value: '${pdata['eliminatedCount'] ?? 0}', color: const Color(0xFFBE123C)),
                    ],
                  ),
                  const SizedBox(height: 8),
                  if (apps.isEmpty)
                    Container(
                      padding: const EdgeInsets.all(14),
                      decoration: BoxDecoration(color: Colors.white, border: Border.all(color: const Color(0xFFE7E5E4))),
                      child: const Text('No placement drives attended yet.', style: TextStyle(fontSize: 12, color: Color(0xFF78716C))),
                    )
                  else
                    ...apps.map((a) {
                      final status = a['status']?.toString() ?? 'APPLIED';
                      final isSelected = status == 'SELECTED';
                      final isEliminated = status == 'ELIMINATED';
                      final statusBg = isSelected
                          ? const Color(0xFFECFDF5)
                          : isEliminated
                              ? const Color(0xFFFFE4E6)
                              : const Color(0xFFF0FDFA);
                      final statusFg = isSelected
                          ? const Color(0xFF047857)
                          : isEliminated
                              ? const Color(0xFFBE123C)
                              : const Color(0xFF0F766E);
                      final elimRound = a['eliminatedRound']?.toString() ?? '';
                      final offerPkg = a['offerPackage']?.toString() ?? '';
                      final remarks = a['remarks']?.toString() ?? '';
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
                                Expanded(
                                  child: Text(
                                    '${a['companyName'] ?? ''} • ${a['jobRole'] ?? ''}',
                                    style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13),
                                  ),
                                ),
                                Container(
                                  padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                                  color: statusBg,
                                  child: Text(status, style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: statusFg)),
                                ),
                              ],
                            ),
                            const SizedBox(height: 4),
                            Text(
                              'Rounds Cleared: ${a['roundsCleared'] ?? 0}'
                              '${a['packageLpa'] != null ? ' • CTC: ${a['packageLpa']}' : ''}'
                              '${a['offerLetterReceived'] == true ? ' • Offer Letter: Yes${offerPkg.isNotEmpty ? ' ($offerPkg)' : ''}' : ''}',
                              style: const TextStyle(fontSize: 11, color: Color(0xFF57534E)),
                            ),
                            if (elimRound.isNotEmpty) ...[
                              const SizedBox(height: 3),
                              Text('Eliminated at: $elimRound', style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: Color(0xFFBE123C))),
                            ],
                            if (remarks.isNotEmpty) ...[
                              const SizedBox(height: 3),
                              Text(remarks, style: const TextStyle(fontSize: 11, color: Color(0xFF78716C))),
                            ],
                          ],
                        ),
                      );
                    }),
                ],
              );
            },
          ),
          const SizedBox(height: 16),
          const Text('CENTRAL LIBRARY LOANS', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          libAsync.when(
            loading: () => const Center(child: CircularProgressIndicator()),
            error: (e, _) => Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(color: Colors.white, border: Border.all(color: const Color(0xFFE7E5E4))),
              child: Text(friendlyApiError(e), style: const TextStyle(fontSize: 12, color: Color(0xFFBE123C))),
            ),
            data: (loans) => loans.isEmpty
                ? Container(padding: const EdgeInsets.all(14), color: Colors.white, child: const Text('No active library loans.', style: TextStyle(fontSize: 12)))
                : Column(
                    children: loans
                        .map((l) => Container(
                              margin: const EdgeInsets.only(bottom: 8),
                              padding: const EdgeInsets.all(12),
                              color: Colors.white,
                              child: Row(
                                children: [
                                  Expanded(
                                    child: Column(
                                      crossAxisAlignment: CrossAxisAlignment.start,
                                      children: [
                                        Text(l['bookTitle']?.toString() ?? '', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
                                        Text('Due: ${l['dueDate']} • Status: ${l['status']}', style: const TextStyle(fontSize: 11, color: Color(0xFF78716C))),
                                      ],
                                    ),
                                  ),
                                  Text('Fine: ₹${l['fineAmount'] ?? 0}', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 12)),
                                ],
                              ),
                            ))
                        .toList(),
                  ),
          ),
          const SizedBox(height: 16),
          const Text('MENTOR & HOD DIRECTORY', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          dirAsync.when(
            loading: () => const SizedBox.shrink(),
            error: (_, __) => const SizedBox.shrink(),
            data: (staff) => Column(
              children: staff
                  .take(8)
                  .map((s) => Container(
                        margin: const EdgeInsets.only(bottom: 6),
                        padding: const EdgeInsets.all(12),
                        color: Colors.white,
                        child: Row(
                          children: [
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text('${s['fullName']} (${s['role']})', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 12)),
                                  Text('${s['departmentCode'] ?? 'Campus'} • ${s['email'] ?? ''}', style: const TextStyle(fontSize: 11, color: Color(0xFF78716C))),
                                ],
                              ),
                            ),
                            if (s['phone'] != null) Text(s['phone'].toString(), style: const TextStyle(fontSize: 11)),
                          ],
                        ),
                      ))
                  .toList(),
            ),
          ),
          const SizedBox(height: 16),
          const Text('PARENT FEEDBACK & GRIEVANCES', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          grievAsync.when(
            loading: () => const SizedBox.shrink(),
            error: (_, __) => const SizedBox.shrink(),
            data: (tickets) => tickets.isEmpty
                ? Container(padding: const EdgeInsets.all(14), color: Colors.white, child: const Text('No feedback or grievance tickets raised.', style: TextStyle(fontSize: 12)))
                : Column(
                    children: tickets
                        .map((t) => Container(
                              margin: const EdgeInsets.only(bottom: 8),
                              padding: const EdgeInsets.all(12),
                              color: Colors.white,
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Row(
                                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                    children: [
                                      Text(t['category']?.toString() ?? '', style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Color(0xFF0F766E))),
                                      Text(t['status']?.toString() ?? 'OPEN', style: const TextStyle(fontSize: 10, fontWeight: FontWeight.bold)),
                                    ],
                                  ),
                                  const SizedBox(height: 4),
                                  Text(t['subject']?.toString() ?? '', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13)),
                                  Text(t['description']?.toString() ?? '', style: const TextStyle(fontSize: 12, color: Color(0xFF57534E))),
                                ],
                              ),
                            ))
                        .toList(),
                  ),
          ),
        ],
      ),
    );
  }

  void _openGrievanceSheet(BuildContext context, WidgetRef ref, String studentId) {
    String category = 'ACADEMIC';
    final subjectCtrl = TextEditingController();
    final descCtrl = TextEditingController();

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
              const Text('Submit Grievance / Feedback', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              DropdownButtonFormField<String>(
                initialValue: category,
                decoration: const InputDecoration(labelText: 'Category', border: OutlineInputBorder()),
                items: const [
                  DropdownMenuItem(value: 'ACADEMIC', child: Text('Academic')),
                  DropdownMenuItem(value: 'HOSTEL', child: Text('Hostel')),
                  DropdownMenuItem(value: 'TRANSPORT', child: Text('Transport')),
                  DropdownMenuItem(value: 'FEES', child: Text('Fees')),
                  DropdownMenuItem(value: 'OTHER', child: Text('Other')),
                ],
                onChanged: (v) => setModalState(() => category = v ?? 'ACADEMIC'),
              ),
              const SizedBox(height: 10),
              TextField(controller: subjectCtrl, decoration: const InputDecoration(labelText: 'Subject', border: OutlineInputBorder())),
              const SizedBox(height: 10),
              TextField(controller: descCtrl, maxLines: 3, decoration: const InputDecoration(labelText: 'Description', border: OutlineInputBorder())),
              const SizedBox(height: 14),
              FilledButton(
                style: FilledButton.styleFrom(backgroundColor: const Color(0xFF0F766E)),
                onPressed: () async {
                  if (subjectCtrl.text.trim().isEmpty || descCtrl.text.trim().isEmpty) return;
                  await ref.read(parentRepositoryProvider).submitGrievance(
                        studentId: studentId,
                        category: category,
                        subject: subjectCtrl.text.trim(),
                        description: descCtrl.text.trim(),
                      );
                  ref.invalidate(parentGrievancesProvider);
                  if (ctx.mounted) Navigator.pop(ctx);
                },
                child: const Text('Submit Ticket'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _PlacementStatBox extends StatelessWidget {
  final String label;
  final String value;
  final Color color;

  const _PlacementStatBox({required this.label, required this.value, required this.color});

  @override
  Widget build(BuildContext context) {
    return Expanded(
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 6),
        decoration: BoxDecoration(
          color: Colors.white,
          border: Border.all(color: const Color(0xFFE7E5E4)),
        ),
        child: Column(
          children: [
            Text(value, style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: color)),
            const SizedBox(height: 2),
            Text(label, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 10, color: Color(0xFF78716C))),
          ],
        ),
      ),
    );
  }
}
