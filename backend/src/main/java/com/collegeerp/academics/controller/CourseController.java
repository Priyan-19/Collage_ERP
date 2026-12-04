package com.collegeerp.academics.controller;

import com.collegeerp.academics.dto.CourseDtos.AllocateElectiveRequest;
import com.collegeerp.academics.dto.CourseDtos.CourseResponse;
import com.collegeerp.academics.dto.CourseDtos.CreateCourseRequest;
import com.collegeerp.academics.dto.CourseDtos.ElectiveAllocationResponse;
import com.collegeerp.academics.dto.CourseDtos.UpdateCourseRequest;
import com.collegeerp.academics.service.CourseService;
import com.collegeerp.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/courses")
@Tag(name = "Campus Admin - Courses & Electives", description = "Course Catalog and Elective Allocation")
@SecurityRequirement(name = "bearerAuth")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    @Operation(summary = "List courses optionally filtered by department and semester number")
    public ApiResponse<List<CourseResponse>> listCourses(
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) Integer semesterNumber,
            HttpServletRequest request) {
        return ApiResponse.ok(courseService.listCourses(departmentId, semesterNumber), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Create a new course")
    public ResponseEntity<ApiResponse<CourseResponse>> createCourse(
            @Valid @RequestBody CreateCourseRequest body,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(courseService.createCourse(body), request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing course")
    public ApiResponse<CourseResponse> updateCourse(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCourseRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(courseService.updateCourse(id, body), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a course")
    public ApiResponse<Void> deleteCourse(
            @PathVariable UUID id,
            HttpServletRequest request) {
        courseService.deleteCourse(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }

    @GetMapping("/{courseId}/allocations")
    @Operation(summary = "Get student IDs allocated to an elective course for a semester")
    public ApiResponse<ElectiveAllocationResponse> getElectiveAllocations(
            @PathVariable UUID courseId,
            @RequestParam UUID semesterId,
            HttpServletRequest request) {
        return ApiResponse.ok(courseService.getElectiveAllocations(courseId, semesterId), request.getRequestURI());
    }

    @PostMapping("/{courseId}/allocations")
    @Operation(summary = "Allocate an elective course to a list of students for a semester")
    public ApiResponse<ElectiveAllocationResponse> allocateElective(
            @PathVariable UUID courseId,
            @Valid @RequestBody AllocateElectiveRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(courseService.allocateElective(courseId, body), request.getRequestURI());
    }
}