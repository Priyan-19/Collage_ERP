package com.collegeerp.circulars.domain;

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
@Table(name = "course_assignments")
public class CourseAssignmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "semester_id", nullable = false)
    private UUID semesterId;

    @Column(name = "faculty_user_id")
    private UUID facultyUserId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "max_marks")
    private Integer maxMarks;

    @Column(name = "attachment_key", columnDefinition = "text")
    private String attachmentKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CourseAssignmentEntity() {
    }

    public CourseAssignmentEntity(
            UUID collegeId,
            UUID courseId,
            UUID semesterId,
            UUID facultyUserId,
            String title,
            String description,
            LocalDate dueDate,
            Integer maxMarks,
            String attachmentKey) {
        this.collegeId = collegeId;
        this.courseId = courseId;
        this.semesterId = semesterId;
        this.facultyUserId = facultyUserId;
        this.title = title.trim();
        this.description = description.trim();
        this.dueDate = dueDate;
        this.maxMarks = maxMarks;
        this.attachmentKey = attachmentKey != null && !attachmentKey.isBlank() ? attachmentKey.trim() : null;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null)
            this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public UUID getCourseId() {
        return courseId;
    }

    public UUID getSemesterId() {
        return semesterId;
    }

    public UUID getFacultyUserId() {
        return facultyUserId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Integer getMaxMarks() {
        return maxMarks;
    }

    public String getAttachmentKey() {
        return attachmentKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}