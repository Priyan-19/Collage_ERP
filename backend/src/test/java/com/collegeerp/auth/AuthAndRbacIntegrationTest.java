package com.collegeerp.auth;

import com.collegeerp.config.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AuthAndRbacIntegrationTest extends AbstractIntegrationTest {

    private static final UUID COL_A = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
    private static final UUID COL_B = UUID.fromString("bbbbbbbb-2222-2222-2222-222222222222");

    private static final String PHONE_PARENT_OK = "9876543210";
    private static final String PHONE_PARENT_LOCKOUT = "9876543211";
    private static final String PHONE_PARENT_COOLDOWN = "9876543212";
    private static final String STAFF_PASSWORD = "StrongPassword@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TestOtpSender testOtpSender;

    @BeforeAll
    void seedAuthUsersAndHierarchy() throws Exception {
        String bcryptHash = passwordEncoder.encode(STAFF_PASSWORD);

        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), "erp_admin", "erp_admin_dev_pass");
                Statement stmt = conn.createStatement()) {

            stmt.execute(
                    """
                            TRUNCATE colleges CASCADE;
                            DELETE FROM users WHERE role = 'SUPER_ADMIN';
                            INSERT INTO colleges (id, code, name) VALUES
                              ('aaaaaaaa-1111-1111-1111-111111111111', 'COL_A', 'Alpha Engineering'),
                              ('bbbbbbbb-2222-2222-2222-222222222222', 'COL_B', 'Beta Science');
                            INSERT INTO programs (id, college_id, code, name, duration_years, total_semesters) VALUES
                              ('aaaaaaaa-aaaa-1111-1111-111111111111', 'aaaaaaaa-1111-1111-1111-111111111111', 'BE', 'B.E', 4, 8);
                            INSERT INTO departments (id, college_id, program_id, code, name) VALUES
                              ('aaaaaaaa-aaaa-2222-1111-111111111111', 'aaaaaaaa-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-1111-1111-111111111111', 'CSE', 'Computer Science');
                            INSERT INTO batches (id, college_id, program_id, name, start_year, end_year, current_semester) VALUES
                              ('aaaaaaaa-aaaa-3333-1111-111111111111', 'aaaaaaaa-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-1111-1111-111111111111', '2024-2028', 2024, 2028, 3);
                            INSERT INTO semesters (id, college_id, batch_id, semester_number, label, is_current) VALUES
                              ('aaaaaaaa-aaaa-4444-1111-111111111111', 'aaaaaaaa-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-3333-1111-111111111111', 3, 'Semester 3', TRUE);
                            INSERT INTO students (id, college_id, reg_no, roll_no, full_name, department_id, batch_id, current_semester_id, section) VALUES
                              ('aaaaaaaa-aaaa-5555-1111-111111111111', 'aaaaaaaa-1111-1111-1111-111111111111', '24CS001', '24CSE01', 'Karthik A', 'aaaaaaaa-aaaa-2222-1111-111111111111', 'aaaaaaaa-aaaa-3333-1111-111111111111', 'aaaaaaaa-aaaa-4444-1111-111111111111', 'A');
                            """);

            try (PreparedStatement ps = conn.prepareStatement("""
                    INSERT INTO users (id, college_id, role, full_name, phone, email, password_hash)
                    VALUES (?::uuid, ?::uuid, ?, ?, ?, ?, ?)
                    """)) {
                insertUser(ps, "99999999-0000-0000-0000-000000000001", null, "SUPER_ADMIN", "SaaS Owner", null,
                        "owner@erp.local", bcryptHash);
                insertUser(ps, "aaaaaaaa-0000-0000-0000-000000000001", COL_A, "COLLEGE_ADMIN", "Principal A", null,
                        "admin@alpha.edu", bcryptHash);
                insertUser(ps, "aaaaaaaa-0000-0000-0000-000000000002", COL_A, "COE", "Controller A", null,
                        "coe@alpha.edu", bcryptHash);
                insertUser(ps, "aaaaaaaa-0000-0000-0000-000000000003", COL_A, "HOD", "HOD CSE", null, "hod@alpha.edu",
                        bcryptHash);
                insertUser(ps, "aaaaaaaa-0000-0000-0000-000000000004", COL_A, "FACULTY", "Prof A", null,
                        "faculty@alpha.edu", bcryptHash);
                insertUser(ps, "aaaaaaaa-0000-0000-0000-000000000005", COL_A, "ACCOUNTS", "Accounts A", null,
                        "accounts@alpha.edu", bcryptHash);
                insertUser(ps, "aaaaaaaa-0000-0000-0000-000000000010", COL_A, "PARENT", "Ramesh A", PHONE_PARENT_OK,
                        null, null);
                insertUser(ps, "aaaaaaaa-0000-0000-0000-000000000011", COL_A, "PARENT", "Suresh Lockout",
                        PHONE_PARENT_LOCKOUT, null, null);
                insertUser(ps, "aaaaaaaa-0000-0000-0000-000000000012", COL_A, "PARENT", "Mahesh Cooldown",
                        PHONE_PARENT_COOLDOWN, null, null);
            }

            stmt.execute(
                    """
                            INSERT INTO parents (user_id, college_id, primary_phone) VALUES
                              ('aaaaaaaa-0000-0000-0000-000000000010', 'aaaaaaaa-1111-1111-1111-111111111111', '9876543210');
                            INSERT INTO student_parent_map (college_id, parent_user_id, student_id, relationship, is_primary) VALUES
                              ('aaaaaaaa-1111-1111-1111-111111111111', 'aaaaaaaa-0000-0000-0000-000000000010', 'aaaaaaaa-aaaa-5555-1111-111111111111', 'FATHER', TRUE);
                            """);
        }
    }

    @AfterAll
    void cleanup() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), "erp_admin", "erp_admin_dev_pass");
                Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE colleges CASCADE; DELETE FROM users WHERE role = 'SUPER_ADMIN';");
        }
    }

    private void insertUser(
            PreparedStatement ps,
            String id,
            UUID collegeId,
            String role,
            String fullName,
            String phone,
            String email,
            String passwordHash) throws Exception {
        ps.setString(1, id);
        ps.setString(2, collegeId != null ? collegeId.toString() : null);
        ps.setString(3, role);
        ps.setString(4, fullName);
        ps.setString(5, phone);
        ps.setString(6, email);
        ps.setString(7, passwordHash);
        ps.executeUpdate();
    }

    @Test
    void parentOtpHappyPathReturnsTokensAndMappedWards() throws Exception {
        mockMvc.perform(post("/api/v1/auth/otp/send")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"" + PHONE_PARENT_OK + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.maskedPhone").value("******3210"))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(300));

        String otp = testOtpSender.getLastOtp(COL_A, PHONE_PARENT_OK);
        assertThat(otp).matches("\\d{6}");

        MvcResult verifyResult = mockMvc.perform(post("/api/v1/auth/otp/verify")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"phone":"%s","otp":"%s","deviceInfo":"Pixel-8"}
                        """.formatted(PHONE_PARENT_OK, otp)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.role").value("PARENT"))
                .andExpect(jsonPath("$.data.wards[0].regNo").value("24CS001"))
                .andReturn();

        JsonNode data = objectMapper.readTree(verifyResult.getResponse().getContentAsString()).get("data");
        String accessToken = data.get("accessToken").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("PARENT"))
                .andExpect(jsonPath("$.data.collegeId").value(COL_A.toString()));
    }

    @Test
    void parentOtpLockoutAfterThreeWrongAttempts() throws Exception {
        mockMvc.perform(post("/api/v1/auth/otp/send")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"" + PHONE_PARENT_LOCKOUT + "\"}"))
                .andExpect(status().isOk());

        String realOtp = testOtpSender.getLastOtp(COL_A, PHONE_PARENT_LOCKOUT);
        String wrongOtp = "000000".equals(realOtp) ? "111111" : "000000";

        for (int attempt = 1; attempt <= 2; attempt++) {
            mockMvc.perform(post("/api/v1/auth/otp/verify")
                    .header("X-College-ID", COL_A.toString())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"phone":"%s","otp":"%s"}
                            """.formatted(PHONE_PARENT_LOCKOUT, wrongOtp)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("OTP_INVALID"));
        }

        // 3rd wrong attempt invalidates OTP in Redis
        mockMvc.perform(post("/api/v1/auth/otp/verify")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"phone":"%s","otp":"%s"}
                        """.formatted(PHONE_PARENT_LOCKOUT, wrongOtp)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("OTP_MAX_ATTEMPTS_EXCEEDED"));

        // Even real OTP fails now
        mockMvc.perform(post("/api/v1/auth/otp/verify")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"phone":"%s","otp":"%s"}
                        """.formatted(PHONE_PARENT_LOCKOUT, realOtp)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("OTP_EXPIRED_OR_INVALID"));
    }

    @Test
    void parentOtpCooldownBlocksImmediateResend() throws Exception {
        mockMvc.perform(post("/api/v1/auth/otp/send")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"" + PHONE_PARENT_COOLDOWN + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/otp/send")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"" + PHONE_PARENT_COOLDOWN + "\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("OTP_COOLDOWN"));
    }

    @Test
    void staffLoginRefreshRotationAndReuseDetection() throws Exception {
        JsonNode loginData = loginStaff("faculty@alpha.edu", STAFF_PASSWORD);
        String refresh1 = loginData.get("refreshToken").asText();

        // Wrong password returns 401
        mockMvc.perform(post("/api/v1/auth/login")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"faculty@alpha.edu\",\"password\":\"WrongPassword\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));

        // Rotate refresh1 -> refresh2
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String refresh2 = objectMapper.readTree(refreshResult.getResponse().getContentAsString())
                .get("data").get("refreshToken").asText();

        // Reusing refresh1 triggers reuse detection and revokes refresh2 as well
        mockMvc.perform(post("/api/v1/auth/refresh")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("REFRESH_TOKEN_REUSED"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refresh2 + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("REFRESH_TOKEN_REUSED"));
    }

    @Test
    void superAdminLoginRefreshAndLogoutWithoutCollegeHeader() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/super-admin/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"owner@erp.local\",\"password\":\"" + STAFF_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data.user.collegeId").doesNotExist())
                .andReturn();

        JsonNode data = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("data");
        String accessToken = data.get("accessToken").asText();
        String refresh1 = data.get("refreshToken").asText();

        mockMvc.perform(get("/api/v1/super-admin/_probe")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scope").value("SUPER_ADMIN"));

        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/super-admin/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String refresh2 = objectMapper.readTree(refreshRes.getResponse().getContentAsString())
                .get("data").get("refreshToken").asText();

        mockMvc.perform(post("/api/v1/auth/super-admin/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refresh2 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.loggedOut").value(true));

        mockMvc.perform(post("/api/v1/auth/super-admin/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refresh2 + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("REFRESH_TOKEN_REUSED"));
    }

    @Test
    void crossTenantJwtAndRbacReturn403AndUnauthenticatedReturns401() throws Exception {
        // Unauthenticated protected request -> 401
        mockMvc.perform(get("/api/v1/admin/_probe")
                .header("X-College-ID", COL_A.toString()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        String facultyJwt = loginStaff("faculty@alpha.edu", STAFF_PASSWORD).get("accessToken").asText();
        String coeJwt = loginStaff("coe@alpha.edu", STAFF_PASSWORD).get("accessToken").asText();
        String adminJwt = loginStaff("admin@alpha.edu", STAFF_PASSWORD).get("accessToken").asText();
        String accountsJwt = loginStaff("accounts@alpha.edu", STAFF_PASSWORD).get("accessToken").asText();
        String hodJwt = loginStaff("hod@alpha.edu", STAFF_PASSWORD).get("accessToken").asText();

        // Cross-tenant header mismatch -> 403
        mockMvc.perform(get("/api/v1/faculty/_probe")
                .header("X-College-ID", COL_B.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyJwt))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("CROSS_TENANT_ACCESS_DENIED"));

        // Allowed routes per role -> 200
        mockMvc.perform(get("/api/v1/faculty/_probe")
                .header("X-College-ID", COL_A.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/coe/_probe")
                .header("X-College-ID", COL_A.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + coeJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/hod/_probe")
                .header("X-College-ID", COL_A.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + hodJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/accounts/_probe")
                .header("X-College-ID", COL_A.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accountsJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/_probe")
                .header("X-College-ID", COL_A.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk());

        // Cross-role blocked -> 403
        mockMvc.perform(get("/api/v1/coe/_probe")
                .header("X-College-ID", COL_A.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyJwt))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/accounts/_probe")
                .header("X-College-ID", COL_A.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + coeJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/super-admin/_probe")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isForbidden());
    }

    private JsonNode loginStaff(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                .header("X-College-ID", COL_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","deviceInfo":"Web-Chrome"}
                        """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }
}