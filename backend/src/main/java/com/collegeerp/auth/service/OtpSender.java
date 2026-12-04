package com.collegeerp.auth.service;

import java.util.UUID;

public interface OtpSender {
    void sendOtp(UUID collegeId, String phone, String otpCode);
}