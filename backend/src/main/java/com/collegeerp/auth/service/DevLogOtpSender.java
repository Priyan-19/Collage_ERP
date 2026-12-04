package com.collegeerp.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Profile("!prod")
public class DevLogOtpSender implements OtpSender {

    private static final Logger log = LoggerFactory.getLogger(DevLogOtpSender.class);

    @Override
    public void sendOtp(UUID collegeId, String phone, String otpCode) {
        String masked = "******" + phone.substring(phone.length() - 4);
        log.info("[DEV OTP] collegeId={} phone={} (OTP generated in Redis)", collegeId, masked);
        log.debug("[DEV OTP CODE] phone={} code={}", masked, otpCode);
    }
}