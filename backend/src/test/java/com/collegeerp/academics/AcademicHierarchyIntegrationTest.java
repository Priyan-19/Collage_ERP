package com.collegeerp.academics;

import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.config.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AcademicHierarchyIntegrationTest extends AbstractIntegrationTest {

    private static final UUID COLLEGE_A = UUID.fromString("aaaaaaaa-1111-1111-1111-111111111111");
    private static final UUID COLLEGE_B = UUID.fromString("bbbbbbbb-2222-2222-2222-222222222222");

    private static final String ADMIN_PASSWORD = "AdminPassword@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminTokenColA;
    private String adminTokenColB;

    @BeforeAll
    void seedCollegesAndAdmins() throws Exception {
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), "erp_admin", "erp_admin_dev_pass");
                Statement stmt = conn.createStatement()) {

            stmt.execute("""
                        TRUNCATE colleges CASCADE;
                        TRUNCATE users CASCADE;
                        INSERT INTO colleges (id, code, name, status) VALUES
                          ('aaaaaaaa-1111-1111-1111-111111111111', 'COL_A', 'College Alpha', 'ACTIVE'),
                          ('bbbbbbbb-2222-2222-2222-222222222222', 'COL_B', 'College Beta', 'ACTIVE');
                    """);

            String passwordHash = passwordEncoder.encode(ADMIN_PASSWORD);

            try (PreparedStatement ps = conn.prepareStatement(
                    """
                                INSERT INTO users (id, college_id, role, email, phone, full_name, password_hash, is_active) VALUES
                                  ('aaaaaaaa-0000-0000-0000-000000000001', 'aaaaaaaa-1111-1111-1111-111111111111', 'COLLEGE_ADMIN', 'admin.a@example.com', '9000000001', 'Admin Col A', ?, true),
                                  ('bbbbbbbb-0000-0000-0000-000000000001', 'bbbbbbbb-2222-2222-2222-222222222222', 'COLLEGE_ADMIN', 'admin.b@example.com', '9000000002', 'Admin Col B', ?, true);
                            """)) {
                ps.setString(1, passwordHash);
                ps.setString(2, passwordHash);
                ps.executeUpdate();
            }
        }

        adminTokenColA = loginStaff("admin.a@example.com", ADMIN_PASSWORD, COLLEGE_A);
        adminTokenColB = loginStaff("admin.b@example.com", ADMIN_PASSWORD, COLLEGE_B);
    }

    private String loginStaff(String email, String password, UUID collegeId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .header("X-College-ID", collegeId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                            {
                              "email": "%s",
                              "password": "%s"
                            }
                        """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }

    @Test
    void shouldCreateAndRetrieveFullAcademicHierarchyInCollegeA() throws Exception {
        // 1. Create Program
        CreateProgramRequest progReq = new CreateProgramRequest("BTECH", "Bachelor of Technology", (short) 4,
                (short) 8);
        MvcResult progRes = mockMvc.perform(post("/api/v1/admin/programs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokenColA)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(progReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("BTECH"))
                .andReturn();

        UUID programId = UUID.fromString(
                objectMapper.readTree(progRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // 2. Create Department
        CreateDepartmentRequest deptReq = new CreateDepartmentRequest(programId, "CSE", "Computer Science", null);
        mockMvc.perform(post("/api/v1/admin/departments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokenColA)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(deptReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("CSE"));

        // 3. Create Batch
        CreateBatchRequest batchReq = new CreateBatchRequest(programId, "2024-2028", 2024, 2028, 1);
        MvcResult batchRes = mockMvc.perform(post("/api/v1/admin/batches")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokenColA)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(batchReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("2024-2028"))
                .andReturn();

        UUID batchId = UUID.fromString(
                objectMapper.readTree(batchRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // 4. Create Semester
        CreateSemesterRequest semReq = new CreateSemesterRequest(batchId, 1, "Semester 1", LocalDate.now(),
                LocalDate.now().plusMonths(5), true);
        mockMvc.perform(post("/api/v1/admin/semesters")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokenColA)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(semReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.label").value("Semester 1"));

        // 5. Query listings for College A
        mockMvc.perform(get("/api/v1/admin/programs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokenColA)
                .header("X-College-ID", COLLEGE_A.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        // 6. Verify College B CANNOT see College A's programs (Tenant Isolation)
        mockMvc.perform(get("/api/v1/admin/programs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokenColB)
                .header("X-College-ID", COLLEGE_B.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void shouldRejectCreatingDepartmentWithForeignProgramId() throws Exception {
        // College A creates a program
        CreateProgramRequest progReq = new CreateProgramRequest("MECH", "Mechanical Engineering", (short) 4, (short) 8);
        MvcResult progRes = mockMvc.perform(post("/api/v1/admin/programs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokenColA)
                .header("X-College-ID", COLLEGE_A.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(progReq)))
                .andExpect(status().isCreated())
                .andReturn();

        UUID colAProgramId = UUID.fromString(
                objectMapper.readTree(progRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // College B attempts to attach department to College A's program -> Must be
        // rejected (400 Bad Request)
        CreateDepartmentRequest invalidDeptReq = new CreateDepartmentRequest(colAProgramId, "MECH-B", "Mechanical B",
                null);
        mockMvc.perform(post("/api/v1/admin/departments")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminTokenColB)
                .header("X-College-ID", COLLEGE_B.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidDeptReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("Referenced Program ID does not belong to this college"));
    }
}