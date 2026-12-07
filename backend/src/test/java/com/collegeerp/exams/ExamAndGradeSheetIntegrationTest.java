package com.collegeerp.exams;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.academics.dto.CourseDtos.CreateCourseRequest;
import com.collegeerp.config.AbstractIntegrationTest;
import com.collegeerp.exams.dto.ExamDtos.BatchMarkRequest;
import com.collegeerp.exams.dto.ExamDtos.CreateExamSessionRequest;
import com.collegeerp.exams.dto.ExamDtos.MarkEntryItem;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ExamAndGradeSheetIntegrationTest extends AbstractIntegrationTest {

    private static final UUID COLLEGE_A = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
    private static final String ADMIN_PASSWORD = "AdminPassword@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String coeToken;
    private UUID semesterId;
    private UUID courseId;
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
                    VALUES (?, ?, 'COLLEGE_ADMIN', 'College Admin', 'admin@exam.edu', ?, true),
                           (?, ?, 'COE', 'Controller of Exams', 'coe@exam.edu', ?, true)
                    """)) {
                ps.setObject(1, UUID.fromString("11111111-1111-1111-1111-111111111111"));
                ps.setObject(2, COLLEGE_A);
                ps.setString(3, hash);
                ps.setObject(4, UUID.fromString("22222222-2222-2222-2222-222222222222"));
                ps.setObject(5, COLLEGE_A);
                ps.setString(6, hash);
                ps.executeUpdate();
            }
        }

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@exam.edu","password":"AdminPassword@123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        MvcResult coeLoginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"coe@exam.edu","password":"AdminPassword@123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        coeToken = objectMapper.readTree(coeLoginRes.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        MvcResult progRes = mockMvc.perform(post("/api/v1/admin/programs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProgramRequest("B.E", "Bachelor of Engineering", (short) 4, (short) 8))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID programId = UUID.fromString(objectMapper.readTree(progRes.getResponse().getContentAsString()).get("data").get("id").asText());

        MvcResult deptRes = mockMvc.perform(post("/api/v1/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateDepartmentRequest(programId, "CSE", "Computer Science", null))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID deptId = UUID.fromString(objectMapper.readTree(deptRes.getResponse().getContentAsString()).get("data").get("id").asText());

        MvcResult batchRes = mockMvc.perform(post("/api/v1/admin/batches")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateBatchRequest(programId, "2024-2028", 2024, 2028, 1))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID batchId = UUID.fromString(objectMapper.readTree(batchRes.getResponse().getContentAsString()).get("data").get("id").asText());

        MvcResult semRes = mockMvc.perform(post("/api/v1/admin/semesters")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateSemesterRequest(batchId, 1, "Sem 1", LocalDate.of(2024, 8, 1), LocalDate.of(2024, 12, 20), true))))
                .andExpect(status().isCreated())
                .andReturn();
        semesterId = UUID.fromString(objectMapper.readTree(semRes.getResponse().getContentAsString()).get("data").get("id").asText());

        MvcResult courseRes = mockMvc.perform(post("/api/v1/admin/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCourseRequest(deptId, 1, "CS101", "Programming", BigDecimal.valueOf(4.0), "CORE"))))
                .andExpect(status().isCreated())
                .andReturn();
        courseId = UUID.fromString(objectMapper.readTree(courseRes.getResponse().getContentAsString()).get("data").get("id").asText());

        MvcResult studRes = mockMvc.perform(post("/api/v1/admin/students")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStudentRequest(
                                "24CS001", "101", "Aarav Sharma", deptId, batchId, semesterId, "A", null,
                                "9876543210", "Parent One", "parent1@exam.edu", "FATHER"))))
                .andExpect(status().isCreated())
                .andReturn();
        studentId = UUID.fromString(objectMapper.readTree(studRes.getResponse().getContentAsString()).get("data").get("id").asText());
    }

    @Test
    void publishEndSemCalculatesCgpaGeneratesGradeSheetPdfAndDispatchesNotification() throws Exception {
        MvcResult sessionRes = mockMvc.perform(post("/api/v1/exams/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coeToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateExamSessionRequest(
                                semesterId, courseId, "END_SEM", "End Sem Dec 2024",
                                BigDecimal.valueOf(100), BigDecimal.valueOf(50)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn();

        UUID sessionId = UUID.fromString(objectMapper.readTree(sessionRes.getResponse().getContentAsString())
                .get("data").get("id").asText());

        mockMvc.perform(post("/api/v1/exams/sessions/" + sessionId + "/marks")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coeToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BatchMarkRequest(List.of(
                                new MarkEntryItem(studentId, BigDecimal.valueOf(92), false, "Excellent")
                        )))))
                .andExpect(status().isOk());

        // College Admin cannot publish results (CoE exclusive)
        mockMvc.perform(post("/api/v1/exams/sessions/" + sessionId + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/exams/sessions/" + sessionId + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coeToken)
                        .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/exams/students/" + studentId + "/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.latestSgpa").value(10.0))
                .andExpect(jsonPath("$.data.cgpa").value(10.0))
                .andExpect(jsonPath("$.data.activeArrears").value(0));

        MvcResult pdfRes = mockMvc.perform(get("/api/v1/exams/students/" + studentId + "/grade-sheet.pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 5)).isEqualTo("%PDF-");

        // Allow async notification thread a brief moment to commit
        Thread.sleep(600);
        mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].eventType").value("RESULT_PUBLISHED"));
    }
}
