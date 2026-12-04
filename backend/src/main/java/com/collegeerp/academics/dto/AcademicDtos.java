package com.collegeerp.academics.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class AcademicDtos {

    private AcademicDtos() {
    }

    // --- Programs ---
    public record CreateProgramRequest(
            @NotBlank(message = "Program code is required") @Size(max = 20, message = "Program code cannot exceed 20 characters") String code,

            @NotBlank(message = "Program name is required") @Size(max = 150, message = "Program name cannot exceed 150 characters") String name,

            @Min(value = 1, message = "Duration must be at least 1 year") @Max(value = 10, message = "Duration cannot exceed 10 years") short durationYears,

            @Min(value = 1, message = "Total semesters must be at least 1") @Max(value = 20, message = "Total semesters cannot exceed 20") short totalSemesters) {
    }

    public record UpdateProgramRequest(
            @NotBlank(message = "Program code is required") @Size(max = 20, message = "Program code cannot exceed 20 characters") String code,

            @NotBlank(message = "Program name is required") @Size(max = 150, message = "Program name cannot exceed 150 characters") String name,

            @Min(value = 1, message = "Duration must be at least 1 year") @Max(value = 10, message = "Duration cannot exceed 10 years") short durationYears,

            @Min(value = 1, message = "Total semesters must be at least 1") @Max(value = 20, message = "Total semesters cannot exceed 20") short totalSemesters) {
    }

    public record ProgramResponse(
            UUID id,
            UUID collegeId,
            String code,
            String name,
            short durationYears,
            short totalSemesters,
            Instant createdAt) {
    }

    // --- Departments ---
    public record CreateDepartmentRequest(
            @NotNull(message = "Program ID is required") UUID programId,

            @NotBlank(message = "Department code is required") @Size(max = 20, message = "Department code cannot exceed 20 characters") String code,

            @NotBlank(message = "Department name is required") @Size(max = 150, message = "Department name cannot exceed 150 characters") String name,

            UUID hodUserId) {
    }

    public record UpdateDepartmentRequest(
            @NotNull(message = "Program ID is required") UUID programId,

            @NotBlank(message = "Department code is required") @Size(max = 20, message = "Department code cannot exceed 20 characters") String code,

            @NotBlank(message = "Department name is required") @Size(max = 150, message = "Department name cannot exceed 150 characters") String name,

            UUID hodUserId) {
    }

    public record DepartmentResponse(
            UUID id,
            UUID collegeId,
            UUID programId,
            String code,
            String name,
            UUID hodUserId,
            Instant createdAt) {
    }

    // --- Batches ---
    public record CreateBatchRequest(
            @NotNull(message = "Program ID is required") UUID programId,

            @NotBlank(message = "Batch name is required") @Size(max = 50, message = "Batch name cannot exceed 50 characters") String name,

            @Min(value = 1900, message = "Invalid start year") @Max(value = 2100, message = "Invalid start year") int startYear,

            @Min(value = 1900, message = "Invalid end year") @Max(value = 2100, message = "Invalid end year") int endYear,

            @Min(value = 1, message = "Current semester must be at least 1") @Max(value = 20, message = "Current semester cannot exceed 20") int currentSemester) {
    }

    public record UpdateBatchRequest(
            @NotNull(message = "Program ID is required") UUID programId,

            @NotBlank(message = "Batch name is required") @Size(max = 50, message = "Batch name cannot exceed 50 characters") String name,

            @Min(value = 1900, message = "Invalid start year") @Max(value = 2100, message = "Invalid start year") int startYear,

            @Min(value = 1900, message = "Invalid end year") @Max(value = 2100, message = "Invalid end year") int endYear,

            @Min(value = 1, message = "Current semester must be at least 1") @Max(value = 20, message = "Current semester cannot exceed 20") int currentSemester,

            boolean active) {
    }

    public record BatchResponse(
            UUID id,
            UUID collegeId,
            UUID programId,
            String name,
            int startYear,
            int endYear,
            int currentSemester,
            boolean active,
            Instant createdAt) {
    }

    // --- Semesters ---
    public record CreateSemesterRequest(
            @NotNull(message = "Batch ID is required") UUID batchId,

            @Min(value = 1, message = "Semester number must be at least 1") @Max(value = 20, message = "Semester number cannot exceed 20") int semesterNumber,

            @NotBlank(message = "Semester label is required") @Size(max = 50, message = "Semester label cannot exceed 50 characters") String label,

            LocalDate startDate,
            LocalDate endDate,
            boolean current) {
    }

    public record UpdateSemesterRequest(
            @Min(value = 1, message = "Semester number must be at least 1") @Max(value = 20, message = "Semester number cannot exceed 20") int semesterNumber,

            @NotBlank(message = "Semester label is required") @Size(max = 50, message = "Semester label cannot exceed 50 characters") String label,

            LocalDate startDate,
            LocalDate endDate,
            boolean current) {
    }

    public record SemesterResponse(
            UUID id,
            UUID collegeId,
            UUID batchId,
            int semesterNumber,
            String label,
            LocalDate startDate,
            LocalDate endDate,
            boolean current,
            Instant createdAt) {
    }
}