package com.collegeerp.academics.service;

import com.collegeerp.academics.domain.AcademicCalendarEventEntity;
import com.collegeerp.academics.dto.TimetableAndCalendarDtos.CalendarEventResponse;
import com.collegeerp.academics.dto.TimetableAndCalendarDtos.UpsertCalendarEventRequest;
import com.collegeerp.academics.repository.AcademicCalendarEventRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AcademicCalendarService {

    private final AcademicCalendarEventRepository eventRepository;

    public AcademicCalendarService(AcademicCalendarEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional(readOnly = true)
    public List<CalendarEventResponse> listEvents(String eventType) {
        UUID collegeId = TenantContext.requireCollegeId();
        return eventRepository.findAllByCollegeIdOrderByStartDateAsc(collegeId).stream()
                .filter(e -> eventType == null || eventType.isBlank()
                        || eventType.equalsIgnoreCase(e.getEventType()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CalendarEventResponse createEvent(UpsertCalendarEventRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();
        validateDates(request);

        AcademicCalendarEventEntity entity = new AcademicCalendarEventEntity(
                collegeId,
                request.title(),
                request.eventType(),
                request.startDate(),
                request.endDate(),
                request.description(),
                request.attachmentKey());
        return toResponse(eventRepository.save(entity));
    }

    @Transactional
    public CalendarEventResponse updateEvent(UUID id, UpsertCalendarEventRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();
        validateDates(request);

        AcademicCalendarEventEntity entity = eventRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Calendar event not found."));
        entity.update(
                request.title(),
                request.eventType(),
                request.startDate(),
                request.endDate(),
                request.description(),
                request.attachmentKey());
        return toResponse(eventRepository.save(entity));
    }

    @Transactional
    public void deleteEvent(UUID id) {
        UUID collegeId = TenantContext.requireCollegeId();
        AcademicCalendarEventEntity entity = eventRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Calendar event not found."));
        eventRepository.delete(entity);
    }

    private void validateDates(UpsertCalendarEventRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_DATE_RANGE",
                    "End date cannot be earlier than start date.");
        }
    }

    private CalendarEventResponse toResponse(AcademicCalendarEventEntity e) {
        return new CalendarEventResponse(
                e.getId(),
                e.getCollegeId(),
                e.getTitle(),
                e.getEventType(),
                e.getStartDate(),
                e.getEndDate(),
                e.getDescription(),
                e.getAttachmentKey(),
                e.getCreatedAt());
    }
}