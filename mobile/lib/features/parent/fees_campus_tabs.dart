import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'ward_provider.dart';

class FeesTab extends ConsumerWidget {
  const FeesTab({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final invoicesAsync = ref.watch(wardInvoicesProvider);

    return RefreshIndicator(
      onRefresh: () => ref.refresh(wardInvoicesProvider.future),
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Container(
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: const Color(0xFFF0FDFA),
              border: Border.all(color: const Color(0xFF99F6E4)),
            ),
            child: const Text(
              'Online UPI Checkout & PDF Receipts (Day 11) are currently on hold. Contact the Accounts Office for counter payment.',
              style: TextStyle(fontSize: 12, color: Color(0xFF115E59)),
            ),
          ),
          const SizedBox(height: 14),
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
              if (list.isEmpty) {
                return Container(
                  padding: const EdgeInsets.all(18),
                  color: Colors.white,
                  child: const Text('No fee invoices generated yet.', style: TextStyle(fontSize: 12)),
                );
              }
              return Column(
                children: list.map((inv) {
                  final paid = inv['status'] == 'PAID';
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
                              'Net Payable: ₹${inv['netAmount']}',
                              style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14, color: Color(0xFF0F766E)),
                            ),
                            Text('Due: ${inv['dueDate']}', style: const TextStyle(fontSize: 11, color: Color(0xFF78716C))),
                          ],
                        ),
                      ],
                    ),
                  );
                }).toList(),
              );
            },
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
              label: const Text('New Grievance'),
            ),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 16, 16, 88),
        children: [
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
          const Text('GRIEVANCE TICKETS', style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          grievAsync.when(
            loading: () => const SizedBox.shrink(),
            error: (_, __) => const SizedBox.shrink(),
            data: (tickets) => tickets.isEmpty
                ? Container(padding: const EdgeInsets.all(14), color: Colors.white, child: const Text('No grievance tickets raised.', style: TextStyle(fontSize: 12)))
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
