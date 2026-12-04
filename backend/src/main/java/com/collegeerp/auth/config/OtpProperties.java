package com.collegeerp.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.otp")
public record OtpProperties(
        long ttlSeconds,
        int maxAttempts,
        long sendCooldownSeconds,
        int maxSendsPerWindow,
        long sendWindowSeconds) {
}