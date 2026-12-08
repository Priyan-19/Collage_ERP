import 'package:dio/dio.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'auth_provider.dart';

class ParentLoginScreen extends ConsumerStatefulWidget {
  const ParentLoginScreen({super.key});

  @override
  ConsumerState<ParentLoginScreen> createState() => _ParentLoginScreenState();
}

class _ParentLoginScreenState extends ConsumerState<ParentLoginScreen> {
  final _collegeCtrl = TextEditingController(text: '2035');
  final _phoneCtrl = TextEditingController();
  final _otpCtrl = TextEditingController();
  bool _otpSent = false;
  bool _loading = false;
  String? _error;

  String _extractError(Object e) {
    if (e is DioException) {
      final data = e.response?.data;
      if (data is Map) {
        final msg = data['message'] ?? (data['error'] is Map ? data['error']['message'] : null);
        if (msg != null && msg.toString().trim().isNotEmpty) {
          return msg.toString();
        }
      }
      final code = e.response?.statusCode;
      if (code == 400) return 'Invalid details or OTP. Please check and try again.';
      if (code == 401) return 'Invalid or expired OTP. Please request a new one.';
      if (code == 404) return 'Mobile number not registered for this College Code.';
      if (code != null && code >= 500) return 'Server temporarily unavailable. Please try again.';
      return 'Unable to reach server. Please check your connection.';
    }
    return 'Something went wrong. Please try again.';
  }

  Future<void> _sendOtp() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      await ref.read(authProvider.notifier).sendOtp(
            collegeCode: _collegeCtrl.text,
            phone: _phoneCtrl.text,
          );
      setState(() => _otpSent = true);
    } catch (e) {
      setState(() => _error = _extractError(e));
    } finally {
      setState(() => _loading = false);
    }
  }

  Future<void> _verifyOtp() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      await ref.read(authProvider.notifier).verifyOtp(
            collegeCode: _collegeCtrl.text,
            phone: _phoneCtrl.text,
            otp: _otpCtrl.text,
          );
    } catch (e) {
      setState(() => _error = _extractError(e));
    } finally {
      setState(() => _loading = false);
    }
  }

  @override
  void dispose() {
    _collegeCtrl.dispose();
    _phoneCtrl.dispose();
    _otpCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final auth = ref.watch(authProvider);

    return Scaffold(
      backgroundColor: const Color(0xFFF6F6F2),
      body: SingleChildScrollView(
        child: Column(
          children: [
            // Top Pine-to-Teal Header
            Container(
              width: double.infinity,
              padding: const EdgeInsets.fromLTRB(24, 56, 24, 48),
              decoration: const BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                  colors: [Color(0xFF0B2B26), Color(0xFF0F766E)],
                ),
              ),
              child: Column(
                children: [
                  Image.asset('assets/images/logo.png', width: 64, height: 64),
                  const SizedBox(height: 12),
                  const Text(
                    'RollCall',
                    style: TextStyle(
                      color: Colors.white,
                      fontSize: 26,
                      fontWeight: FontWeight.w800,
                      letterSpacing: 0.4,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    auth.collegeName ?? 'Parent & Student Portal',
                    textAlign: TextAlign.center,
                    style: TextStyle(
                      color: Colors.white.withValues(alpha: 0.78),
                      fontSize: 12,
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                ],
              ),
            ),

            // Elevated Login Card
            Transform.translate(
              offset: const Offset(0, -24),
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                child: Container(
                  width: double.infinity,
                  padding: const EdgeInsets.all(24),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    border: Border.all(color: const Color(0xFFE7E5E4)),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withValues(alpha: 0.06),
                        blurRadius: 18,
                        offset: const Offset(0, 8),
                      ),
                    ],
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      const Text(
                        'PARENT LOGIN',
                        textAlign: TextAlign.center,
                        style: TextStyle(
                          fontSize: 14,
                          fontWeight: FontWeight.w800,
                          letterSpacing: 1.2,
                          color: Color(0xFF18181B),
                        ),
                      ),
                      const SizedBox(height: 22),

                      if (_error != null) ...[
                        Container(
                          margin: const EdgeInsets.only(bottom: 16),
                          padding: const EdgeInsets.all(12),
                          decoration: BoxDecoration(
                            color: const Color(0xFFFFF1F2),
                            border: Border.all(color: const Color(0xFFFECDD3)),
                          ),
                          child: Row(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Icon(Icons.error_outline, size: 16, color: Color(0xFFBE123C)),
                              const SizedBox(width: 8),
                              Expanded(
                                child: Text(
                                  _error!,
                                  style: const TextStyle(fontSize: 12, color: Color(0xFF9F1239)),
                                ),
                              ),
                            ],
                          ),
                        ),
                      ],

                      _UnderlineField(
                        controller: _collegeCtrl,
                        icon: Icons.apartment_outlined,
                        hint: 'College Code (e.g. 2035)',
                        enabled: !_otpSent,
                      ),
                      const SizedBox(height: 16),

                      _UnderlineField(
                        controller: _phoneCtrl,
                        icon: Icons.phone_android_outlined,
                        hint: 'Registered Parent Mobile (10 digits)',
                        keyboardType: TextInputType.phone,
                        enabled: !_otpSent,
                      ),

                      if (_otpSent) ...[
                        const SizedBox(height: 16),
                        _UnderlineField(
                          controller: _otpCtrl,
                          icon: Icons.lock_outline,
                          hint: 'Enter 6-Digit OTP',
                          keyboardType: TextInputType.number,
                          maxLength: 6,
                        ),
                        Align(
                          alignment: Alignment.centerRight,
                          child: TextButton(
                            onPressed: _loading
                                ? null
                                : () => setState(() {
                                      _otpSent = false;
                                      _otpCtrl.clear();
                                      _error = null;
                                    }),
                            child: const Text(
                              'Change mobile or code',
                              style: TextStyle(fontSize: 11, color: Color(0xFF0F766E)),
                            ),
                          ),
                        ),
                      ] else
                        const SizedBox(height: 24),

                      // Primary Gradient CTA Button
                      Material(
                        color: Colors.transparent,
                        child: Ink(
                          decoration: const BoxDecoration(
                            gradient: LinearGradient(
                              colors: [Color(0xFF0B2B26), Color(0xFF0F766E)],
                            ),
                          ),
                          child: InkWell(
                            onTap: _loading ? null : (_otpSent ? _verifyOtp : _sendOtp),
                            child: Container(
                              height: 48,
                              alignment: Alignment.center,
                              child: _loading
                                  ? const SizedBox(
                                      width: 20,
                                      height: 20,
                                      child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                                    )
                                  : Text(
                                      _otpSent ? 'VERIFY & LOGIN' : 'SEND OTP',
                                      style: const TextStyle(
                                        color: Colors.white,
                                        fontSize: 12,
                                        fontWeight: FontWeight.w800,
                                        letterSpacing: 1.4,
                                      ),
                                    ),
                            ),
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _UnderlineField extends StatelessWidget {
  final TextEditingController controller;
  final IconData icon;
  final String hint;
  final TextInputType? keyboardType;
  final int? maxLength;
  final bool enabled;

  const _UnderlineField({
    required this.controller,
    required this.icon,
    required this.hint,
    this.keyboardType,
    this.maxLength,
    this.enabled = true,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: const BoxDecoration(
        border: Border(bottom: BorderSide(color: Color(0xFFD6D3D1), width: 1.5)),
      ),
      padding: const EdgeInsets.only(bottom: 4),
      child: Row(
        children: [
          Container(
            padding: const EdgeInsets.only(right: 10),
            margin: const EdgeInsets.only(right: 10),
            decoration: const BoxDecoration(
              border: Border(right: BorderSide(color: Color(0xFFE7E5E4))),
            ),
            child: Icon(icon, size: 18, color: const Color(0xFF0F766E)),
          ),
          Expanded(
            child: TextField(
              controller: controller,
              enabled: enabled,
              keyboardType: keyboardType,
              maxLength: maxLength,
              style: const TextStyle(fontSize: 14, color: Color(0xFF18181B)),
              decoration: InputDecoration(
                hintText: hint,
                hintStyle: const TextStyle(fontSize: 13, color: Color(0xFFA8A29E)),
                counterText: '',
                filled: false,
                border: InputBorder.none,
                enabledBorder: InputBorder.none,
                focusedBorder: InputBorder.none,
                contentPadding: const EdgeInsets.symmetric(vertical: 10),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
