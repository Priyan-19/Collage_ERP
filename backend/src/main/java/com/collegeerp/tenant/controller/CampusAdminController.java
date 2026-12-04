package com.collegeerp.tenant.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.tenant.dto.TenantDtos.CollegeSummaryResponse;
import com.collegeerp.tenant.dto.TenantDtos.UpdateCampusBrandingRequest;
import com.collegeerp.tenant.service.TenantService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/campus")
public class CampusAdminController {

    private final TenantService tenantService;

    public CampusAdminController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping
    public ApiResponse<CollegeSummaryResponse> getCampus(HttpServletRequest request) {
        return ApiResponse.ok(tenantService.getCurrentCampus(), request.getRequestURI());
    }

    @PutMapping
    public ApiResponse<CollegeSummaryResponse> updateCampus(
            @Valid @RequestBody UpdateCampusBrandingRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(tenantService.updateCurrentCampusBranding(body), request.getRequestURI());
    }
}