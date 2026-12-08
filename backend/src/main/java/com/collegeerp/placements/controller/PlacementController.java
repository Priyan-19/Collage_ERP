package com.collegeerp.placements.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.placements.dto.PlacementDtos.*;
import com.collegeerp.placements.service.PlacementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/placements")
@Tag(name = "Staff - Placements", description = "Campus placement drives, student round tracking & offer letters")
@SecurityRequirement(name = "bearerAuth")
public class PlacementController {

    private final PlacementService placementService;

    public PlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    @GetMapping("/drives")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    @Operation(summary = "List all campus placement drives")
    public ApiResponse<List<DriveResponse>> listDrives(HttpServletRequest request) {
        return ApiResponse.ok(placementService.listDrives(), request.getRequestURI());
    }

    @PostMapping("/drives")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    @Operation(summary = "Create a new placement drive")
    public ResponseEntity<ApiResponse<DriveResponse>> createDrive(
            @Valid @RequestBody CreateDriveRequest body,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(placementService.createDrive(body), request.getRequestURI()));
    }

    @DeleteMapping("/drives/{driveId}")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD')")
    @Operation(summary = "Delete a placement drive")
    public ApiResponse<Void> deleteDrive(@PathVariable UUID driveId, HttpServletRequest request) {
        placementService.deleteDrive(driveId);
        return ApiResponse.ok(null, request.getRequestURI());
    }

    @GetMapping("/drives/{driveId}/applications")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    @Operation(summary = "List student round progress for a placement drive")
    public ApiResponse<List<ApplicationResponse>> listApplications(
            @PathVariable UUID driveId,
            HttpServletRequest request) {
        return ApiResponse.ok(placementService.listDriveApplications(driveId), request.getRequestURI());
    }

    @PostMapping("/drives/{driveId}/applications")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    @Operation(summary = "Record or update a student's placement round & offer status")
    public ApiResponse<List<ApplicationResponse>> upsertApplication(
            @PathVariable UUID driveId,
            @Valid @RequestBody UpsertApplicationRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(placementService.upsertApplication(driveId, body), request.getRequestURI());
    }
}
