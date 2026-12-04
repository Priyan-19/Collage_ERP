package com.collegeerp.circulars;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.academics.dto.CourseDtos.CreateCourseRequest;
import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.CreateAssignmentRequest;
import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.CreateCircularRequest;
import com.collegeerp.config.AbstractIntegrationTest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CircularsAndAssignmentsIntegrationTest extends AbstractIntegrationTest {

    private static final UUID COLLEGE_A = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
    private static final String ADMIN_PASSWORD = "AdminPassword@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private UUID departmentId;
    private UUID semesterId;
    private UUID courseId;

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

            String passwordHash = passwordEncoder.encode(ADMIN_PASSWORD);
            try (PreparedStatement ps = conn.prepareStatement(
                    """
                            INSERT INTO users (id, college_id, role, email, phone, full_name, password_hash, is_active) VALUES
                              ('aaaaaaaa-0000-0000-0000-000000000001', 'aaaaaaaa-1111-1111-1111-111111111111', 'COLLEGE_ADMIN', 'admin.a@example.com', '9000000001', 'Admin Col A', ?, true);
                            """)) {
                ps.setString(1, passwordHash);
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

        UUID programId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/programs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateProgramRequest("BE", "Bachelor of Engineering", (short) 4, (short) 8))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());

        departmentId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateDepartmentRequest(programId, "CSE", "Computer Science", null))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());

        UUID batchId = UUID.fromString(objectMapper.readTree(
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

        courseId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCourseRequest(departmentId, 1, "CS101", "Algorithms",
                                        new BigDecimal("4.0"), "CORE"))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());
    }

    @Test
    void shouldPublishFilterAndDeleteCircular() throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/staff/circulars")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateCircularRequest(
                        "End Semester Exam Fee Notification",
                        "All students must pay exam fees before the deadline.",
                        "EXAM",
                        "DEPARTMENT",
                        departmentId,
                        null,
                        null,
                        null,
                        true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pinned").value(true))
                .andReturn();

        String circularId = objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/staff/circulars")
                .param("targetAudience", "DEPARTMENT")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("End Semester Exam Fee Notification"));

        mockMvc.perform(delete("/api/v1/staff/circulars/" + circularId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk());
    }

    @Test
    void shouldCreateAndListCourseAssignment() throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/faculty/assignments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateAssignmentRequest(
                        courseId,
                        semesterId,
                        "Lab Assignment 1: Sorting",
                        "Implement MergeSort and QuickSort and submit report.",
                        LocalDate.of(2024, 9, 10),
                        20,
                        null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.maxMarks").value(20))
                .andReturn();

        String assignmentId = objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/faculty/assignments")
                .param("courseId", courseId.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("Lab Assignment 1: Sorting"));

        mockMvc.perform(delete("/api/v1/faculty/assignments/" + assignmentId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk());
    }
}