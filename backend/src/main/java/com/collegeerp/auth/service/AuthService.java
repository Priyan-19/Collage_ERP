package com.collegeerp.auth.service;

import com.collegeerp.auth.domain.RefreshTokenEntity;
import com.collegeerp.auth.domain.UserEntity;
import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.auth.dto.AuthDtos.AuthTokenResponse;
import com.collegeerp.auth.dto.AuthDtos.AuthenticatedUserInfo;
import com.collegeerp.auth.dto.AuthDtos.SendOtpResponse;
import com.collegeerp.auth.dto.AuthDtos.StaffLoginRequest;
import com.collegeerp.auth.dto.AuthDtos.VerifyOtpRequest;
import com.collegeerp.auth.repository.ParentWardRepository;
import com.collegeerp.auth.repository.ParentWardRepository.WardSummary;
import com.collegeerp.auth.repository.RefreshTokenRepository;
import com.collegeerp.auth.repository.SuperAdminAuthRepository;
import com.collegeerp.auth.repository.SuperAdminAuthRepository.SuperAdminRecord;
import com.collegeerp.auth.repository.SuperAdminAuthRepository.SuperAdminRefreshRecord;
import com.collegeerp.auth.repository.UserRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.security.JwtService;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.common.tenant.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ParentWardRepository parentWardRepository;
    private final SuperAdminAuthRepository superAdminAuthRepository;
    private final OtpService otpService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            ParentWardRepository parentWardRepository,
            SuperAdminAuthRepository superAdminAuthRepository,
            OtpService otpService,
            JwtService jwtService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.parentWardRepository = parentWardRepository;
        this.superAdminAuthRepository = superAdminAuthRepository;
        this.otpService = otpService;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public SendOtpResponse sendParentOtp(String phone) {
        UUID collegeId = TenantContext.requireCollegeId();
        ensureCollegeActive(collegeId);

        userRepository.findByCollegeIdAndPhoneAndRoleAndIsActiveTrue(collegeId, phone, UserRole.PARENT)
                .orElseThrow(() -> new BusinessRuleException(
                        HttpStatus.NOT_FOUND,
                        "PARENT_NOT_FOUND",
                        "No active parent account found for this mobile number"));

        long ttlSeconds = otpService.issueOtp(collegeId, phone);
        String maskedPhone = "******" + phone.substring(phone.length() - 4);
        return new SendOtpResponse(maskedPhone, ttlSeconds);
    }

    @Transactional
    public AuthTokenResponse verifyParentOtp(VerifyOtpRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();
        ensureCollegeActive(collegeId);

        otpService.verifyOtp(collegeId, request.phone(), request.otp());

        UserEntity parent = userRepository
                .findByCollegeIdAndPhoneAndRoleAndIsActiveTrue(collegeId, request.phone(), UserRole.PARENT)
                .orElseThrow(() -> new BusinessRuleException(
                        HttpStatus.UNAUTHORIZED,
                        "ACCOUNT_INACTIVE",
                        "Parent account is inactive or missing"));

        List<WardSummary> wards = parentWardRepository.findWardsByParentUserId(parent.getId());
        return issueTenantTokens(parent, request.deviceInfo(), wards);
    }

    @Transactional
    public AuthTokenResponse loginStaff(StaffLoginRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();
        ensureCollegeActive(collegeId);

        UserEntity staff = userRepository
                .findByCollegeIdAndEmailIgnoreCaseAndIsActiveTrue(collegeId, request.email().trim())
                .orElseThrow(() -> new BusinessRuleException(
                        HttpStatus.UNAUTHORIZED,
                        "INVALID_CREDENTIALS",
                        "Invalid email or password"));

        if (staff.getRole() == UserRole.PARENT || staff.getRole() == UserRole.SUPER_ADMIN) {
            throw new BusinessRuleException(
                    HttpStatus.FORBIDDEN,
                    "ROLE_LOGIN_NOT_ALLOWED",
                    "Use the appropriate login portal for this account");
        }

        if (staff.getPasswordHash() == null || !passwordEncoder.matches(request.password(), staff.getPasswordHash())) {
            throw new BusinessRuleException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS",
                    "Invalid email or password");
        }

        return issueTenantTokens(staff, request.deviceInfo(), null);
    }

    @Transactional
    public AuthTokenResponse loginSuperAdmin(StaffLoginRequest request) {
        SuperAdminRecord admin = superAdminAuthRepository.findByEmail(request.email().trim())
                .orElseThrow(() -> new BusinessRuleException(
                        HttpStatus.UNAUTHORIZED,
                        "INVALID_CREDENTIALS",
                        "Invalid email or password"));

        if (!admin.isActive() || admin.passwordHash() == null
                || !passwordEncoder.matches(request.password(), admin.passwordHash())) {
            throw new BusinessRuleException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS",
                    "Invalid email or password");
        }

        UserPrincipal principal = new UserPrincipal(
                admin.id(),
                null,
                UserRole.SUPER_ADMIN,
                admin.fullName(),
                admin.email(),
                true);

        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();
        superAdminAuthRepository.insertRefreshToken(
                admin.id(),
                jwtService.sha256Hex(rawRefreshToken),
                request.deviceInfo(),
                jwtService.refreshTokenExpiresAt());

        return new AuthTokenResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtService.accessTokenTtlSeconds(),
                new AuthenticatedUserInfo(admin.id(), null, UserRole.SUPER_ADMIN, admin.fullName()),
                null);
    }

    @Transactional(noRollbackFor = BusinessRuleException.class)
    public AuthTokenResponse refreshTenantToken(String rawRefreshToken, String deviceInfo) {
        UUID collegeId = TenantContext.requireCollegeId();
        ensureCollegeActive(collegeId);

        String tokenHash = jwtService.sha256Hex(rawRefreshToken);
        RefreshTokenEntity existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessRuleException(
                        HttpStatus.UNAUTHORIZED,
                        "INVALID_REFRESH_TOKEN",
                        "Refresh token is invalid"));

        if (!collegeId.equals(existing.getCollegeId())) {
            throw new BusinessRuleException(
                    HttpStatus.FORBIDDEN,
                    "CROSS_TENANT_ACCESS_DENIED",
                    "Refresh token does not belong to this college");
        }

        if (existing.isRevoked()) {
            log.warn("Refresh token reuse detected for userId={} collegeId={}", existing.getUserId(), collegeId);
            refreshTokenRepository.revokeAllActiveByUserId(existing.getUserId(), Instant.now());
            throw new BusinessRuleException(
                    HttpStatus.UNAUTHORIZED,
                    "REFRESH_TOKEN_REUSED",
                    "Refresh token was already used; all active sessions revoked");
        }

        if (existing.isExpired()) {
            throw new BusinessRuleException(
                    HttpStatus.UNAUTHORIZED,
                    "REFRESH_TOKEN_EXPIRED",
                    "Refresh token has expired");
        }

        UserEntity user = userRepository.findByIdAndCollegeIdAndIsActiveTrue(existing.getUserId(), collegeId)
                .orElseThrow(() -> new BusinessRuleException(
                        HttpStatus.UNAUTHORIZED,
                        "ACCOUNT_INACTIVE",
                        "User account is inactive"));

        existing.revokeNow();
        refreshTokenRepository.save(existing);

        List<WardSummary> wards = (user.getRole() == UserRole.PARENT)
                ? parentWardRepository.findWardsByParentUserId(user.getId())
                : null;
        return issueTenantTokens(user, deviceInfo, wards);
    }

    @Transactional(noRollbackFor = BusinessRuleException.class)
    public AuthTokenResponse refreshSuperAdminToken(String rawRefreshToken, String deviceInfo) {
        String tokenHash = jwtService.sha256Hex(rawRefreshToken);
        SuperAdminRefreshRecord existing = superAdminAuthRepository.findRefreshToken(tokenHash)
                .orElseThrow(() -> new BusinessRuleException(
                        HttpStatus.UNAUTHORIZED,
                        "INVALID_REFRESH_TOKEN",
                        "Refresh token is invalid"));

        if (existing.isRevoked()) {
            log.warn("SuperAdmin refresh token reuse detected for userId={}", existing.userId());
            superAdminAuthRepository.revokeAllRefreshTokens(existing.userId());
            throw new BusinessRuleException(
                    HttpStatus.UNAUTHORIZED,
                    "REFRESH_TOKEN_REUSED",
                    "Refresh token was already used; all active sessions revoked");
        }

        if (existing.isExpired() || !existing.isActive()) {
            throw new BusinessRuleException(
                    HttpStatus.UNAUTHORIZED,
                    "REFRESH_TOKEN_EXPIRED",
                    "Refresh token is expired or account is inactive");
        }

        superAdminAuthRepository.revokeRefreshToken(tokenHash);

        UserPrincipal principal = new UserPrincipal(
                existing.userId(),
                null,
                UserRole.SUPER_ADMIN,
                existing.fullName(),
                existing.email(),
                true);

        String accessToken = jwtService.generateAccessToken(principal);
        String newRefreshToken = jwtService.generateOpaqueRefreshToken();
        superAdminAuthRepository.insertRefreshToken(
                existing.userId(),
                jwtService.sha256Hex(newRefreshToken),
                deviceInfo,
                jwtService.refreshTokenExpiresAt());

        return new AuthTokenResponse(
                accessToken,
                newRefreshToken,
                "Bearer",
                jwtService.accessTokenTtlSeconds(),
                new AuthenticatedUserInfo(existing.userId(), null, UserRole.SUPER_ADMIN, existing.fullName()),
                null);
    }

    @Transactional
    public void logoutTenant(String rawRefreshToken) {
        UUID collegeId = TenantContext.requireCollegeId();
        String tokenHash = jwtService.sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (collegeId.equals(token.getCollegeId()) && !token.isRevoked()) {
                token.revokeNow();
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional
    public void logoutSuperAdmin(String rawRefreshToken) {
        superAdminAuthRepository.revokeRefreshToken(jwtService.sha256Hex(rawRefreshToken));
    }

    private AuthTokenResponse issueTenantTokens(
            UserEntity user,
            String deviceInfo,
            List<WardSummary> wards) {
        String identifier = (user.getEmail() != null) ? user.getEmail() : user.getPhone();
        UserPrincipal principal = new UserPrincipal(
                user.getId(),
                user.getCollegeId(),
                user.getRole(),
                user.getFullName(),
                identifier,
                user.isActive());

        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();

        RefreshTokenEntity refreshEntity = new RefreshTokenEntity(
                user.getCollegeId(),
                user.getId(),
                jwtService.sha256Hex(rawRefreshToken),
                deviceInfo,
                jwtService.refreshTokenExpiresAt());
        refreshTokenRepository.save(refreshEntity);

        return new AuthTokenResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtService.accessTokenTtlSeconds(),
                new AuthenticatedUserInfo(user.getId(), user.getCollegeId(), user.getRole(), user.getFullName()),
                wards);
    }

    private void ensureCollegeActive(UUID collegeId) {
        if (!parentWardRepository.isCollegeActive(collegeId)) {
            throw new BusinessRuleException(
                    HttpStatus.FORBIDDEN,
                    "COLLEGE_INACTIVE_OR_NOT_FOUND",
                    "College is inactive or does not exist");
        }
    }
}