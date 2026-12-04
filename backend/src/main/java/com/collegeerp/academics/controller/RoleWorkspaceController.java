package com.collegeerp.academics.controller;

import com.collegeerp.academics.dto.RoleWorkspaceDtos.FacultyWorkspaceResponse;
import com.collegeerp.academics.dto.RoleWorkspaceDtos.HodWorkspaceResponse;
import com.collegeerp.academics.service.RoleWorkspaceService;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Role Workspaces", description = "Department-scoped HOD and Faculty Workspaces")
@SecurityRequirement(name = "bearerAuth")
public class RoleWorkspaceController {

    private final RoleWorkspaceService workspaceService;

    public RoleWorkspaceController(RoleWorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @GetMapping("/hod/workspace")
    @Operation(summary = "Get department details, faculty, courses, students, and timetable for the logged-in HOD")
    public ApiResponse<HodWorkspaceResponse> getHodWorkspace(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(workspaceService.getHodWorkspace(principal.userId()), request.getRequestURI());
    }

    @GetMapping("/faculty/workspace")
    @Operation(summary = "Get assigned courses, students, and timetable for the logged-in Faculty member")
    public ApiResponse<FacultyWorkspaceResponse> getFacultyWorkspace(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        return ApiResponse.ok(workspaceService.getFacultyWorkspace(principal.userId()), request.getRequestURI());
    }
}
