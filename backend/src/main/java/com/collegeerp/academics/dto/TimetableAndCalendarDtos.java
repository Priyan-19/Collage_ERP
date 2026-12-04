package com.collegeerp.academics.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class TimetableAndCalendarDtos {

    private TimetableAndCalendarDtos() {
    }

    public record UpsertTimetableSlotRequest(
            @NotNull(message = "Department ID is required") UUID departmentId,
            @NotNull(message = "Batch ID is required") UUID batchId,
            @NotNull(message = "Semester ID is required") UUID semesterId,
            @NotBlank(message = "Section is required") @Size(max = 10) String section,
            @NotBlank(message = "Day of week is required") @Pattern(regexp = "^(MON|TUE|WED|THU|FRI|SAT)$", message = "Day must be MON, TUE, WED, THU, FRI, or SAT") String dayOfWeek,
            @Min(1) @Max(8) int periodNumber,
            @NotNull(message = "Course ID is required") UUID courseId,
            UUID facultyUserId,
            @Size(max = 30) String roomCode) {
    }

    public record TimetableSlotResponse(
            UUID id,
            UUID collegeId,
            UUID departmentId,
            UUID batchId,
            UUID semesterId,
            String section,
            String dayOfWeek,
            int periodNumber,
            UUID courseId,
            UUID facultyUserId,
            String roomCode) {
    }

    public record UpsertCalendarEventRequest(
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @NotBlank(message = "Event type is required") @Pattern(regexp = "^(HOLIDAY|CIA_EXAM|SYMPOSIUM|ACADEMIC|OTHER)$", message = "Event type must be HOLIDAY, CIA_EXAM, SYMPOSIUM, ACADEMIC, or OTHER") String eventType,
            @NotNull(message = "Start date is required") LocalDate startDate,
            @NotNull(message = "End date is required") LocalDate endDate,
            String description,
            String attachmentKey) {
    }

    public record CalendarEventResponse(
            UUID id,
            UUID collegeId,
            String title,
            String eventType,
            LocalDate startDate,
            LocalDate endDate,
            String description,
            String attachmentKey,
            Instant createdAt) {
    }
}