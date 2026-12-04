package com.collegeerp.academics.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CourseDtos {

        private CourseDtos() {
        }

        public record CreateCourseRequest(
                        @NotNull(message = "Department ID is required") UUID departmentId,
                        @Min(value = 1, message = "Semester number must be between 1 and 12") @Max(value = 12, message = "Semester number must be between 1 and 12") int semesterNumber,
                        @NotBlank(message = "Course code is required") @Size(max = 20) String courseCode,
                        @NotBlank(message = "Course name is required") @Size(max = 200) String courseName,
                        @NotNull(message = "Credits are required") @DecimalMin(value = "0.0", message = "Credits must be >= 0") BigDecimal credits,
                        @NotBlank(message = "Course type is required") @Pattern(regexp = "^(CORE|LAB|ELECTIVE)$", message = "Course type must be CORE, LAB, or ELECTIVE") String courseType) {
        }

        public record UpdateCourseRequest(
                        @NotNull(message = "Department ID is required") UUID departmentId,
                        @Min(value = 1, message = "Semester number must be between 1 and 12") @Max(value = 12, message = "Semester number must be between 1 and 12") int semesterNumber,
                        @NotBlank(message = "Course code is required") @Size(max = 20) String courseCode,
                        @NotBlank(message = "Course name is required") @Size(max = 200) String courseName,
                        @NotNull(message = "Credits are required") @DecimalMin(value = "0.0", message = "Credits must be >= 0") BigDecimal credits,
                        @NotBlank(message = "Course type is required") @Pattern(regexp = "^(CORE|LAB|ELECTIVE)$", message = "Course type must be CORE, LAB, or ELECTIVE") String courseType) {
        }

        public record CourseResponse(
                        UUID id,
                        UUID collegeId,
                        UUID departmentId,
                        int semesterNumber,
                        String courseCode,
                        String courseName,
                        BigDecimal credits,
                        String courseType,
                        Instant createdAt) {
        }

        public record AllocateElectiveRequest(
                        @NotNull(message = "Semester ID is required") UUID semesterId,
                        @NotNull(message = "Student IDs list is required") List<UUID> studentIds) {
        }

        public record ElectiveAllocationResponse(
                        UUID courseId,
                        UUID semesterId,
                        List<UUID> studentIds) {
        }
}