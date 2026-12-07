package com.collegeerp.auth.controller;

import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.auth.dto.StaffDtos.CreateStaffRequest;
import com.collegeerp.auth.dto.StaffDtos.StaffResponse;
import com.collegeerp.auth.dto.StaffDtos.UpdateStaffRequest;
import com.collegeerp.auth.service.StaffService;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/staff")
@Tag(name = "Campus Admin - Staff & Faculty", description = "Faculty and Staff Management")
@SecurityRequirement(name = "bearerAuth")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    @Operation(summary = "List staff and faculty members (HOD/Faculty scoped to own department)")
    public ApiResponse<List<StaffResponse>> listStaff(
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UserRole role,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(staffService.listStaff(departmentId, role, principal), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD')")
    @Operation(summary = "Get staff details by ID")
    public ApiResponse<StaffResponse> getStaff(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(staffService.getStaff(id, principal), request.getRequestURI());
    }

    @PostMapping
    @PreAuthorize("hasRole('COLLEGE_ADMIN')")
    @Operation(summary = "Register new staff or faculty member")
    public ResponseEntity<ApiResponse<StaffResponse>> createStaff(
            @Valid @RequestBody CreateStaffRequest body,
            HttpServletRequest request) {
        StaffResponse response = staffService.createStaff(body);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response, request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD')")
    @Operation(summary = "Update staff details, role, department or status")
    public ApiResponse<StaffResponse> updateStaff(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStaffRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(staffService.updateStaff(id, body, principal), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('COLLEGE_ADMIN')")
    @Operation(summary = "Delete or deactivate staff member")
    public ApiResponse<Void> deleteStaff(
            @PathVariable UUID id,
            HttpServletRequest request) {
        staffService.deleteStaff(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}