package com.collegeerp.leave;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.academics.dto.CourseDtos.CreateCourseRequest;
import com.collegeerp.attendance.dto.AttendanceDtos.MarkAttendanceRequest;
import com.collegeerp.attendance.dto.AttendanceDtos.StudentAttendanceMark;
import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.common.security.JwtService;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.config.AbstractIntegrationTest;
import com.collegeerp.leave.dto.LeaveOdDtos.CreateLeaveOdRequest;
import com.collegeerp.leave.dto.LeaveOdDtos.ReviewDecisionRequest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LeaveOdWorkflowIntegrationTest extends AbstractIntegrationTest {

    private static final UUID COLLEGE_A = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
    private static final UUID FACULTY_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000010");
    private static final UUID HOD_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000011");
    private static final String STAFF_PASSWORD = "AdminPassword@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private String adminToken;
    private String facultyToken;
    private String hodToken;

    private UUID departmentId;
    private UUID batchId;
    private UUID semesterId;
    private UUID courseId;
    private UUID studentId;
    private String parentToken;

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

            String hash = passwordEncoder.encode(STAFF_PASSWORD);
            try (PreparedStatement ps = conn.prepareStatement(
                    """
                            INSERT INTO users (id, college_id, role, email, phone, full_name, password_hash, is_active) VALUES
                              ('aaaaaaaa-0000-0000-0000-000000000001', 'aaaaaaaa-1111-1111-1111-111111111111', 'COLLEGE_ADMIN', 'admin.a@example.com', '9000000001', 'Admin Col A', ?, true),
                              ('aaaaaaaa-0000-0000-0000-000000000010', 'aaaaaaaa-1111-1111-1111-111111111111', 'FACULTY', 'mentor@example.com', '9000000010', 'Mentor Faculty', ?, true),
                              ('aaaaaaaa-0000-0000-0000-000000000011', 'aaaaaaaa-1111-1111-1111-111111111111', 'HOD', 'hod@example.com', '9000000011', 'Dept HOD', ?, true);
                            """)) {
                ps.setString(1, hash);
                ps.setString(2, hash);
                ps.setString(3, hash);
                ps.executeUpdate();
            }
        }

        adminToken = login("admin.a@example.com");
        facultyToken = login("mentor@example.com");
        hodToken = login("hod@example.com");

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
                                new CreateDepartmentRequest(programId, "CSE", "Computer Science", HOD_ID))))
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
                                new CreateCourseRequest(departmentId, 1, "CS101", "Computer Networks",
                                        new BigDecimal("4.0"), "CORE"))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString())
                .path("data").path("id").asText());

        MvcResult studentRes = mockMvc.perform(post("/api/v1/admin/students")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateStudentRequest(
                        "LOD001", "24CS001", "Ward One",
                        departmentId, batchId, semesterId, "A", FACULTY_ID,
                        "9876543210", "Parent One", "parent1@example.com", "FATHER"))))
                .andExpect(status().isCreated())
                .andReturn();
        studentId = UUID.fromString(objectMapper.readTree(studentRes.getResponse().getContentAsString())
                .path("data").path("id").asText());

        // Fetch linked parent user ID from DB and mint a PARENT JWT
        UUID parentUserId;
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), "erp_admin", "erp_admin_dev_pass");
                PreparedStatement ps = conn
                        .prepareStatement("SELECT parent_user_id FROM student_parent_map WHERE student_id = ?")) {
            ps.setObject(1, studentId);
            var rs = ps.executeQuery();
            rs.next();
            parentUserId = (UUID) rs.getObject(1);
        }
        parentToken = jwtService.generateAccessToken(
                new UserPrincipal(parentUserId, COLLEGE_A, UserRole.PARENT, "Parent One", "9876543210", true));
    }

    private String login(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + STAFF_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }

    @Test
    void shouldCompleteMentorToHodChainAndAutoSyncAttendanceToOd() throws Exception {
        LocalDate targetDate = LocalDate.of(2024, 9, 10);

        // 1. Faculty marks student ABSENT on 2024-09-10 Period 1
        mockMvc.perform(post("/api/v1/faculty/attendance/mark")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new MarkAttendanceRequest(
                        departmentId, batchId, semesterId, "A", courseId, targetDate, 1, "TCP/IP",
                        List.of(new StudentAttendanceMark(studentId, "ABSENT", null))))))
                .andExpect(status().isOk());

        // 2. Parent submits ON_DUTY request for 2024-09-10
        MvcResult submitRes = mockMvc.perform(post("/api/v1/parent/leave-od")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + parentToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateLeaveOdRequest(
                        studentId, "ON_DUTY", targetDate, targetDate,
                        "Attending National Hackathon", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.approvalStage").value("PENDING_MENTOR"))
                .andReturn();

        String requestId = objectMapper.readTree(submitRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // 3. Mentor approves -> PENDING_HOD
        mockMvc.perform(post("/api/v1/staff/leave-od/" + requestId + "/mentor-decision")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new ReviewDecisionRequest("APPROVE", "Verified participation letter"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStage").value("PENDING_HOD"));

        // 4. HOD approves -> APPROVED + Auto-Syncs 1 attendance record
        mockMvc.perform(post("/api/v1/staff/leave-od/" + requestId + "/hod-decision")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + hodToken)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new ReviewDecisionRequest("APPROVE", "Approved OD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStage").value("APPROVED"))
                .andExpect(jsonPath("$.data.syncedAttendanceCount").value(1));

        // 5. Verify attendance roster now shows OD instead of ABSENT
        mockMvc.perform(get("/api/v1/faculty/attendance/roster")
                .param("departmentId", departmentId.toString())
                .param("batchId", batchId.toString())
                .param("semesterId", semesterId.toString())
                .param("section", "A")
                .param("courseId", courseId.toString())
                .param("sessionDate", "2024-09-10")
                .param("periodNumber", "1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.students[0].status").value("OD"));
    }
}