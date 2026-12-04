package com.collegeerp.leave.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.leave.dto.LeaveOdDtos.LeaveOdResponse;
import com.collegeerp.leave.dto.LeaveOdDtos.ReviewDecisionRequest;
import com.collegeerp.leave.service.LeaveOdService;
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
@RequestMapping("/api/v1/staff/leave-od")
@Tag(name = "Staff - Leave & OD Approvals", description = "Mentor -> HOD Approval Inbox & Attendance Auto-Sync")
@SecurityRequirement(name = "bearerAuth")
public class StaffLeaveOdController {

    private final LeaveOdService leaveOdService;

    public StaffLeaveOdController(LeaveOdService leaveOdService) {
        this.leaveOdService = leaveOdService;
    }

    @GetMapping
    @Operation(summary = "List Leave/OD requests in the approval inbox")
    public ApiResponse<List<LeaveOdResponse>> listRequests(
            @RequestParam(required = false) String approvalStage,
            @RequestParam(required = false) String requestType,
            HttpServletRequest request) {
        return ApiResponse.ok(
                leaveOdService.listForStaff(approvalStage, requestType),
                request.getRequestURI());
    }

    @PostMapping("/{id}/mentor-decision")
    @PreAuthorize("hasAnyRole('FACULTY', 'HOD', 'COLLEGE_ADMIN')")
    @Operation(summary = "Mentor approves (moves to PENDING_HOD) or rejects a Leave/OD request")
    public ApiResponse<LeaveOdResponse> mentorDecision(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewDecisionRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        UUID reviewerId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(leaveOdService.mentorDecision(id, body, reviewerId), request.getRequestURI());
    }

    @PostMapping("/{id}/hod-decision")
    @PreAuthorize("hasAnyRole('HOD', 'COLLEGE_ADMIN')")
    @Operation(summary = "HOD approves (auto-syncs attendance to OD/LEAVE) or rejects a Leave/OD request")
    public ApiResponse<LeaveOdResponse> hodDecision(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewDecisionRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        UUID reviewerId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(leaveOdService.hodDecision(id, body, reviewerId), request.getRequestURI());
    }
}