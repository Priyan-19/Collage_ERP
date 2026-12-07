package com.collegeerp.campusdesk.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "grievance_tickets")
public class GrievanceTicketEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "student_id")
    private UUID studentId;

    @Column(name = "raised_by_user_id", nullable = false)
    private UUID raisedByUserId;

    @Column(name = "category", nullable = false, length = 30)
    private String category;

    @Column(name = "subject", nullable = false, length = 150)
    private String subject;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "OPEN";

    @Column(name = "assigned_to_user_id")
    private UUID assignedToUserId;

    @Column(name = "resolution_notes", columnDefinition = "text")
    private String resolutionNotes;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GrievanceTicketEntity() {}

    public GrievanceTicketEntity(UUID collegeId, UUID studentId, UUID raisedByUserId,
                                 String category, String subject, String description) {
        this.collegeId = collegeId;
        this.studentId = studentId;
        this.raisedByUserId = raisedByUserId;
        this.category = category.trim().toUpperCase();
        this.subject = subject.trim();
        this.description = description.trim();
        this.status = "OPEN";
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateResolution(String status, UUID assignedToUserId, String resolutionNotes) {
        this.status = status.trim().toUpperCase();
        if (assignedToUserId != null) {
            this.assignedToUserId = assignedToUserId;
        }
        if (resolutionNotes != null) {
            this.resolutionNotes = resolutionNotes.trim();
        }
        if ("RESOLVED".equals(this.status) || "CLOSED".equals(this.status)) {
            this.resolvedAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public UUID getCollegeId() { return collegeId; }
    public UUID getStudentId() { return studentId; }
    public UUID getRaisedByUserId() { return raisedByUserId; }
    public String getCategory() { return category; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public UUID getAssignedToUserId() { return assignedToUserId; }
    public String getResolutionNotes() { return resolutionNotes; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
