package com.collegeerp.attendance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AttendanceDtos {

    private AttendanceDtos() {
    }

    public record StudentAttendanceMark(
            @NotNull(message = "Student ID is required") UUID studentId,
            @NotBlank(message = "Status is required") @Pattern(regexp = "^(PRESENT|ABSENT|OD|LEAVE)$", message = "Status must be PRESENT, ABSENT, OD, or LEAVE") String status,
            @Size(max = 250) String remarks) {
    }

    public record MarkAttendanceRequest(
            @NotNull(message = "Department ID is required") UUID departmentId,
            @NotNull(message = "Batch ID is required") UUID batchId,
            @NotNull(message = "Semester ID is required") UUID semesterId,
            @NotBlank(message = "Section is required") @Size(max = 10) String section,
            @NotNull(message = "Course ID is required") UUID courseId,
            @NotNull(message = "Session date is required") LocalDate sessionDate,
            @Min(1) @Max(8) int periodNumber,
            @Size(max = 250) String topicCovered,
            @NotEmpty(message = "At least one student mark is required") List<@Valid StudentAttendanceMark> records) {
    }

    public record RosterStudentItem(
            UUID studentId,
            String regNo,
            String rollNo,
            String fullName,
            String status,
            String remarks) {
    }

    public record SessionRosterResponse(
            UUID sessionId,
            String topicCovered,
            boolean alreadyMarked,
            List<RosterStudentItem> students) {
    }

    public record MarkAttendanceResponse(
            UUID sessionId,
            int totalMarked,
            int presentCount,
            int absentCount,
            int odCount,
            int leaveCount,
            long durationMs) {
    }

    public record StudentShortageSummary(
            UUID studentId,
            String regNo,
            String fullName,
            long attendedPeriods,
            long totalPeriods,
            double percentage,
            String thresholdStatus,
            int classesNeededFor75) {
    }

    public record SubjectAttendanceSummary(
            UUID courseId,
            String courseCode,
            String courseName,
            long attendedPeriods,
            long totalPeriods,
            double percentage,
            String thresholdStatus,
            int classesNeededFor75) {
    }
}