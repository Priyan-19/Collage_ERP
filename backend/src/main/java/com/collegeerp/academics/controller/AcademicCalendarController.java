package com.collegeerp.academics.controller;

import com.collegeerp.academics.dto.TimetableAndCalendarDtos.CalendarEventResponse;
import com.collegeerp.academics.dto.TimetableAndCalendarDtos.UpsertCalendarEventRequest;
import com.collegeerp.academics.service.AcademicCalendarService;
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
@RequestMapping("/api/v1/admin/calendar")
@Tag(name = "Campus Admin - Academic Calendar", description = "Holidays, CIA Exams, Symposiums & Events")
@SecurityRequirement(name = "bearerAuth")
public class AcademicCalendarController {

    private final AcademicCalendarService calendarService;

    public AcademicCalendarController(AcademicCalendarService calendarService) {
        this.calendarService = calendarService;
    }

    @GetMapping
    @Operation(summary = "List academic calendar events")
    public ApiResponse<List<CalendarEventResponse>> listEvents(
            @RequestParam(required = false) String eventType,
            HttpServletRequest request) {
        return ApiResponse.ok(calendarService.listEvents(eventType), request.getRequestURI());
    }

    @PostMapping
    @Operation(summary = "Create a new academic calendar event")
    public ResponseEntity<ApiResponse<CalendarEventResponse>> createEvent(
            @Valid @RequestBody UpsertCalendarEventRequest body,
            HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(calendarService.createEvent(body), request.getRequestURI()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an academic calendar event")
    public ApiResponse<CalendarEventResponse> updateEvent(
            @PathVariable UUID id,
            @Valid @RequestBody UpsertCalendarEventRequest body,
            HttpServletRequest request) {
        return ApiResponse.ok(calendarService.updateEvent(id, body), request.getRequestURI());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an academic calendar event")
    public ApiResponse<Void> deleteEvent(@PathVariable UUID id, HttpServletRequest request) {
        calendarService.deleteEvent(id);
        return ApiResponse.ok(null, request.getRequestURI());
    }
}