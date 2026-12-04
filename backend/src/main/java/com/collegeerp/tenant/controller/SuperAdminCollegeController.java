package com.collegeerp.tenant.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.tenant.dto.TenantDtos.CollegeSummaryResponse;
import com.collegeerp.tenant.dto.TenantDtos.OnboardCollegeRequest;
import com.collegeerp.tenant.repository.SuperAdminCollegeRepository.OnboardedCollegeResult;
import com.collegeerp.tenant.service.TenantService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/super-admin/colleges")
public class SuperAdminCollegeController {

    private final TenantService tenantService;

    public SuperAdminCollegeController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<OnboardedCollegeResult>> onboardCollege(
            @Valid @RequestBody OnboardCollegeRequest body,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(tenantService.onboardCollege(body), request.getRequestURI()));
    }

    @GetMapping
    public ApiResponse<List<CollegeSummaryResponse>> listColleges(HttpServletRequest request) {
        return ApiResponse.ok(tenantService.listAllColleges(), request.getRequestURI());
    }

    @GetMapping("/{collegeId}/stats")
    public ApiResponse<com.collegeerp.tenant.repository.SuperAdminCollegeRepository.CollegeStatsResult> getCollegeStats(
            @PathVariable UUID collegeId,
            HttpServletRequest request) {
        return ApiResponse.ok(tenantService.getCollegeStats(collegeId), request.getRequestURI());
    }

    @DeleteMapping("/{collegeId}")
    public ApiResponse<Void> deleteCollege(
            @PathVariable UUID collegeId,
            HttpServletRequest request) {
        tenantService.deleteCollege(collegeId);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}