package com.collegeerp.parent.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.parent.dto.ParentPortalDtos.*;
import com.collegeerp.parent.service.ParentPortalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/parent")
@Tag(name = "Parent - Ward Portal", description = "Ward dashboard, attendance, timetable, calendar, assignments, circulars & fee invoices")
@SecurityRequirement(name = "bearerAuth")
public class ParentPortalController {

    private final ParentPortalService parentPortalService;

    public ParentPortalController(ParentPortalService parentPortalService) {
        this.parentPortalService = parentPortalService;
    }

    @GetMapping("/wards/{studentId}/dashboard")
    @Operation(summary = "Get parent home dashboard summary for a linked ward")
    public ApiResponse<WardDashboardResponse> getWardDashboard(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                parentPortalService.getWardDashboard(principal.userId(), studentId),
                request.getRequestURI());
    }

    @GetMapping("/wards/{studentId}/attendance")
    @Operation(summary = "Get subject-wise attendance and 75% shortage indicator for a linked ward")
    public ApiResponse<WardAttendanceResponse> getWardAttendance(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                parentPortalService.getWardAttendance(principal.userId(), studentId),
                request.getRequestURI());
    }

    @GetMapping("/wards/{studentId}/timetable")
    @Operation(summary = "Get weekly timetable for a linked ward")
    public ApiResponse<List<WardTimetableSlot>> getWardTimetable(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                parentPortalService.getWardTimetable(principal.userId(), studentId),
                request.getRequestURI());
    }

    @GetMapping("/wards/{studentId}/calendar")
    @Operation(summary = "Get academic calendar events for a linked ward")
    public ApiResponse<List<WardCalendarEvent>> getWardCalendar(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                parentPortalService.getWardCalendar(principal.userId(), studentId),
                request.getRequestURI());
    }

    @GetMapping("/wards/{studentId}/assignments")
    @Operation(summary = "Get coursework assignments for a linked ward")
    public ApiResponse<List<WardAssignmentItem>> getWardAssignments(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                parentPortalService.getWardAssignments(principal.userId(), studentId),
                request.getRequestURI());
    }

    @GetMapping("/wards/{studentId}/invoices")
    @Operation(summary = "Get fee invoices for a linked ward")
    public ApiResponse<List<WardInvoiceItem>> getWardInvoices(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                parentPortalService.getWardInvoices(principal.userId(), studentId),
                request.getRequestURI());
    }

    @GetMapping("/wards/{studentId}/placements")
    @Operation(summary = "Get placement drives, rounds cleared, elimination round & offer letters for a linked ward")
    public ApiResponse<WardPlacementSummaryResponse> getWardPlacements(
            @PathVariable UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                parentPortalService.getWardPlacements(principal.userId(), studentId),
                request.getRequestURI());
    }

    @GetMapping("/circulars")
    @Operation(summary = "List campus circulars for parents")
    public ApiResponse<List<ParentCircularItem>> listCirculars(
            @RequestParam(required = false) String category,
            HttpServletRequest request) {
        return ApiResponse.ok(
                parentPortalService.listCirculars(category),
                request.getRequestURI());
    }
}
