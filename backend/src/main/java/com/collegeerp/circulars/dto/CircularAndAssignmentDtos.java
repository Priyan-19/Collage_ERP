package com.collegeerp.circulars.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class CircularAndAssignmentDtos {

    private CircularAndAssignmentDtos() {
    }

    public record CreateCircularRequest(
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @NotBlank(message = "Content is required") String content,
            @NotBlank(message = "Category is required") @Pattern(regexp = "^(GENERAL|EXAM|PLACEMENT|EVENT|URGENT)$", message = "Category must be GENERAL, EXAM, PLACEMENT, EVENT, or URGENT") String category,
            @NotBlank(message = "Target audience is required") @Pattern(regexp = "^(ALL_CAMPUS|DEPARTMENT|BATCH_SEM|PLACEMENT_CELL)$", message = "Target audience must be ALL_CAMPUS, DEPARTMENT, BATCH_SEM, or PLACEMENT_CELL") String targetAudience,
            UUID targetDepartmentId,
            UUID targetBatchId,
            UUID targetSemesterId,
            String attachmentKey,
            boolean pinned) {
    }

    public record CircularResponse(
            UUID id,
            UUID collegeId,
            String title,
            String content,
            String category,
            String targetAudience,
            UUID targetDepartmentId,
            UUID targetBatchId,
            UUID targetSemesterId,
            String attachmentKey,
            UUID publishedByUserId,
            boolean pinned,
            Instant publishedAt) {
    }

    public record CreateAssignmentRequest(
            @NotNull(message = "Course ID is required") UUID courseId,
            @NotNull(message = "Semester ID is required") UUID semesterId,
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @NotBlank(message = "Description is required") String description,
            LocalDate dueDate,
            @Min(value = 0, message = "Max marks must be >= 0") Integer maxMarks,
            String attachmentKey) {
    }

    public record AssignmentResponse(
            UUID id,
            UUID collegeId,
            UUID courseId,
            UUID semesterId,
            UUID facultyUserId,
            String title,
            String description,
            LocalDate dueDate,
            Integer maxMarks,
            String attachmentKey,
            Instant createdAt) {
    }
}