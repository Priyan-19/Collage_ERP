package com.collegeerp.students;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.academics.dto.CourseDtos.AllocateElectiveRequest;
import com.collegeerp.academics.dto.CourseDtos.CreateCourseRequest;
import com.collegeerp.config.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.collegeerp.students.dto.StudentDtos.CreateStudentRequest;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class StudentBulkImportAndCoursesIntegrationTest extends AbstractIntegrationTest {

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

        @BeforeAll
        void setupHierarchy() throws Exception {
                try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), "erp_admin",
                                "erp_admin_dev_pass");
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

                // Login
                String loginBody = """
                                {"email":"admin.a@example.com","password":"AdminPassword@123"}
                                """;
                MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                                .header("X-College-ID", COLLEGE_A.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody))
                                .andExpect(status().isOk())
                                .andReturn();
                adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                                .path("data").path("accessToken").asText();

                // Create Program -> Department -> Batch -> Semester
                MvcResult progRes = mockMvc.perform(post("/api/v1/admin/programs")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new CreateProgramRequest("BE", "Bachelor of Engineering", (short) 4,
                                                                (short) 8))))
                                .andExpect(status().isCreated())
                                .andReturn();
                UUID programId = UUID.fromString(objectMapper.readTree(progRes.getResponse().getContentAsString())
                                .path("data").path("id").asText());

                MvcResult deptRes = mockMvc.perform(post("/api/v1/admin/departments")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new CreateDepartmentRequest(programId, "CSE", "Computer Science",
                                                                null))))
                                .andExpect(status().isCreated())
                                .andReturn();
                departmentId = UUID.fromString(objectMapper.readTree(deptRes.getResponse().getContentAsString())
                                .path("data").path("id").asText());

                MvcResult batchRes = mockMvc.perform(post("/api/v1/admin/batches")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new CreateBatchRequest(programId, "2024-2028", 2024, 2028, 1))))
                                .andExpect(status().isCreated())
                                .andReturn();
                batchId = UUID.fromString(objectMapper.readTree(batchRes.getResponse().getContentAsString())
                                .path("data").path("id").asText());

                MvcResult semRes = mockMvc.perform(post("/api/v1/admin/semesters")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new CreateSemesterRequest(batchId, 1, "Semester 1",
                                                                LocalDate.of(2024, 8, 1),
                                                                LocalDate.of(2024, 12, 20), true))))
                                .andExpect(status().isCreated())
                                .andReturn();
                semesterId = UUID.fromString(objectMapper.readTree(semRes.getResponse().getContentAsString())
                                .path("data").path("id").asText());
        }

        @Test
        void shouldImport520StudentsUnder3SecondsAndReportValidationErrors() throws Exception {
                StringBuilder csv = new StringBuilder("RegNo,RollNo,Name,Dept,Batch,Sem,Section,ParentPhone,Email\n");
                for (int i = 1; i <= 520; i++) {
                        csv.append(String.format(
                                        "REG%04d,24CS%03d,Student %d,CSE,2024-2028,1,A,98000%05d,parent%d@example.com\n",
                                        i, i, i, i, i));
                }

                MockMultipartFile file = new MockMultipartFile(
                                "file", "students_520.csv", "text/csv",
                                csv.toString().getBytes(StandardCharsets.UTF_8));

                MvcResult importResult = mockMvc.perform(multipart("/api/v1/admin/students/import")
                                .file(file)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString()))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.totalRows").value(520))
                                .andExpect(jsonPath("$.data.importedCount").value(520))
                                .andExpect(jsonPath("$.data.skippedCount").value(0))
                                .andReturn();

                JsonNode data = objectMapper.readTree(importResult.getResponse().getContentAsString()).path("data");
                long durationMs = data.path("durationMs").asLong();
                assertThat(durationMs).isLessThan(3000L);

                // Now test validation report for duplicate RegNo, invalid phone, and unknown
                // Dept
                String badCsv = """
                                RegNo,RollNo,Name,Dept,Batch,Sem,Section,ParentPhone,Email
                                REG0001,24CS001,Duplicate Student,CSE,2024-2028,1,A,9800000001,dup@example.com
                                REG9001,24CS901,Bad Phone Student,CSE,2024-2028,1,A,123,badphone@example.com
                                REG9002,24CS902,Unknown Dept Student,MECH,2024-2028,1,A,9899999991,dept@example.com
                                REG9003,24CS903,Valid Student,CSE,2024-2028,1,B,9899999992,valid@example.com
                                """;
                MockMultipartFile badFile = new MockMultipartFile(
                                "file", "bad_rows.csv", "text/csv", badCsv.getBytes(StandardCharsets.UTF_8));

                mockMvc.perform(multipart("/api/v1/admin/students/import")
                                .file(badFile)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString()))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.totalRows").value(4))
                                .andExpect(jsonPath("$.data.importedCount").value(1))
                                .andExpect(jsonPath("$.data.skippedCount").value(3))
                                .andExpect(jsonPath("$.data.errors.length()").value(3));
        }

        @Test
        void shouldCreateElectiveCourseAndAllocateToStudents() throws Exception {
                MvcResult courseRes = mockMvc.perform(post("/api/v1/admin/courses")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new CreateCourseRequest(
                                                departmentId, 1, "CS101E", "Cloud Computing",
                                                new BigDecimal("3.0"), "ELECTIVE"))))
                                .andExpect(status().isCreated())
                                .andReturn();

                UUID courseId = UUID.fromString(objectMapper.readTree(courseRes.getResponse().getContentAsString())
                                .path("data").path("id").asText());

                // Register a student for elective allocation
                MvcResult studentRes = mockMvc.perform(post("/api/v1/admin/students")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new CreateStudentRequest(
                                                "REG_ELEC_01", "24CS999", "Elective Test Student",
                                                departmentId, batchId, semesterId, "A", null,
                                                "9876543210", "Parent Test", "parent.elec@example.com", "GUARDIAN"))))
                                .andExpect(status().isCreated())
                                .andReturn();

                UUID studentId = UUID.fromString(objectMapper.readTree(studentRes.getResponse().getContentAsString())
                                .path("data").path("id").asText());
                mockMvc.perform(post("/api/v1/admin/courses/" + courseId + "/allocations")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .header("X-College-ID", COLLEGE_A.toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new AllocateElectiveRequest(semesterId, List.of(studentId)))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.studentIds[0]").value(studentId.toString()));
        }
}