package com.collegeerp.leave.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "leave_od_requests")
public class LeaveOdRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "requested_by_user_id")
    private UUID requestedByUserId;

    @Column(name = "request_type", nullable = false, length = 20)
    private String requestType;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    @Column(name = "reason", nullable = false, columnDefinition = "text")
    private String reason;

    @Column(name = "proof_key", columnDefinition = "text")
    private String proofKey;

    @Column(name = "approval_stage", nullable = false, length = 20)
    private String approvalStage = "PENDING_MENTOR";

    @Column(name = "mentor_reviewed_by")
    private UUID mentorReviewedBy;

    @Column(name = "mentor_reviewed_at")
    private Instant mentorReviewedAt;

    @Column(name = "mentor_remarks", columnDefinition = "text")
    private String mentorRemarks;

    @Column(name = "hod_reviewed_by")
    private UUID hodReviewedBy;

    @Column(name = "hod_reviewed_at")
    private Instant hodReviewedAt;

    @Column(name = "hod_remarks", columnDefinition = "text")
    private String hodRemarks;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LeaveOdRequestEntity() {
    }

    public LeaveOdRequestEntity(
            UUID collegeId,
            UUID studentId,
            UUID requestedByUserId,
            String requestType,
            LocalDate fromDate,
            LocalDate toDate,
            String reason,
            String proofKey) {
        this.collegeId = collegeId;
        this.studentId = studentId;
        this.requestedByUserId = requestedByUserId;
        this.requestType = requestType.trim().toUpperCase();
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.reason = reason.trim();
        this.proofKey = proofKey != null && !proofKey.isBlank() ? proofKey.trim() : null;
        this.approvalStage = "PENDING_MENTOR";
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null)
            this.createdAt = now;
        if (this.updatedAt == null)
            this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void applyMentorDecision(boolean approved, UUID reviewerId, String remarks) {
        this.approvalStage = approved ? "PENDING_HOD" : "REJECTED";
        this.mentorReviewedBy = reviewerId;
        this.mentorReviewedAt = Instant.now();
        this.mentorRemarks = remarks != null && !remarks.isBlank() ? remarks.trim() : null;
        this.updatedAt = Instant.now();
    }

    public void applyHodDecision(boolean approved, UUID reviewerId, String remarks) {
        this.approvalStage = approved ? "APPROVED" : "REJECTED";
        this.hodReviewedBy = reviewerId;
        this.hodReviewedAt = Instant.now();
        this.hodRemarks = remarks != null && !remarks.isBlank() ? remarks.trim() : null;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public UUID getRequestedByUserId() {
        return requestedByUserId;
    }

    public String getRequestType() {
        return requestType;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public String getReason() {
        return reason;
    }

    public String getProofKey() {
        return proofKey;
    }

    public String getApprovalStage() {
        return approvalStage;
    }

    public UUID getMentorReviewedBy() {
        return mentorReviewedBy;
    }

    public Instant getMentorReviewedAt() {
        return mentorReviewedAt;
    }

    public String getMentorRemarks() {
        return mentorRemarks;
    }

    public UUID getHodReviewedBy() {
        return hodReviewedBy;
    }

    public Instant getHodReviewedAt() {
        return hodReviewedAt;
    }

    public String getHodRemarks() {
        return hodRemarks;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}