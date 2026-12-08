import 'dart:convert';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

class OfflineCacheService {
  final FlutterSecureStorage? _storage;
  final Map<String, String> _memoryFallback = {};

  OfflineCacheService([this._storage]);

  Future<void> writeJson(String key, Object value) async {
    final encoded = jsonEncode(value);
    _memoryFallback[key] = encoded;
    try {
      await _storage?.write(key: 'cache_$key', value: encoded);
    } catch (_) {
      // Fallback to in-memory cache in headless/test environments
    }
  }

  Future<dynamic> readJson(String key) async {
    if (_memoryFallback.containsKey(key)) {
      return jsonDecode(_memoryFallback[key]!);
    }
    try {
      final raw = await _storage?.read(key: 'cache_$key');
      if (raw != null && raw.isNotEmpty) {
        _memoryFallback[key] = raw;
        return jsonDecode(raw);
      }
    } catch (_) {
      // Ignore storage read errors
    }
    return null;
  }
}
