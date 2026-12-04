package com.collegeerp.tenant.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.tenant.dto.TenantDtos.CollegeSummaryResponse;
import com.collegeerp.tenant.service.TenantService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public/colleges")
public class PublicCollegeController {

    private final TenantService tenantService;

    public PublicCollegeController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping
    public ApiResponse<List<CollegeSummaryResponse>> listActiveColleges(HttpServletRequest request) {
        List<CollegeSummaryResponse> active = tenantService.listAllColleges().stream()
                .filter(c -> "ACTIVE".equalsIgnoreCase(c.status()))
                .toList();
        return ApiResponse.ok(active, request.getRequestURI());
    }

    @GetMapping("/resolve")
    public ApiResponse<CollegeSummaryResponse> resolveCollege(
            @RequestParam String identifier,
            HttpServletRequest request) {
        String clean = identifier == null ? "" : identifier.trim();
        if (clean.isEmpty()) {
            throw new ResourceNotFoundException("Institution identifier is required.");
        }

        // If a full host like "2035.campuscloud.in" is passed, extract the leftmost subdomain
        String candidate = clean.contains(".") ? clean.substring(0, clean.indexOf('.')) : clean;

        CollegeSummaryResponse match = tenantService.listAllColleges().stream()
                .filter(c -> "ACTIVE".equalsIgnoreCase(c.status()))
                .filter(c -> c.code().equalsIgnoreCase(clean)
                        || c.code().equalsIgnoreCase(candidate)
                        || c.id().toString().equalsIgnoreCase(clean))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active institution found for code: " + identifier));

        return ApiResponse.ok(match, request.getRequestURI());
    }
}
