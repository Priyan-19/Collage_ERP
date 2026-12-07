package com.collegeerp.exams.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "exam_sessions")
public class ExamSessionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "semester_id", nullable = false)
    private UUID semesterId;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "exam_type", nullable = false, length = 20)
    private String examType; // CIA_1, CIA_2, MODEL, LAB, END_SEM

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "max_marks", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxMarks;

    @Column(name = "pass_marks", nullable = false, precision = 6, scale = 2)
    private BigDecimal passMarks;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "DRAFT"; // DRAFT, VERIFIED, PUBLISHED

    @Column(name = "published_by")
    private UUID publishedBy;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ExamSessionEntity() {}

    public ExamSessionEntity(UUID collegeId, UUID semesterId, UUID courseId, String examType,
                             String title, BigDecimal maxMarks, BigDecimal passMarks) {
        this.collegeId = collegeId;
        this.semesterId = semesterId;
        this.courseId = courseId;
        this.examType = examType.trim().toUpperCase();
        this.title = title.trim();
        this.maxMarks = maxMarks;
        this.passMarks = passMarks;
        this.status = "DRAFT";
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCollegeId() { return collegeId; }
    public UUID getSemesterId() { return semesterId; }
    public UUID getCourseId() { return courseId; }
    public String getExamType() { return examType; }
    public String getTitle() { return title; }
    public BigDecimal getMaxMarks() { return maxMarks; }
    public BigDecimal getPassMarks() { return passMarks; }
    public String getStatus() { return status; }
    public UUID getPublishedBy() { return publishedBy; }
    public Instant getPublishedAt() { return publishedAt; }

    public void setStatus(String status) { this.status = status; }
    public void publish(UUID coeUserId) {
        this.status = "PUBLISHED";
        this.publishedBy = coeUserId;
        this.publishedAt = Instant.now();
    }
}