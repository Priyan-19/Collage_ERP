package com.collegeerp.academics.controller;

import com.collegeerp.academics.dto.TimetableAndCalendarDtos.TimetableSlotResponse;
import com.collegeerp.academics.dto.TimetableAndCalendarDtos.UpsertTimetableSlotRequest;
import com.collegeerp.academics.service.TimetableService;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/timetable")
@Tag(name = "Campus Admin - Timetable", description = "Hour-by-Hour Timetable Grid Builder")
@SecurityRequirement(name = "bearerAuth")
public class TimetableController {

    private final TimetableService timetableService;

    public TimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    @Operation(summary = "Get timetable grid for department, batch, semester, and section")
    public ApiResponse<List<TimetableSlotResponse>> getGrid(
            @RequestParam UUID departmentId,
            @RequestParam UUID batchId,
            @RequestParam UUID semesterId,
            @RequestParam(defaultValue = "A") String section,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                timetableService.getGrid(departmentId, batchId, semesterId, section, principal),
                request.getRequestURI());
    }

    @PutMapping("/slot")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    @Operation(summary = "Create or update a timetable slot with faculty conflict detection")
    public ApiResponse<TimetableSlotResponse> upsertSlot(
            @Valid @RequestBody UpsertTimetableSlotRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(timetableService.upsertSlot(body, principal), request.getRequestURI());
    }

    @DeleteMapping("/slot/{id}")
    @PreAuthorize("hasAnyRole('COLLEGE_ADMIN', 'HOD', 'FACULTY')")
    @Operation(summary = "Clear a timetable slot")
    public ApiResponse<Void> deleteSlot(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        timetableService.deleteSlot(id, principal);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}