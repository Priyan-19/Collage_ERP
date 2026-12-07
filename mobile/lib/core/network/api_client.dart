import 'package:dio/dio.dart';
import '../config/app_config.dart';
import '../storage/secure_token_store.dart';

class ApiClient {
  final Dio dio;
  final SecureTokenStore tokenStore;

  ApiClient(this.tokenStore, {Dio? customDio})
      : dio = customDio ??
            Dio(BaseOptions(
              baseUrl: AppConfig.baseUrl,
              connectTimeout: const Duration(seconds: 10),
              receiveTimeout: const Duration(seconds: 15),
              headers: {'Content-Type': 'application/json'},
            )) {
    dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) async {
        final collegeId = await tokenStore.getCollegeId();
        final accessToken = await tokenStore.getAccessToken();

        final isPublic = options.path.startsWith('/api/v1/public/');
        if (collegeId != null && !isPublic) {
          options.headers['X-College-ID'] = collegeId;
        }
        if (accessToken != null && !isPublic) {
          options.headers['Authorization'] = 'Bearer $accessToken';
        }
        handler.next(options);
      },
      onError: (error, handler) async {
        final status = error.response?.statusCode;
        final retried = error.requestOptions.extra['retried'] == true;

        if (status == 401 && !retried) {
          final refreshToken = await tokenStore.getRefreshToken();
          final collegeId = await tokenStore.getCollegeId();
          if (refreshToken != null && collegeId != null) {
            try {
              final refreshRes = await Dio(BaseOptions(baseUrl: AppConfig.baseUrl)).post(
                '/api/v1/auth/refresh',
                options: Options(headers: {'X-College-ID': collegeId}),
                data: {'refreshToken': refreshToken, 'deviceInfo': 'Flutter Android'},
              );
              final data = refreshRes.data['data'];
              final newAccess = data['accessToken'] as String;
              final newRefresh = data['refreshToken'] as String;
              final code = (await tokenStore.getCollegeCode()) ?? '';
              await tokenStore.saveSession(
                accessToken: newAccess,
                refreshToken: newRefresh,
                collegeId: collegeId,
                collegeCode: code,
              );

              error.requestOptions.extra['retried'] = true;
              error.requestOptions.headers['Authorization'] = 'Bearer $newAccess';
              final cloned = await dio.fetch(error.requestOptions);
              return handler.resolve(cloned);
            } catch (_) {
              await tokenStore.clear();
            }
          }
        }
        handler.next(error);
      },
    ));
  }
}