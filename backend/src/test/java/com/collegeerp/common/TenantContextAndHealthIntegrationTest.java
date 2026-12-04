package com.collegeerp.common;

import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.config.AbstractIntegrationTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TenantContextAndHealthIntegrationTest extends AbstractIntegrationTest {

  private static final UUID COLLEGE_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final UUID COLLEGE_B = UUID.fromString("22222222-2222-2222-2222-222222222222");

  @Autowired
  private MockMvc mockMvc;

  @BeforeAll
  void seedTwoCollegesAsAdmin() throws Exception {
    try (Connection conn = DriverManager.getConnection(
        POSTGRES.getJdbcUrl(), "erp_admin", "erp_admin_dev_pass");
        Statement stmt = conn.createStatement()) {
      stmt.execute(
          """
              TRUNCATE colleges CASCADE;
              INSERT INTO colleges (id, code, name) VALUES
                ('11111111-1111-1111-1111-111111111111', 'COL_A', 'Alpha Engineering'),
                ('22222222-2222-2222-2222-222222222222', 'COL_B', 'Beta Science');
              INSERT INTO programs (id, college_id, code, name, duration_years, total_semesters) VALUES
                ('11111111-aaaa-1111-1111-111111111111', '11111111-1111-1111-1111-111111111111', 'BE', 'B.E', 4, 8),
                ('22222222-bbbb-2222-2222-222222222222', '22222222-2222-2222-2222-222222222222', 'BSC', 'B.Sc', 3, 6);
              INSERT INTO departments (id, college_id, program_id, code, name) VALUES
                ('11111111-aaaa-2222-1111-111111111111', '11111111-1111-1111-1111-111111111111', '11111111-aaaa-1111-1111-111111111111', 'CSE', 'CSE'),
                ('22222222-bbbb-3333-2222-222222222222', '22222222-2222-2222-2222-222222222222', '22222222-bbbb-2222-2222-222222222222', 'CS', 'CS');
              INSERT INTO batches (id, college_id, program_id, name, start_year, end_year, current_semester) VALUES
                ('11111111-aaaa-3333-1111-111111111111', '11111111-1111-1111-1111-111111111111', '11111111-aaaa-1111-1111-111111111111', '2024-2028', 2024, 2028, 3),
                ('22222222-bbbb-4444-2222-222222222222', '22222222-2222-2222-2222-222222222222', '22222222-bbbb-2222-2222-222222222222', '2024-2027', 2024, 2027, 3);
              INSERT INTO semesters (id, college_id, batch_id, semester_number, label, is_current) VALUES
                ('11111111-aaaa-4444-1111-111111111111', '11111111-1111-1111-1111-111111111111', '11111111-aaaa-3333-1111-111111111111', 3, 'Sem 3', TRUE),
                ('22222222-bbbb-5555-2222-222222222222', '22222222-2222-2222-2222-222222222222', '22222222-bbbb-4444-2222-222222222222', 3, 'Sem 3', TRUE);
              INSERT INTO students (college_id, reg_no, full_name, department_id, batch_id, current_semester_id, section) VALUES
                ('11111111-1111-1111-1111-111111111111', '24CS001', 'Karthik A', '11111111-aaaa-2222-1111-111111111111', '11111111-aaaa-3333-1111-111111111111', '11111111-aaaa-4444-1111-111111111111', 'A'),
                ('22222222-2222-2222-2222-222222222222', '24CS002', 'Priya B', '22222222-bbbb-3333-2222-222222222222', '22222222-bbbb-4444-2222-222222222222', '22222222-bbbb-5555-2222-222222222222', 'A');
              """);
    }
  }

  @AfterAll
  void cleanupSeedData() throws Exception {
    try (Connection conn = DriverManager.getConnection(
        POSTGRES.getJdbcUrl(), "erp_admin", "erp_admin_dev_pass");
        Statement stmt = conn.createStatement()) {
      stmt.execute("TRUNCATE colleges CASCADE;");
    }
  }

  @Test
  void healthEndpointReturnsUpForPostgresAndRedis() throws Exception {
    mockMvc.perform(get("/api/v1/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.status").value("UP"))
        .andExpect(jsonPath("$.data.postgres").value("UP"))
        .andExpect(jsonPath("$.data.redis").value("UP"));
  }

  @Test
  void openApiDocsAreAccessible() throws Exception {
    mockMvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.info.title", containsString("College ERP")));
  }

  @Test
  @WithMockUser
  void missingAndInvalidTenantHeadersReturn400ApiError() throws Exception {
    mockMvc.perform(get("/api/v1/_test/students"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.error.code").value("TENANT_HEADER_REQUIRED"));

    mockMvc.perform(get("/api/v1/_test/students")
        .header("X-College-ID", "not-a-valid-uuid"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.error.code").value("INVALID_TENANT_ID"));
  }

  @Test
  @WithMockUser
  void tenantHeaderEnforcesPostgresRlsThroughSpringBoot() throws Exception {
    mockMvc.perform(get("/api/v1/_test/students")
        .header("X-College-ID", COLLEGE_A.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.students", contains("24CS001")));

    mockMvc.perform(get("/api/v1/_test/students")
        .header("X-College-ID", COLLEGE_B.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.students", contains("24CS002")));

    assertThat(TenantContext.getCollegeId()).isNull();
  }

  @Test
  @WithMockUser
  void validationErrorReturnsStructuredFieldErrors() throws Exception {
    mockMvc.perform(post("/api/v1/_test/validate")
        .header("X-College-ID", COLLEGE_A.toString())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.error.fieldErrors.name").value("name must not be blank"));
  }
}