import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:local_auth/local_auth.dart';
import 'auth_provider.dart';

class BiometricLockScreen extends ConsumerWidget {
  const BiometricLockScreen({super.key});

  Future<void> _unlock(WidgetRef ref) async {
    final auth = LocalAuthentication();
    final canCheck =
        await auth.canCheckBiometrics || await auth.isDeviceSupported();
    if (!canCheck) {
      ref.read(authProvider.notifier).unlockBiometric();
      return;
    }
    final ok = await auth.authenticate(
      localizedReason: 'Unlock CampusCloud Parent Portal',
      options: const AuthenticationOptions(biometricOnly: false),
    );
    if (ok) {
      ref.read(authProvider.notifier).unlockBiometric();
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return Scaffold(
      body: Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.fingerprint, size: 72, color: Color(0xFF0B2B26)),
              const SizedBox(height: 16),
              const Text('Session Locked',
                  style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold)),
              const SizedBox(height: 24),
              ElevatedButton(
                onPressed: () => _unlock(ref),
                child: const Text('Unlock with Biometrics'),
              ),
              TextButton(
                onPressed: () => ref.read(authProvider.notifier).logout(),
                child: const Text('Switch Account / Logout'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
