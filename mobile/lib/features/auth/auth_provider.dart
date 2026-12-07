import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../core/network/api_client.dart';
import '../../core/storage/secure_token_store.dart';
import 'package:dio/dio.dart';

enum AuthStatus { initial, unauthenticated, biometricLocked, authenticated, restricted }

class AuthState {
  final AuthStatus status;
  final String? collegeId;
  final String? collegeName;
  final List<Map<String, dynamic>> wards;
  final String? error;

  const AuthState({
    this.status = AuthStatus.initial,
    this.collegeId,
    this.collegeName,
    this.wards = const [],
    this.error,
  });

  AuthState copyWith({
    AuthStatus? status,
    String? collegeId,
    String? collegeName,
    List<Map<String, dynamic>>? wards,
    String? error,
  }) =>
      AuthState(
        status: status ?? this.status,
        collegeId: collegeId ?? this.collegeId,
        collegeName: collegeName ?? this.collegeName,
        wards: wards ?? this.wards,
        error: error,
      );
}

final tokenStoreProvider = Provider((ref) => SecureTokenStore());
final apiClientProvider = Provider((ref) => ApiClient(ref.read(tokenStoreProvider)));

final authProvider = StateNotifierProvider<AuthNotifier, AuthState>((ref) {
  return AuthNotifier(ref.read(apiClientProvider), ref.read(tokenStoreProvider));
});

class AuthNotifier extends StateNotifier<AuthState> {
  final ApiClient _api;
  final SecureTokenStore _store;

  AuthNotifier(this._api, this._store) : super(const AuthState());

  Future<void> checkSession() async {
    final token = await _store.getAccessToken();
    if (token == null) {
      state = state.copyWith(status: AuthStatus.unauthenticated);
    } else {
      state = state.copyWith(status: AuthStatus.biometricLocked);
    }
  }

  Future<void> sendOtp({required String collegeCode, required String phone}) async {
    state = state.copyWith(error: null);
    final colRes = await _api.dio.get(
      '/api/v1/public/colleges/resolve',
      queryParameters: {'identifier': collegeCode.trim()},
    );
    final col = colRes.data['data'];
    final collegeId = col['id'] as String;
    final collegeName = col['name'] as String;

    await _api.dio.post(
      '/api/v1/auth/otp/send',
      options: Options(headers: {'X-College-ID': collegeId}),
      data: {'phone': phone.trim()},
    );
    state = state.copyWith(collegeId: collegeId, collegeName: collegeName);
  }

  Future<void> verifyOtp({
    required String collegeCode,
    required String phone,
    required String otp,
  }) async {
    final collegeId = state.collegeId!;
    final res = await _api.dio.post(
      '/api/v1/auth/otp/verify',
      options: Options(headers: {'X-College-ID': collegeId}),
      data: {'phone': phone.trim(), 'otp': otp.trim(), 'deviceInfo': 'Android Emulator'},
    );
    final data = res.data['data'];
    await _store.saveSession(
      accessToken: data['accessToken'] as String,
      refreshToken: data['refreshToken'] as String,
      collegeId: collegeId,
      collegeCode: collegeCode.trim(),
    );
    final wards = List<Map<String, dynamic>>.from(data['wards'] ?? []);
    final allRestricted = wards.isNotEmpty &&
        wards.every((w) => (w['accessStatus'] ?? 'ACTIVE') == 'RESTRICTED');

    state = state.copyWith(
      wards: wards,
      status: allRestricted ? AuthStatus.restricted : AuthStatus.authenticated,
    );
  }

  void unlockBiometric() => state = state.copyWith(status: AuthStatus.authenticated);

  Future<void> logout() async {
    await _store.clear();
    state = const AuthState(status: AuthStatus.unauthenticated);
  }
}