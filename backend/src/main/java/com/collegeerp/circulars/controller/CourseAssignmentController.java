package com.collegeerp.circulars.controller;

import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.AssignmentResponse;
import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.CreateAssignmentRequest;
import com.collegeerp.circulars.service.CourseAssignmentService;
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
@RequestMapping("/api/v1/faculty/assignments")
@Tag(name = "Faculty - Course Assignments", description = "Course Assignments & Academic Updates")
@SecurityRequirement(name = "bearerAuth")
public class CourseAssignmentController {

    private final CourseAssignmentService assignmentService;

    public CourseAssignmentController(CourseAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping
    @Operation(summary = "List course assignments optionally filtered by course and semester")
    public ApiResponse<List<AssignmentResponse>> listAssignments(
            @RequestParam(required = false) UUID courseId,
            @RequestParam(required = false) UUID semesterId,
            HttpServletRequest request) {
        return ApiResponse.ok(assignmentService.listAssignments(courseId, semesterId), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Create a new course assignment")
    public ResponseEntity<ApiResponse<AssignmentResponse>> createAssignment(
            @Valid @RequestBody CreateAssignmentRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        UUID facultyId = principal != null ? principal.userId() : null;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(assignmentService.createAssignment(body, facultyId),
                        request.getRequestURI()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a course assignment")
    public ApiResponse<Void> deleteAssignment(@PathVariable UUID id, HttpServletRequest request) {
        assignmentService.deleteAssignment(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}