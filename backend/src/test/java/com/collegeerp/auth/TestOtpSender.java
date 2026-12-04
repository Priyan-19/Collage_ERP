package com.collegeerp.auth;

import com.collegeerp.auth.service.OtpSender;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Primary
public class TestOtpSender implements OtpSender {

    private final Map<String, String> lastOtpByKey = new ConcurrentHashMap<>();

    @Override
    public void sendOtp(UUID collegeId, String phone, String otpCode) {
        lastOtpByKey.put(collegeId + ":" + phone, otpCode);
    }

    public String getLastOtp(UUID collegeId, String phone) {
        return lastOtpByKey.get(collegeId + ":" + phone);
    }
}