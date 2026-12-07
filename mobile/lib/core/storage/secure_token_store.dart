import 'package:flutter_secure_storage/flutter_secure_storage.dart';

class SecureTokenStore {
  final FlutterSecureStorage _storage;
  SecureTokenStore([FlutterSecureStorage? storage])
      : _storage = storage ?? const FlutterSecureStorage();

  static const _kAccess = 'access_token';
  static const _kRefresh = 'refresh_token';
  static const _kCollegeId = 'college_id';
  static const _kCollegeCode = 'college_code';

  Future<void> saveSession({
    required String accessToken,
    required String refreshToken,
    required String collegeId,
    required String collegeCode,
  }) async {
    await _storage.write(key: _kAccess, value: accessToken);
    await _storage.write(key: _kRefresh, value: refreshToken);
    await _storage.write(key: _kCollegeId, value: collegeId);
    await _storage.write(key: _kCollegeCode, value: collegeCode);
  }

  Future<String?> getAccessToken() => _storage.read(key: _kAccess);
  Future<String?> getRefreshToken() => _storage.read(key: _kRefresh);
  Future<String?> getCollegeId() => _storage.read(key: _kCollegeId);
  Future<String?> getCollegeCode() => _storage.read(key: _kCollegeCode);

  Future<void> clear() => _storage.deleteAll();
}