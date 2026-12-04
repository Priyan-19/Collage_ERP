package com.collegeerp.auth.controller;

import com.collegeerp.auth.dto.AuthDtos.AuthTokenResponse;
import com.collegeerp.auth.dto.AuthDtos.AuthenticatedUserInfo;
import com.collegeerp.auth.dto.AuthDtos.LogoutRequest;
import com.collegeerp.auth.dto.AuthDtos.RefreshTokenRequest;
import com.collegeerp.auth.dto.AuthDtos.SendOtpRequest;
import com.collegeerp.auth.dto.AuthDtos.SendOtpResponse;
import com.collegeerp.auth.dto.AuthDtos.StaffLoginRequest;
import com.collegeerp.auth.dto.AuthDtos.VerifyOtpRequest;
import com.collegeerp.auth.service.AuthService;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/otp/send")
    public ApiResponse<SendOtpResponse> sendOtp(
            @Valid @RequestBody SendOtpRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(authService.sendParentOtp(body.phone()), request.getRequestURI());
    }

    @PostMapping("/otp/verify")
    public ApiResponse<AuthTokenResponse> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(authService.verifyParentOtp(body), request.getRequestURI());
    }

    @PostMapping("/login")
    public ApiResponse<AuthTokenResponse> staffLogin(
            @Valid @RequestBody StaffLoginRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(authService.loginStaff(body), request.getRequestURI());
    }

    @PostMapping("/super-admin/login")
    public ApiResponse<AuthTokenResponse> superAdminLogin(
            @Valid @RequestBody StaffLoginRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(authService.loginSuperAdmin(body), request.getRequestURI());
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthTokenResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(
                authService.refreshTenantToken(body.refreshToken(), body.deviceInfo()),
                request.getRequestURI());
    }

    @PostMapping("/super-admin/refresh")
    public ApiResponse<AuthTokenResponse> superAdminRefresh(
            @Valid @RequestBody RefreshTokenRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(
                authService.refreshSuperAdminToken(body.refreshToken(), body.deviceInfo()),
                request.getRequestURI());
    }

    @PostMapping("/logout")
    public ApiResponse<Map<String, Boolean>> logout(
            @Valid @RequestBody LogoutRequest body,
            HttpServletRequest request) {
        authService.logoutTenant(body.refreshToken());
        return ApiResponse.ok(Map.of("loggedOut", true), request.getRequestURI());
    }

    @PostMapping("/super-admin/logout")
    public ApiResponse<Map<String, Boolean>> superAdminLogout(
            @Valid @RequestBody LogoutRequest body,
            HttpServletRequest request) {
        authService.logoutSuperAdmin(body.refreshToken());
        return ApiResponse.ok(Map.of("loggedOut", true), request.getRequestURI());
    }

    @GetMapping("/me")
    public ApiResponse<AuthenticatedUserInfo> me(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                new AuthenticatedUserInfo(
                        principal.userId(),
                        principal.collegeId(),
                        principal.role(),
                        principal.fullName()),
                request.getRequestURI());
    }
}
