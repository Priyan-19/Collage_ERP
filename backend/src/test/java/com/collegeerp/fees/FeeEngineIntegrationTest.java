package com.collegeerp.fees;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.config.AbstractIntegrationTest;
import com.collegeerp.fees.dto.FeeDtos.CreateFeeStructureRequest;
import com.collegeerp.fees.dto.FeeDtos.CreateScholarshipRequest;
import com.collegeerp.fees.dto.FeeDtos.GenerateInvoicesRequest;
import com.collegeerp.students.dto.StudentDtos.CreateStudentRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FeeEngineIntegrationTest extends AbstractIntegrationTest {

    private static final UUID COLLEGE_A = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
    private static final String ADMIN_PASSWORD = "AdminPassword@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String accountsToken;
    private UUID programId;
    private UUID batchId;
    private UUID semesterId;
    private UUID student1Id;

    @BeforeAll
    void setupFixtures() throws Exception {
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), "erp_admin", "erp_admin_dev_pass");
                Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    TRUNCATE colleges CASCADE;
                    TRUNCATE users CASCADE;
                    INSERT INTO colleges (id, code, name, status) VALUES
                      ('aaaaaaaa-1111-1111-1111-111111111111', 'COL_A', 'College Alpha', 'ACTIVE');
                    """);

            String hash = passwordEncoder.encode(ADMIN_PASSWORD);
            try (PreparedStatement ps = conn.prepareStatement(
                    """
                            INSERT INTO users (id, college_id, role, email, phone, full_name, password_hash, is_active) VALUES
                              ('aaaaaaaa-0000-0000-0000-000000000001', 'aaaaaaaa-1111-1111-1111-111111111111', 'COLLEGE_ADMIN', 'admin.a@example.com', '9000000001', 'Admin Col A', ?, true),
                              ('aaaaaaaa-0000-0000-0000-000000000002', 'aaaaaaaa-1111-1111-1111-111111111111', 'ACCOUNTS', 'accounts.a@example.com', '9000000002', 'Accounts Col A', ?, true);
                            """)) {
                ps.setString(1, hash);
                ps.setString(2, hash);
                ps.executeUpdate();
            }
        }

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin.a@example.com\",\"password\":\"AdminPassword@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        MvcResult accountsLoginRes = mockMvc.perform(post("/api/v1/auth/login")
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"accounts.a@example.com\",\"password\":\"AdminPassword@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        accountsToken = objectMapper.readTree(accountsLoginRes.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        programId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/programs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateProgramRequest("BE", "Bachelor of Engineering", (short) 4, (short) 8))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());

        UUID departmentId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateDepartmentRequest(programId, "CSE", "Computer Science", null))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());

        batchId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/batches")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateBatchRequest(programId, "2024-2028", 2024, 2028, 1))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());

        semesterId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/semesters")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateSemesterRequest(batchId, 1, "Semester 1",
                                        LocalDate.of(2024, 8, 1), LocalDate.of(2024, 12, 20), true))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());

        student1Id = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStudentRequest(
                                "FEE001", "24CS001", "Scholar Student",
                                departmentId, batchId, semesterId, "A", null,
                                "9876543211", "Parent 1", "p1@example.com", "FATHER"))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());

        mockMvc.perform(post("/api/v1/admin/students")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateStudentRequest(
                        "FEE002", "24CS002", "Regular Student",
                        departmentId, batchId, semesterId, "A", null,
                        "9876543212", "Parent 2", "p2@example.com", "MOTHER"))))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldGenerateBatchInvoicesWithExactDecimalPrecisionAndScholarships() throws Exception {
        LocalDate dueDate = LocalDate.of(2024, 9, 30);

        // College Admin MUST NOT be allowed to create/update fee structures (403 Forbidden)
        mockMvc.perform(post("/api/v1/accounts/fees/structures")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateFeeStructureRequest(
                        programId, batchId, semesterId, "TUITION", "Semester Tuition",
                        new BigDecimal("50000.00"), dueDate))))
                .andExpect(status().isForbidden());

        // 50000.00 + 22500.50 + 1250.25 = 73750.75 (performed by ACCOUNTS)
        mockMvc.perform(post("/api/v1/accounts/fees/structures")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accountsToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateFeeStructureRequest(
                        programId, batchId, semesterId, "TUITION", "Semester Tuition",
                        new BigDecimal("50000.00"), dueDate))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/accounts/fees/structures")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accountsToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateFeeStructureRequest(
                        programId, batchId, semesterId, "HOSTEL_MESS", "Hostel & Mess",
                        new BigDecimal("22500.50"), dueDate))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/accounts/fees/structures")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accountsToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateFeeStructureRequest(
                        programId, batchId, semesterId, "EXAM_ARREAR", "Exam Fee",
                        new BigDecimal("1250.25"), dueDate))))
                .andExpect(status().isCreated());

        // Student 1 gets First Graduate (25000.00 FIXED) + Merit (10.00% of 73750.75 =
        // 7375.08)
        mockMvc.perform(post("/api/v1/accounts/fees/scholarships")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accountsToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateScholarshipRequest(
                        student1Id, semesterId, "FIRST_GRADUATE", "TN First Graduate",
                        "FIXED", new BigDecimal("25000.00")))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/accounts/fees/scholarships")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accountsToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateScholarshipRequest(
                        student1Id, semesterId, "MERIT", "10% Merit Waiver",
                        "PERCENTAGE", new BigDecimal("10.00")))))
                .andExpect(status().isCreated());

        // Batch generate: 41375.67 + 73750.75 = 115126.42
        mockMvc.perform(post("/api/v1/accounts/fees/invoices/generate")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accountsToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GenerateInvoicesRequest(
                        programId, batchId, semesterId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalStudents").value(2))
                .andExpect(jsonPath("$.data.createdCount").value(2))
                .andExpect(jsonPath("$.data.totalNetBilled").value(115126.42));

        // College Admin CAN view generated invoices (read-only)
        mockMvc.perform(get("/api/v1/accounts/fees/invoices")
                .param("semesterId", semesterId.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }
}