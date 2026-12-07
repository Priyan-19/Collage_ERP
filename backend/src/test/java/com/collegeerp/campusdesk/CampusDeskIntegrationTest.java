package com.collegeerp.campusdesk;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.campusdesk.dto.CampusDeskDtos.CreateGrievanceRequest;
import com.collegeerp.campusdesk.dto.CampusDeskDtos.IssueBookRequest;
import com.collegeerp.campusdesk.dto.CampusDeskDtos.ResolveGrievanceRequest;
import com.collegeerp.config.AbstractIntegrationTest;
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

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CampusDeskIntegrationTest extends AbstractIntegrationTest {

    private static final UUID COLLEGE_A = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
    private static final String ADMIN_PASSWORD = "AdminPassword@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private UUID studentId;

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
            try (PreparedStatement ps = conn.prepareStatement("""
                    INSERT INTO users (id, college_id, role, full_name, email, password_hash, is_active)
                    VALUES (?, ?, 'COLLEGE_ADMIN', 'College Admin', 'admin@desk.edu', ?, true)
                    """)) {
                ps.setObject(1, UUID.fromString("11111111-1111-1111-1111-111111111111"));
                ps.setObject(2, COLLEGE_A);
                ps.setString(3, hash);
                ps.executeUpdate();
            }
        }

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@desk.edu","password":"AdminPassword@123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        UUID programId = UUID.fromString(objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/programs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProgramRequest("B.E", "Engineering", (short) 4, (short) 8))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("data").get("id").asText());

        UUID deptId = UUID.fromString(objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateDepartmentRequest(programId, "CSE", "Computer Science", null))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("data").get("id").asText());

        UUID batchId = UUID.fromString(objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/batches")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateBatchRequest(programId, "2024-2028", 2024, 2028, 1))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("data").get("id").asText());

        UUID semesterId = UUID.fromString(objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/semesters")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateSemesterRequest(batchId, 1, "Sem 1", LocalDate.of(2024, 8, 1), LocalDate.of(2024, 12, 20), true))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("data").get("id").asText());

        studentId = UUID.fromString(objectMapper.readTree(mockMvc.perform(post("/api/v1/admin/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStudentRequest(
                                "24CS099", "199", "Priya Nair", deptId, batchId, semesterId, "A", null,
                                "9876500001", "Parent Nair", "parent99@desk.edu", "MOTHER"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("data").get("id").asText());
    }

    @Test
    void libraryLoansGrievanceResolutionAndDirectoryWorkEndToEnd() throws Exception {
        // 1. Issue & return overdue book (2 days overdue => 10.00 fine)
        MvcResult loanRes = mockMvc.perform(post("/api/v1/campus/library/loans")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new IssueBookRequest(
                                studentId, "Clean Code", "978-0132350884",
                                LocalDate.now().minusDays(16), LocalDate.now().minusDays(2)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OVERDUE"))
                .andReturn();

        UUID loanId = UUID.fromString(objectMapper.readTree(loanRes.getResponse().getContentAsString())
                .get("data").get("id").asText());

        mockMvc.perform(post("/api/v1/campus/library/loans/" + loanId + "/return")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RETURNED"))
                .andExpect(jsonPath("$.data.fineAmount").value(10.0));

        // 2. Create & resolve grievance ticket
        MvcResult ticketRes = mockMvc.perform(post("/api/v1/campus/grievances")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGrievanceRequest(
                                studentId, "ACADEMIC", "Lab Timing Clash", "Need lab batch swap"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn();

        UUID ticketId = UUID.fromString(objectMapper.readTree(ticketRes.getResponse().getContentAsString())
                .get("data").get("id").asText());

        mockMvc.perform(patch("/api/v1/campus/grievances/" + ticketId + "/resolve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResolveGrievanceRequest(
                                "RESOLVED", "Swapped to Batch B2"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        // 3. Directory lists active staff
        mockMvc.perform(get("/api/v1/campus/directory")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].fullName").value("College Admin"));
    }
}
