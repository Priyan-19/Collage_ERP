package com.collegeerp.academics;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.academics.dto.CourseDtos.CreateCourseRequest;
import com.collegeerp.academics.dto.TimetableAndCalendarDtos.UpsertCalendarEventRequest;
import com.collegeerp.academics.dto.TimetableAndCalendarDtos.UpsertTimetableSlotRequest;
import com.collegeerp.common.storage.StorageDtos.PresignUploadRequest;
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

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TimetableCalendarAndStorageIntegrationTest extends AbstractIntegrationTest {

    private static final UUID COLLEGE_A = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
    private static final UUID FACULTY_1 = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000010");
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
                              ('aaaaaaaa-0000-0000-0000-000000000001', 'aaaaaaaa-1111-1111-1111-111111111111', 'COLLEGE_ADMIN', 'admin.a@example.com', '9000000001', 'Admin Col A', ?, true),
                              ('aaaaaaaa-0000-0000-0000-000000000010', 'aaaaaaaa-1111-1111-1111-111111111111', 'FACULTY', 'faculty1@example.com', '9000000010', 'Prof. Alan', ?, true);
                            """)) {
                ps.setString(1, passwordHash);
                ps.setString(2, passwordHash);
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
                                new CreateCourseRequest(departmentId, 1, "CS101", "Data Structures",
                                        new BigDecimal("4.0"), "CORE"))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());
    }

    @Test
    void shouldGeneratePresignedUploadAndDownloadUrlsAndBlockCrossTenantAccess() throws Exception {
        MvcResult uploadRes = mockMvc.perform(post("/api/v1/storage/presign-upload")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new PresignUploadRequest("exam-schedule.pdf", "application/pdf", "calendar"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.objectKey", containsString("colleges/" + COLLEGE_A + "/calendar/")))
                .andExpect(jsonPath("$.data.uploadUrl", containsString("X-Amz-Signature")))
                .andReturn();

        String objectKey = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .path("data").path("objectKey").asText();

        mockMvc.perform(get("/api/v1/storage/presign-download")
                .param("objectKey", objectKey)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.downloadUrl", containsString("X-Amz-Signature")));

        // Cross-tenant key must be rejected with 403
        mockMvc.perform(get("/api/v1/storage/presign-download")
                .param("objectKey", "colleges/bbbbbbbb-2222-2222-2222-222222222222/calendar/secret.pdf")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldUpsertTimetableSlotAndRejectFacultyDoubleBooking() throws Exception {
        // Assign Prof. Alan to Section A, MON Period 1
        mockMvc.perform(put("/api/v1/admin/timetable/slot")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpsertTimetableSlotRequest(
                        departmentId, batchId, semesterId, "A", "MON", 1, courseId, FACULTY_1, "LH-101"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roomCode").value("LH-101"));

        // Assigning Prof. Alan to Section B at the same MON Period 1 must return 409
        // Conflict
        mockMvc.perform(put("/api/v1/admin/timetable/slot")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpsertTimetableSlotRequest(
                        departmentId, batchId, semesterId, "B", "MON", 1, courseId, FACULTY_1, "LH-102"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("FACULTY_TIME_CONFLICT"));
    }

    @Test
    void shouldManageAcademicCalendarEvents() throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/v1/admin/calendar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpsertCalendarEventRequest(
                        "CIA I Examinations", "CIA_EXAM",
                        LocalDate.of(2024, 9, 16), LocalDate.of(2024, 9, 21),
                        "Internal Assessment I", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.eventType").value("CIA_EXAM"))
                .andReturn();

        String eventId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/admin/calendar")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("CIA I Examinations"));

        mockMvc.perform(delete("/api/v1/admin/calendar/" + eventId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk());
    }
}