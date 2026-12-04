package com.collegeerp.common;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.tenant.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/_test")
public class TenantProbeController {

    private final JdbcTemplate jdbcTemplate;

    public TenantProbeController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/students")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> listStudents(HttpServletRequest request) {
        List<String> regNos = jdbcTemplate.queryForList(
                "SELECT reg_no FROM students ORDER BY reg_no",
                String.class);
        return ApiResponse.ok(
                Map.of(
                        "collegeId", TenantContext.requireCollegeId().toString(),
                        "students", regNos),
                request.getRequestURI());
    }

    @PostMapping("/validate")
    public ApiResponse<Map<String, String>> validatePayload(
            @Valid @RequestBody ValidationPayload payload,
            HttpServletRequest request) {
        return ApiResponse.ok(Map.of("name", payload.name()), request.getRequestURI());
    }

    public record ValidationPayload(@NotBlank(message = "name must not be blank") String name) {
    }
}