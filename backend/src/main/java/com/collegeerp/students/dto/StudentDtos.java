package com.collegeerp.students.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class StudentDtos {

    private StudentDtos() {
    }

    public record CreateStudentRequest(
            @NotBlank(message = "Registration number is required") @Size(max = 50) String regNo,
            @Size(max = 50) String rollNo,
            @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
            @NotNull(message = "Department ID is required") UUID departmentId,
            @NotNull(message = "Batch ID is required") UUID batchId,
            @NotNull(message = "Current semester ID is required") UUID currentSemesterId,
            @NotBlank(message = "Section is required") @Size(max = 10) String section,
            UUID mentorUserId,
            @Pattern(regexp = "^$|^[+]?[0-9]{10,15}$", message = "Parent phone must be 10-15 digits") String parentPhone,
            @Size(max = 150) String parentName,
            @Email(message = "Invalid parent email format") @Size(max = 150) String parentEmail,
            @Pattern(regexp = "^(FATHER|MOTHER|GUARDIAN)$", message = "Relationship must be FATHER, MOTHER, or GUARDIAN") String relationship) {
    }

    public record UpdateStudentRequest(
            @NotBlank(message = "Registration number is required") @Size(max = 50) String regNo,
            @Size(max = 50) String rollNo,
            @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
            @NotNull(message = "Department ID is required") UUID departmentId,
            @NotNull(message = "Batch ID is required") UUID batchId,
            @NotNull(message = "Current semester ID is required") UUID currentSemesterId,
            @NotBlank(message = "Section is required") @Size(max = 10) String section,
            UUID mentorUserId,
            @Pattern(regexp = "^(ACTIVE|RESTRICTED)$", message = "Access status must be ACTIVE or RESTRICTED") String accessStatus,
            String restrictionReason) {
    }

    public record StudentResponse(
            UUID id,
            UUID collegeId,
            String regNo,
            String rollNo,
            String fullName,
            UUID departmentId,
            UUID batchId,
            UUID currentSemesterId,
            String section,
            UUID mentorUserId,
            String accessStatus,
            String restrictionReason,
            String parentPhone,
            Instant createdAt) {
    }

    public record ImportRowError(
            int rowNumber,
            String regNo,
            String message) {
    }

    public record BulkImportReport(
            int totalRows,
            int importedCount,
            int skippedCount,
            long durationMs,
            List<ImportRowError> errors) {
    }
}