package com.collegeerp.attendance;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.academics.dto.CourseDtos.CreateCourseRequest;
import com.collegeerp.attendance.dto.AttendanceDtos.MarkAttendanceRequest;
import com.collegeerp.attendance.dto.AttendanceDtos.StudentAttendanceMark;
import com.collegeerp.attendance.service.AttendanceService;
import com.collegeerp.config.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AttendanceEngineIntegrationTest extends AbstractIntegrationTest {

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
    private UUID batchId;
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

        courseId = UUID.fromString(objectMapper.readTree(
                mockMvc.perform(post("/api/v1/admin/courses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("X-College-ID", COLLEGE_A.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCourseRequest(departmentId, 1, "CS101", "Operating Systems",
                                        new BigDecimal("4.0"), "CORE"))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());
    }

    @Test
    void shouldCalculateExact75PercentThresholdsAndNeededClasses() {
        assertThat(AttendanceService.calculatePercentage(8, 10)).isEqualTo(80.0);
        assertThat(AttendanceService.classifyThreshold(80.0, 10)).isEqualTo("SAFE");
        assertThat(AttendanceService.calculateClassesNeededFor75(8, 10)).isEqualTo(0);

        assertThat(AttendanceService.calculatePercentage(3, 4)).isEqualTo(75.0);
        assertThat(AttendanceService.classifyThreshold(75.0, 4)).isEqualTo("WARNING");
        assertThat(AttendanceService.calculateClassesNeededFor75(3, 4)).isEqualTo(0);

        assertThat(AttendanceService.calculatePercentage(2, 4)).isEqualTo(50.0);
        assertThat(AttendanceService.classifyThreshold(50.0, 4)).isEqualTo("DANGER");
        assertThat(AttendanceService.calculateClassesNeededFor75(2, 4)).isEqualTo(4);
    }

    @Test
    void shouldMark60StudentsQuicklyAndComputeShortageReport() throws Exception {
        StringBuilder csv = new StringBuilder("RegNo,RollNo,Name,Dept,Batch,Sem,Section,ParentPhone,Email\n");
        for (int i = 1; i <= 60; i++) {
            csv.append(String.format(
                    "ATT%03d,24CS%03d,Student %d,CSE,2024-2028,1,A,97000%05d,attp%d@example.com\n",
                    i, i, i, i, i));
        }

        MockMultipartFile file = new MockMultipartFile(
                "file", "att_60.csv", "text/csv", csv.toString().getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/admin/students/import")
                .file(file)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.importedCount").value(60));

        MvcResult rosterRes = mockMvc.perform(get("/api/v1/faculty/attendance/roster")
                .param("departmentId", departmentId.toString())
                .param("batchId", batchId.toString())
                .param("semesterId", semesterId.toString())
                .param("section", "A")
                .param("courseId", courseId.toString())
                .param("sessionDate", "2024-09-02")
                .param("periodNumber", "1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.students.length()").value(60))
                .andReturn();

        JsonNode studentsNode = objectMapper.readTree(rosterRes.getResponse().getContentAsString())
                .path("data").path("students");

        List<StudentAttendanceMark> marks = new ArrayList<>();
        for (int i = 0; i < studentsNode.size(); i++) {
            UUID studentId = UUID.fromString(studentsNode.get(i).path("studentId").asText());
            String status = (i < 3) ? "ABSENT" : (i == 3 ? "OD" : (i == 4 ? "LEAVE" : "PRESENT"));
            marks.add(new StudentAttendanceMark(studentId, status, null));
        }

        MvcResult markRes = mockMvc.perform(post("/api/v1/faculty/attendance/mark")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new MarkAttendanceRequest(
                        departmentId, batchId, semesterId, "A", courseId,
                        LocalDate.of(2024, 9, 2), 1, "Process Scheduling", marks))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalMarked").value(60))
                .andExpect(jsonPath("$.data.presentCount").value(55))
                .andExpect(jsonPath("$.data.absentCount").value(3))
                .andExpect(jsonPath("$.data.odCount").value(1))
                .andExpect(jsonPath("$.data.leaveCount").value(1))
                .andReturn();

        long durationMs = objectMapper.readTree(markRes.getResponse().getContentAsString())
                .path("data").path("durationMs").asLong();
        assertThat(durationMs).isLessThan(2000L);

        mockMvc.perform(get("/api/v1/faculty/attendance/shortage-report")
                .param("departmentId", departmentId.toString())
                .param("batchId", batchId.toString())
                .param("semesterId", semesterId.toString())
                .param("section", "A")
                .param("courseId", courseId.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(60))
                .andExpect(jsonPath("$.data[0].thresholdStatus").value("DANGER"))
                .andExpect(jsonPath("$.data[3].thresholdStatus").value("SAFE"));
    }
}