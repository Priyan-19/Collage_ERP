import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'features/auth/auth_provider.dart';
import 'features/auth/biometric_lock_screen.dart';
import 'features/auth/parent_login_screen.dart';
import 'features/auth/restricted_access_screen.dart';
import 'features/auth/splash_screen.dart';
import 'features/parent/parent_shell_screen.dart';

class CampusCloudApp extends ConsumerStatefulWidget {
  final bool showSplash;
  const CampusCloudApp({super.key, this.showSplash = true});

  @override
  ConsumerState<CampusCloudApp> createState() => _CampusCloudAppState();
}

class _CampusCloudAppState extends ConsumerState<CampusCloudApp> {
  late bool _splashDone;

  @override
  void initState() {
    super.initState();
    _splashDone = !widget.showSplash;
    Future.microtask(() => ref.read(authProvider.notifier).checkSession());
  }

  @override
  Widget build(BuildContext context) {
    final auth = ref.watch(authProvider);

    Widget home;
    if (!_splashDone) {
      home = SplashScreen(
        onFinished: () => setState(() => _splashDone = true),
      );
    } else {
      switch (auth.status) {
        case AuthStatus.initial:
          home = const Scaffold(body: Center(child: CircularProgressIndicator()));
        case AuthStatus.unauthenticated:
          home = const ParentLoginScreen();
        case AuthStatus.biometricLocked:
          home = const BiometricLockScreen();
        case AuthStatus.restricted:
          home = const RestrictedAccessScreen();
        case AuthStatus.authenticated:
          home = const ParentShellScreen();
      }
    }

    return MaterialApp(
      title: 'RollCall',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        useMaterial3: true,
        colorSchemeSeed: const Color(0xFF0F766E),
        scaffoldBackgroundColor: const Color(0xFFF6F6F2),
        outlinedButtonTheme: OutlinedButtonThemeData(
          style: OutlinedButton.styleFrom(
            foregroundColor: const Color(0xFF0B2B26),
            backgroundColor: Colors.white,
            side: const BorderSide(color: Color(0xFFD6D3D1)),
            shape: const RoundedRectangleBorder(borderRadius: BorderRadius.zero),
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 14),
          ),
        ),
        filledButtonTheme: FilledButtonThemeData(
          style: FilledButton.styleFrom(
            backgroundColor: const Color(0xFF0F766E),
            foregroundColor: Colors.white,
            shape: const RoundedRectangleBorder(borderRadius: BorderRadius.zero),
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
          ),
        ),
        inputDecorationTheme: const InputDecorationTheme(
          filled: true,
          fillColor: Colors.white,
          border: OutlineInputBorder(borderRadius: BorderRadius.zero),
          enabledBorder: OutlineInputBorder(
            borderRadius: BorderRadius.zero,
            borderSide: BorderSide(color: Color(0xFFD6D3D1)),
          ),
          focusedBorder: OutlineInputBorder(
            borderRadius: BorderRadius.zero,
            borderSide: BorderSide(color: Color(0xFF0F766E), width: 1.5),
          ),
        ),
      ),
      home: AnimatedSwitcher(
        duration: const Duration(milliseconds: 350),
        child: home,
      ),
    );
  }
}
