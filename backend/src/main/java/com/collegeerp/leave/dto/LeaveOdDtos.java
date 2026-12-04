package com.collegeerp.leave.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class LeaveOdDtos {

    private LeaveOdDtos() {
    }

    public record CreateLeaveOdRequest(
            @NotNull(message = "Student ID is required") UUID studentId,
            @NotBlank(message = "Request type is required") @Pattern(regexp = "^(MEDICAL_LEAVE|PERSONAL_LEAVE|ON_DUTY)$", message = "Request type must be MEDICAL_LEAVE, PERSONAL_LEAVE, or ON_DUTY") String requestType,
            @NotNull(message = "From date is required") LocalDate fromDate,
            @NotNull(message = "To date is required") LocalDate toDate,
            @NotBlank(message = "Reason is required") String reason,
            String proofKey) {
    }

    public record ReviewDecisionRequest(
            @NotBlank(message = "Decision is required") @Pattern(regexp = "^(APPROVE|REJECT)$", message = "Decision must be APPROVE or REJECT") String decision,
            String remarks) {
    }

    public record LeaveOdResponse(
            UUID id,
            UUID collegeId,
            UUID studentId,
            String studentRegNo,
            String studentName,
            String departmentCode,
            String requestType,
            LocalDate fromDate,
            LocalDate toDate,
            String reason,
            String proofKey,
            String approvalStage,
            String mentorRemarks,
            String hodRemarks,
            int syncedAttendanceCount,
            Instant createdAt) {
    }
}