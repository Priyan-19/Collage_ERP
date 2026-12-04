package com.collegeerp.circulars.controller;

import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.CircularResponse;
import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.CreateCircularRequest;
import com.collegeerp.circulars.service.CircularService;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff/circulars")
@Tag(name = "Staff - Circulars & Notices", description = "Campus-wide and Targeted Notice Publisher")
@SecurityRequirement(name = "bearerAuth")
public class CircularController {

    private final CircularService circularService;

    public CircularController(CircularService circularService) {
        this.circularService = circularService;
    }

    @GetMapping
    @Operation(summary = "List circulars optionally filtered by category or target audience")
    public ApiResponse<List<CircularResponse>> listCirculars(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String targetAudience,
            HttpServletRequest request) {
        return ApiResponse.ok(circularService.listCirculars(category, targetAudience), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Publish a new circular or notice")
    public ResponseEntity<ApiResponse<CircularResponse>> publishCircular(
            @Valid @RequestBody CreateCircularRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        UUID publisherId = principal != null ? principal.userId() : null;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(circularService.publishCircular(body, publisherId), request.getRequestURI()));
    }

    @PatchMapping("/{id}/pin")
    @Operation(summary = "Toggle pinned status of a circular")
    public ApiResponse<CircularResponse> togglePin(@PathVariable UUID id, HttpServletRequest request) {
        return ApiResponse.ok(circularService.togglePin(id), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a circular")
    public ApiResponse<Void> deleteCircular(@PathVariable UUID id, HttpServletRequest request) {
        circularService.deleteCircular(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}