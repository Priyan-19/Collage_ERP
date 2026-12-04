package com.collegeerp.academics.controller;

import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.DepartmentResponse;
import com.collegeerp.academics.dto.AcademicDtos.UpdateDepartmentRequest;
import com.collegeerp.academics.service.DepartmentService;
import com.collegeerp.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/departments")
@Tag(name = "Campus Admin - Departments", description = "Department Management")
@SecurityRequirement(name = "bearerAuth")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    @Operation(summary = "List all departments in current college")
    public ApiResponse<List<DepartmentResponse>> listDepartments(HttpServletRequest request) {
        return ApiResponse.ok(departmentService.listDepartments(), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get department details by ID")
    public ApiResponse<DepartmentResponse> getDepartment(@PathVariable UUID id, HttpServletRequest request) {
        return ApiResponse.ok(departmentService.getDepartment(id), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Create a new department under a program")
    public ResponseEntity<ApiResponse<DepartmentResponse>> createDepartment(
            @Valid @RequestBody CreateDepartmentRequest body,
            HttpServletRequest request) {
        DepartmentResponse response = departmentService.createDepartment(body);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response, request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update department")
    public ApiResponse<DepartmentResponse> updateDepartment(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDepartmentRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(departmentService.updateDepartment(id, body), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete department")
    public ApiResponse<Void> deleteDepartment(@PathVariable UUID id, HttpServletRequest request) {
        departmentService.deleteDepartment(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}