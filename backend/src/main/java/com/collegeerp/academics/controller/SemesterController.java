package com.collegeerp.academics.controller;

import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.academics.dto.AcademicDtos.SemesterResponse;
import com.collegeerp.academics.dto.AcademicDtos.UpdateSemesterRequest;
import com.collegeerp.academics.service.SemesterService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/semesters")
@Tag(name = "Campus Admin - Semesters", description = "Semester Management")
@SecurityRequirement(name = "bearerAuth")
public class SemesterController {

    private final SemesterService semesterService;

    public SemesterController(SemesterService semesterService) {
        this.semesterService = semesterService;
    }

    @GetMapping
    @Operation(summary = "List semesters, optionally filtered by batch ID")
    public ApiResponse<List<SemesterResponse>> listSemesters(
            @RequestParam(required = false) UUID batchId,
            HttpServletRequest request) {
        return ApiResponse.ok(semesterService.listSemesters(batchId), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get semester details by ID")
    public ApiResponse<SemesterResponse> getSemester(@PathVariable UUID id, HttpServletRequest request) {
        return ApiResponse.ok(semesterService.getSemester(id), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Create semester for a batch")
    public ResponseEntity<ApiResponse<SemesterResponse>> createSemester(
            @Valid @RequestBody CreateSemesterRequest body,
            HttpServletRequest request) {
        SemesterResponse response = semesterService.createSemester(body);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response, request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update semester details")
    public ApiResponse<SemesterResponse> updateSemester(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSemesterRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(semesterService.updateSemester(id, body), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete semester")
    public ApiResponse<Void> deleteSemester(@PathVariable UUID id, HttpServletRequest request) {
        semesterService.deleteSemester(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}