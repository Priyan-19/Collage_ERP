package com.collegeerp.academics.controller;

import com.collegeerp.academics.dto.AcademicDtos.BatchResponse;
import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.UpdateBatchRequest;
import com.collegeerp.academics.service.BatchService;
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
@RequestMapping("/api/v1/admin/batches")
@Tag(name = "Campus Admin - Batches", description = "Academic Batch Management")
@SecurityRequirement(name = "bearerAuth")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @GetMapping
    @Operation(summary = "List all batches in current college")
    public ApiResponse<List<BatchResponse>> listBatches(HttpServletRequest request) {
        return ApiResponse.ok(batchService.listBatches(), request.getRequestURI());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get batch details by ID")
    public ApiResponse<BatchResponse> getBatch(@PathVariable UUID id, HttpServletRequest request) {
        return ApiResponse.ok(batchService.getBatch(id), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Create a new student batch (e.g., 2024-2028)")
    public ResponseEntity<ApiResponse<BatchResponse>> createBatch(
            @Valid @RequestBody CreateBatchRequest body,
            HttpServletRequest request) {
        BatchResponse response = batchService.createBatch(body);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response, request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update student batch")
    public ApiResponse<BatchResponse> updateBatch(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBatchRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(batchService.updateBatch(id, body), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete student batch")
    public ApiResponse<Void> deleteBatch(@PathVariable UUID id, HttpServletRequest request) {
        batchService.deleteBatch(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}