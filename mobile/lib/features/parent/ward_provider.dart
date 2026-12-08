import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../core/cache/offline_cache.dart';
import '../../core/network/api_client.dart';
import '../auth/auth_provider.dart';

String friendlyApiError(Object err) {
  if (err is DioException) {
    final data = err.response?.data;
    if (data is Map) {
      final msg = data['message'] ?? (data['error'] is Map ? data['error']['message'] : null);
      if (msg != null && msg.toString().trim().isNotEmpty) {
        return msg.toString();
      }
    }
    final code = err.response?.statusCode;
    if (code == 400) return 'Invalid request. Please check your input.';
    if (code == 404) return 'Requested record not found.';
    if (code == 403) return 'You do not have access to this record.';
    if (code != null && code >= 500) return 'Server temporarily unavailable. Please try again.';
    return 'Network connection unavailable. Please check your server.';
  }
  return 'Something went wrong. Please try again.';
}

final offlineCacheProvider = Provider(
  (ref) => OfflineCacheService(null),
);

final selectedWardIndexProvider = StateProvider<int>((ref) => 0);

final activeWardProvider = Provider<Map<String, dynamic>?>((ref) {
  final wards = ref.watch(authProvider).wards;
  if (wards.isEmpty) return null;
  final idx = ref.watch(selectedWardIndexProvider);
  if (idx < 0 || idx >= wards.length) return wards.first;
  return wards[idx];
});

final activeWardIdProvider = Provider<String?>((ref) {
  final ward = ref.watch(activeWardProvider);
  return ward?['studentId']?.toString() ?? ward?['id']?.toString();
});

class ParentRepository {
  final ApiClient _api;
  final OfflineCacheService _cache;

  ParentRepository(this._api, this._cache);

  Future<Map<String, dynamic>> fetchDashboard(String studentId) async {
    try {
      final res = await _api.dio.get('/api/v1/parent/wards/$studentId/dashboard');
      final data = Map<String, dynamic>.from(res.data['data'] ?? {});
      await _cache.writeJson('dashboard_$studentId', data);
      return data;
    } catch (e) {
      final cached = await _cache.readJson('dashboard_$studentId');
      if (cached is Map<String, dynamic>) {
        return {...cached, '_offline': true};
      }
      rethrow;
    }
  }

  Future<Map<String, dynamic>> fetchAttendance(String studentId) async {
    final res = await _api.dio.get('/api/v1/parent/wards/$studentId/attendance');
    return Map<String, dynamic>.from(res.data['data'] ?? {});
  }

  Future<List<Map<String, dynamic>>> fetchTimetable(String studentId) async {
    try {
      final res = await _api.dio.get('/api/v1/parent/wards/$studentId/timetable');
      final list = List<Map<String, dynamic>>.from(
        (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
      );
      await _cache.writeJson('timetable_$studentId', list);
      return list;
    } catch (e) {
      final cached = await _cache.readJson('timetable_$studentId');
      if (cached is List) {
        return cached.map((e) => Map<String, dynamic>.from(e)).toList();
      }
      rethrow;
    }
  }

  Future<List<Map<String, dynamic>>> fetchCalendar(String studentId) async {
    final res = await _api.dio.get('/api/v1/parent/wards/$studentId/calendar');
    return List<Map<String, dynamic>>.from(
      (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
    );
  }

  Future<List<Map<String, dynamic>>> fetchAssignments(String studentId) async {
    final res = await _api.dio.get('/api/v1/parent/wards/$studentId/assignments');
    return List<Map<String, dynamic>>.from(
      (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
    );
  }

  Future<List<Map<String, dynamic>>> fetchCirculars({String? category}) async {
    try {
      final res = await _api.dio.get(
        '/api/v1/parent/circulars',
        queryParameters: category != null && category != 'ALL' ? {'category': category} : null,
      );
      final list = List<Map<String, dynamic>>.from(
        (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
      );
      await _cache.writeJson('circulars', list);
      return list;
    } catch (e) {
      final cached = await _cache.readJson('circulars');
      if (cached is List) {
        return cached.map((e) => Map<String, dynamic>.from(e)).toList();
      }
      rethrow;
    }
  }

  Future<List<Map<String, dynamic>>> fetchLeaveOd(String studentId) async {
    final res = await _api.dio.get('/api/v1/parent/leave-od', queryParameters: {'studentId': studentId});
    return List<Map<String, dynamic>>.from(
      (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
    );
  }

  Future<void> submitLeaveOd({
    required String studentId,
    required String requestType,
    required String fromDate,
    required String toDate,
    required String reason,
  }) async {
    await _api.dio.post('/api/v1/parent/leave-od', data: {
      'studentId': studentId,
      'requestType': requestType,
      'fromDate': fromDate,
      'toDate': toDate,
      'reason': reason,
    });
  }

  Future<Map<String, dynamic>> fetchExamSummary(String studentId) async {
    final res = await _api.dio.get('/api/v1/exams/students/$studentId/summary');
    return Map<String, dynamic>.from(res.data['data'] ?? {});
  }

  Future<List<Map<String, dynamic>>> fetchInvoices(String studentId) async {
    final res = await _api.dio.get('/api/v1/parent/wards/$studentId/invoices');
    return List<Map<String, dynamic>>.from(
      (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
    );
  }

  Future<List<Map<String, dynamic>>> fetchLibraryLoans(String studentId) async {
    final res = await _api.dio.get('/api/v1/campus/library/loans', queryParameters: {'studentId': studentId});
    return List<Map<String, dynamic>>.from(
      (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
    );
  }

  Future<List<Map<String, dynamic>>> fetchDirectory() async {
    final res = await _api.dio.get('/api/v1/campus/directory');
    return List<Map<String, dynamic>>.from(
      (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
    );
  }

  Future<List<Map<String, dynamic>>> fetchGrievances() async {
    final res = await _api.dio.get('/api/v1/campus/grievances');
    return List<Map<String, dynamic>>.from(
      (res.data['data'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)),
    );
  }

  Future<Map<String, dynamic>> fetchPlacements(String studentId) async {
    final res = await _api.dio.get('/api/v1/parent/wards/$studentId/placements');
    return Map<String, dynamic>.from(res.data['data'] ?? {});
  }

  Future<void> submitGrievance({
    required String studentId,
    required String category,
    required String subject,
    required String description,
  }) async {
    await _api.dio.post('/api/v1/campus/grievances', data: {
      'studentId': studentId,
      'category': category,
      'subject': subject,
      'description': description,
    });
  }
}

final parentRepositoryProvider = Provider(
  (ref) => ParentRepository(ref.read(apiClientProvider), ref.read(offlineCacheProvider)),
);

final wardDashboardProvider = FutureProvider.autoDispose<Map<String, dynamic>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return {};
  return ref.read(parentRepositoryProvider).fetchDashboard(id);
});

final wardAttendanceProvider = FutureProvider.autoDispose<Map<String, dynamic>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return {};
  return ref.read(parentRepositoryProvider).fetchAttendance(id);
});

final wardTimetableProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return [];
  return ref.read(parentRepositoryProvider).fetchTimetable(id);
});

final wardCalendarProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return [];
  return ref.read(parentRepositoryProvider).fetchCalendar(id);
});

final wardAssignmentsProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return [];
  return ref.read(parentRepositoryProvider).fetchAssignments(id);
});

final parentCircularsProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  ref.watch(activeWardIdProvider);
  return ref.read(parentRepositoryProvider).fetchCirculars();
});

final wardLeaveOdProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return [];
  return ref.read(parentRepositoryProvider).fetchLeaveOd(id);
});

final wardExamSummaryProvider = FutureProvider.autoDispose<Map<String, dynamic>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return {};
  return ref.read(parentRepositoryProvider).fetchExamSummary(id);
});

final wardInvoicesProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return [];
  return ref.read(parentRepositoryProvider).fetchInvoices(id);
});

final wardLibraryProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return [];
  return ref.read(parentRepositoryProvider).fetchLibraryLoans(id);
});

final campusDirectoryProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  return ref.read(parentRepositoryProvider).fetchDirectory();
});

final parentGrievancesProvider = FutureProvider.autoDispose<List<Map<String, dynamic>>>((ref) async {
  return ref.read(parentRepositoryProvider).fetchGrievances();
});

final wardPlacementsProvider = FutureProvider.autoDispose<Map<String, dynamic>>((ref) async {
  final id = ref.watch(activeWardIdProvider);
  if (id == null) return {};
  return ref.read(parentRepositoryProvider).fetchPlacements(id);
});
