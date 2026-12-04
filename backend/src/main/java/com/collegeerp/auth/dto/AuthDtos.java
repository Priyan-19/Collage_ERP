package com.collegeerp.auth.dto;

import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.auth.repository.ParentWardRepository.WardSummary;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record SendOtpRequest(
            @NotBlank(message = "Phone number is required") @Pattern(regexp = "^[6-9]\\d{9}$", message = "Phone must be a valid 10-digit Indian mobile number") String phone) {
    }

    public record SendOtpResponse(
            String maskedPhone,
            long expiresInSeconds) {
    }

    public record VerifyOtpRequest(
            @NotBlank(message = "Phone number is required") @Pattern(regexp = "^[6-9]\\d{9}$", message = "Phone must be a valid 10-digit Indian mobile number") String phone,
            @NotBlank(message = "OTP is required") @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits") String otp,
            @Size(max = 255) String deviceInfo) {
    }

    public record StaffLoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "Password is required") String password,
            @Size(max = 255) String deviceInfo) {
    }

    public record RefreshTokenRequest(
            @NotBlank(message = "Refresh token is required") String refreshToken,
            @Size(max = 255) String deviceInfo) {
    }

    public record LogoutRequest(
            @NotBlank(message = "Refresh token is required") String refreshToken) {
    }

    public record AuthenticatedUserInfo(
            UUID userId,
            UUID collegeId,
            UserRole role,
            String fullName) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AuthTokenResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds,
            AuthenticatedUserInfo user,
            List<WardSummary> wards) {
    }
}