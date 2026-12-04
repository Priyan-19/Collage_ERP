package com.collegeerp.academics.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "academic_calendar_events")
public class AcademicCalendarEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "event_type", nullable = false, length = 30)
    private String eventType;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "attachment_key", columnDefinition = "text")
    private String attachmentKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AcademicCalendarEventEntity() {
    }

    public AcademicCalendarEventEntity(
            UUID collegeId,
            String title,
            String eventType,
            LocalDate startDate,
            LocalDate endDate,
            String description,
            String attachmentKey) {
        this.collegeId = collegeId;
        this.title = title.trim();
        this.eventType = eventType.trim().toUpperCase();
        this.startDate = startDate;
        this.endDate = endDate;
        this.description = description != null && !description.isBlank() ? description.trim() : null;
        this.attachmentKey = attachmentKey != null && !attachmentKey.isBlank() ? attachmentKey.trim() : null;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null)
            this.createdAt = Instant.now();
    }

    public void update(
            String title,
            String eventType,
            LocalDate startDate,
            LocalDate endDate,
            String description,
            String attachmentKey) {
        this.title = title.trim();
        this.eventType = eventType.trim().toUpperCase();
        this.startDate = startDate;
        this.endDate = endDate;
        this.description = description != null && !description.isBlank() ? description.trim() : null;
        this.attachmentKey = attachmentKey != null && !attachmentKey.isBlank() ? attachmentKey.trim() : null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public String getTitle() {
        return title;
    }

    public String getEventType() {
        return eventType;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public String getDescription() {
        return description;
    }

    public String getAttachmentKey() {
        return attachmentKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}