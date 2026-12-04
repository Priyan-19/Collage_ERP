package com.collegeerp.academics.controller;

import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.ProgramResponse;
import com.collegeerp.academics.dto.AcademicDtos.UpdateProgramRequest;
import com.collegeerp.academics.service.ProgramService;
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
@RequestMapping("/api/v1/admin/programs")
@Tag(name = "Campus Admin - Programs", description = "Academic Program Management")
@SecurityRequirement(name = "bearerAuth")
public class ProgramController {

    private final ProgramService programService;

    public ProgramController(ProgramService programService) {
        this.programService = programService;
    }

    @GetMapping
    @Operation(summary = "List all programs in current college")
    public ApiResponse<List<ProgramResponse>> listPrograms(HttpServletRequest request) {
        return ApiResponse.ok(programService.listPrograms(), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get program details by ID")
    public ApiResponse<ProgramResponse> getProgram(@PathVariable UUID id, HttpServletRequest request) {
        return ApiResponse.ok(programService.getProgram(id), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Create a new degree/academic program")
    public ResponseEntity<ApiResponse<ProgramResponse>> createProgram(
            @Valid @RequestBody CreateProgramRequest body,
            HttpServletRequest request) {
        ProgramResponse response = programService.createProgram(body);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response, request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update academic program")
    public ApiResponse<ProgramResponse> updateProgram(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProgramRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(programService.updateProgram(id, body), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete academic program")
    public ApiResponse<Void> deleteProgram(@PathVariable UUID id, HttpServletRequest request) {
        programService.deleteProgram(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}