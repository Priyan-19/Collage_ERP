package com.collegeerp.auth;

import com.collegeerp.auth.config.JwtProperties;
import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.common.security.JwtService;
import com.collegeerp.common.security.UserPrincipal;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET = "unit-test-secret-key-at-least-32-bytes-long";

    private JwtService createService(String secret, long accessTtlMinutes) throws Exception {
        JwtService service = new JwtService(new JwtProperties("college-erp-api", secret, accessTtlMinutes, 30));
        Method init = JwtService.class.getDeclaredMethod("init");
        init.setAccessible(true);
        init.invoke(service);
        return service;
    }

    @Test
    void rejectsShortJwtSecretOnInit() throws Exception {
        JwtService service = new JwtService(new JwtProperties("college-erp-api", "too-short", 15, 30));
        Method init = JwtService.class.getDeclaredMethod("init");
        init.setAccessible(true);

        assertThatThrownBy(() -> init.invoke(service))
                .hasCauseInstanceOf(IllegalStateException.class);
    }

    @Test
    void generatesAndParsesTenantAndSuperAdminTokens() throws Exception {
        JwtService service = createService(VALID_SECRET, 15);
        UUID userId = UUID.randomUUID();
        UUID collegeId = UUID.randomUUID();

        String tenantJwt = service.generateAccessToken(
                new UserPrincipal(userId, collegeId, UserRole.PARENT, "Ramesh", "9876543210", true));
        UserPrincipal parsedTenant = service.parseAndExtractPrincipal(tenantJwt);
        assertThat(parsedTenant.userId()).isEqualTo(userId);
        assertThat(parsedTenant.collegeId()).isEqualTo(collegeId);
        assertThat(parsedTenant.role()).isEqualTo(UserRole.PARENT);

        String superAdminJwt = service.generateAccessToken(
                new UserPrincipal(userId, null, UserRole.SUPER_ADMIN, "Owner", "owner@erp.local", true));
        UserPrincipal parsedSuper = service.parseAndExtractPrincipal(superAdminJwt);
        assertThat(parsedSuper.collegeId()).isNull();
        assertThat(parsedSuper.role()).isEqualTo(UserRole.SUPER_ADMIN);
    }

    @Test
    void rejectsTamperedToken() throws Exception {
        JwtService service = createService(VALID_SECRET, 15);
        String jwt = service.generateAccessToken(
                new UserPrincipal(UUID.randomUUID(), UUID.randomUUID(), UserRole.FACULTY, "Prof", "prof@col.edu",
                        true));
        String tampered = jwt.substring(0, jwt.length() - 2) + "xx";

        assertThatThrownBy(() -> service.parseAndExtractPrincipal(tampered))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void sha256HexIsDeterministic64Chars() throws Exception {
        JwtService service = createService(VALID_SECRET, 15);
        String h1 = service.sha256Hex("sample-refresh-token");
        String h2 = service.sha256Hex("sample-refresh-token");

        assertThat(h1).hasSize(64).isEqualTo(h2);
    }
}