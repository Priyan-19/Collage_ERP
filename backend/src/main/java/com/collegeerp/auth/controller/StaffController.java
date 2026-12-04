package com.collegeerp.auth.controller;

import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.auth.dto.StaffDtos.CreateStaffRequest;
import com.collegeerp.auth.dto.StaffDtos.StaffResponse;
import com.collegeerp.auth.dto.StaffDtos.UpdateStaffRequest;
import com.collegeerp.auth.service.StaffService;
import com.collegeerp.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    @Operation(summary = "List all staff and faculty members in current college")
    public ApiResponse<List<StaffResponse>> listStaff(
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UserRole role,
            HttpServletRequest request) {
        return ApiResponse.ok(staffService.listStaff(departmentId, role), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get staff details by ID")
    public ApiResponse<StaffResponse> getStaff(
            @PathVariable UUID id,
            HttpServletRequest request) {
        return ApiResponse.ok(staffService.getStaff(id), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Register new staff or faculty member")
    public ResponseEntity<ApiResponse<StaffResponse>> createStaff(
            @Valid @RequestBody CreateStaffRequest body,
            HttpServletRequest request) {
        StaffResponse response = staffService.createStaff(body);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response, request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update staff details, role, department or status")
    public ApiResponse<StaffResponse> updateStaff(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStaffRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(staffService.updateStaff(id, body), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete or deactivate staff member")
    public ApiResponse<Void> deleteStaff(
            @PathVariable UUID id,
            HttpServletRequest request) {
        staffService.deleteStaff(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}