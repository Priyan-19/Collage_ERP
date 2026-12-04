package com.collegeerp.leave.controller;

import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.leave.dto.LeaveOdDtos.CreateLeaveOdRequest;
import com.collegeerp.leave.dto.LeaveOdDtos.LeaveOdResponse;
import com.collegeerp.leave.service.LeaveOdService;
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
@RequestMapping("/api/v1/parent/leave-od")
@Tag(name = "Parent - Leave & OD", description = "Parent Leave and On-Duty Application")
@SecurityRequirement(name = "bearerAuth")
public class ParentLeaveOdController {

    private final LeaveOdService leaveOdService;

    public ParentLeaveOdController(LeaveOdService leaveOdService) {
        this.leaveOdService = leaveOdService;
    }

    @GetMapping
    @Operation(summary = "List Leave/OD requests for a linked ward")
    public ApiResponse<List<LeaveOdResponse>> listWardRequests(
            @RequestParam UUID studentId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(
                leaveOdService.listForParent(principal.userId(), studentId),
                request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Submit a Leave or On-Duty request for a linked ward")
    public ResponseEntity<ApiResponse<LeaveOdResponse>> submitRequest(
            @Valid @RequestBody CreateLeaveOdRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(
                        leaveOdService.submitRequest(body, principal.userId(), true),
                        request.getRequestURI()));
    }
}