package com.collegeerp.attendance.controller;

import com.collegeerp.attendance.dto.AttendanceDtos.*;
import com.collegeerp.attendance.service.AttendanceService;
import com.collegeerp.common.api.ApiResponse;
import com.collegeerp.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/faculty/attendance")
@Tag(name = "Faculty - Period Attendance", description = "1-Click Period Attendance & 75% Shortage Engine")
@SecurityRequirement(name = "bearerAuth")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/roster")
    @Operation(summary = "Load student roster for a period (defaults unmarked students to PRESENT)")
    public ApiResponse<SessionRosterResponse> getSessionRoster(
            @RequestParam UUID departmentId,
            @RequestParam UUID batchId,
            @RequestParam UUID semesterId,
            @RequestParam(defaultValue = "A") String section,
            @RequestParam UUID courseId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sessionDate,
            @RequestParam int periodNumber,
            HttpServletRequest request) {
        return ApiResponse.ok(
                attendanceService.getSessionRoster(
                        departmentId, batchId, semesterId, section, courseId, sessionDate, periodNumber),
                request.getRequestURI());
    }

    @PostMapping("/mark")
    @Operation(summary = "Submit or update period attendance for a class batch")
    public ApiResponse<MarkAttendanceResponse> markAttendance(
            @Valid @RequestBody MarkAttendanceRequest body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        UUID facultyId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(attendanceService.markAttendance(body, facultyId), request.getRequestURI());
    }

    @GetMapping("/shortage-report")
    @Operation(summary = "Get subject-wise attendance % and 75% shortage status (SAFE / WARNING / DANGER)")
    public ApiResponse<List<StudentShortageSummary>> getCourseShortageReport(
            @RequestParam UUID departmentId,
            @RequestParam UUID batchId,
            @RequestParam UUID semesterId,
            @RequestParam(defaultValue = "A") String section,
            @RequestParam UUID courseId,
            HttpServletRequest request) {
        return ApiResponse.ok(
                attendanceService.getCourseShortageReport(departmentId, batchId, semesterId, section, courseId),
                request.getRequestURI());
    }

    @GetMapping("/student/{studentId}/summary")
    @Operation(summary = "Get subject-wise attendance summary for a single student")
    public ApiResponse<List<SubjectAttendanceSummary>> getStudentSubjectSummary(
            @PathVariable UUID studentId,
            @RequestParam UUID semesterId,
            HttpServletRequest request) {
        return ApiResponse.ok(
                attendanceService.getStudentSubjectSummary(studentId, semesterId),
                request.getRequestURI());
    }
}