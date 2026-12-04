package com.collegeerp.auth.service;

import com.collegeerp.auth.config.OtpProperties;
import com.collegeerp.common.exception.BusinessRuleException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class OtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final OtpProperties otpProperties;
    private final OtpSender otpSender;

    public OtpService(
            StringRedisTemplate redisTemplate,
            OtpProperties otpProperties,
            OtpSender otpSender) {
        this.redisTemplate = redisTemplate;
        this.otpProperties = otpProperties;
        this.otpSender = otpSender;
    }

    public long issueOtp(UUID collegeId, String phone) {
        String cooldownKey = cooldownKey(collegeId, phone);
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey))) {
            throw new BusinessRuleException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "OTP_COOLDOWN",
                    "Please wait before requesting another OTP");
        }

        String sendWindowKey = sendWindowKey(collegeId, phone);
        Long sends = redisTemplate.opsForValue().increment(sendWindowKey);
        if (sends != null && sends == 1L) {
            redisTemplate.expire(sendWindowKey, Duration.ofSeconds(otpProperties.sendWindowSeconds()));
        }
        if (sends != null && sends > otpProperties.maxSendsPerWindow()) {
            throw new BusinessRuleException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "OTP_RATE_LIMITED",
                    "Too many OTP requests. Please try again later.");
        }

        String otpCode = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        Duration ttl = Duration.ofSeconds(otpProperties.ttlSeconds());

        redisTemplate.opsForValue().set(otpKey(collegeId, phone), hashOtp(collegeId, phone, otpCode), ttl);
        redisTemplate.opsForValue().set(attemptsKey(collegeId, phone), "0", ttl);
        redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofSeconds(otpProperties.sendCooldownSeconds()));

        otpSender.sendOtp(collegeId, phone, otpCode);
        return otpProperties.ttlSeconds();
    }

    public void verifyOtp(UUID collegeId, String phone, String otpCode) {
        String otpKey = otpKey(collegeId, phone);
        String attemptsKey = attemptsKey(collegeId, phone);

        String storedHash = redisTemplate.opsForValue().get(otpKey);
        if (storedHash == null) {
            throw new BusinessRuleException(
                    HttpStatus.UNAUTHORIZED,
                    "OTP_EXPIRED_OR_INVALID",
                    "OTP is invalid or has expired");
        }

        Long attempts = redisTemplate.opsForValue().increment(attemptsKey);
        long currentAttempts = (attempts != null) ? attempts : 1L;
        if (currentAttempts > otpProperties.maxAttempts()) {
            clearOtpKeys(otpKey, attemptsKey);
            throw new BusinessRuleException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "OTP_MAX_ATTEMPTS_EXCEEDED",
                    "Maximum OTP attempts exceeded. Please request a new OTP.");
        }

        String candidateHash = hashOtp(collegeId, phone, otpCode);
        boolean matched = MessageDigest.isEqual(
                storedHash.getBytes(StandardCharsets.UTF_8),
                candidateHash.getBytes(StandardCharsets.UTF_8));

        if (!matched) {
            if (currentAttempts >= otpProperties.maxAttempts()) {
                clearOtpKeys(otpKey, attemptsKey);
                throw new BusinessRuleException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "OTP_MAX_ATTEMPTS_EXCEEDED",
                        "Maximum OTP attempts exceeded. Please request a new OTP.");
            }
            throw new BusinessRuleException(
                    HttpStatus.UNAUTHORIZED,
                    "OTP_INVALID",
                    "Invalid OTP");
        }

        clearOtpKeys(otpKey, attemptsKey);
        redisTemplate.delete(cooldownKey(collegeId, phone));
    }

    private void clearOtpKeys(String otpKey, String attemptsKey) {
        redisTemplate.delete(otpKey);
        redisTemplate.delete(attemptsKey);
    }

    private String otpKey(UUID collegeId, String phone) {
        return "erp:otp:" + collegeId + ":" + phone;
    }

    private String attemptsKey(UUID collegeId, String phone) {
        return "erp:otp:attempts:" + collegeId + ":" + phone;
    }

    private String cooldownKey(UUID collegeId, String phone) {
        return "erp:otp:cooldown:" + collegeId + ":" + phone;
    }

    private String sendWindowKey(UUID collegeId, String phone) {
        return "erp:otp:sends:" + collegeId + ":" + phone;
    }

    private String hashOtp(UUID collegeId, String phone, String otpCode) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String payload = collegeId + ":" + phone + ":" + otpCode;
            return HexFormat.of().formatHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
