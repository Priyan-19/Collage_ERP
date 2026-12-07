import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'features/auth/auth_provider.dart';
import 'features/auth/biometric_lock_screen.dart';
import 'features/auth/parent_login_screen.dart';
import 'features/auth/restricted_access_screen.dart';

class CampusCloudApp extends ConsumerStatefulWidget {
  const CampusCloudApp({super.key});

  @override
  ConsumerState<CampusCloudApp> createState() => _CampusCloudAppState();
}

class _CampusCloudAppState extends ConsumerState<CampusCloudApp> {
  @override
  void initState() {
    super.initState();
    Future.microtask(() => ref.read(authProvider.notifier).checkSession());
  }

  @override
  Widget build(BuildContext context) {
    final auth = ref.watch(authProvider);

    Widget home;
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
        home = Scaffold(
          appBar: AppBar(
            title: Text(auth.collegeName ?? 'Parent Home'),
            actions: [
              IconButton(
                icon: const Icon(Icons.logout),
                onPressed: () => ref.read(authProvider.notifier).logout(),
              ),
            ],
          ),
          body: ListView.builder(
            padding: const EdgeInsets.all(16),
            itemCount: auth.wards.length,
            itemBuilder: (_, i) {
              final w = auth.wards[i];
              return Card(
                child: ListTile(
                  title:
                      Text('${w['fullName'] ?? 'Ward'} (${w['regNo'] ?? ''})'),
                  subtitle: Text('Status: ${w['accessStatus'] ?? 'ACTIVE'}'),
                ),
              );
            },
          ),
        );
    }

    return MaterialApp(
      title: 'CampusCloud Parent',
      theme: ThemeData(
        useMaterial3: true,
        colorSchemeSeed: const Color(0xFF0B2B26),
      ),
      home: home,
    );
  }
}
