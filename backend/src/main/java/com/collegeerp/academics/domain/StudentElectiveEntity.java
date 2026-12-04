package com.collegeerp.academics.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_electives")
public class StudentElectiveEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "semester_id", nullable = false)
    private UUID semesterId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected StudentElectiveEntity() {
    }

    public StudentElectiveEntity(UUID collegeId, UUID studentId, UUID courseId, UUID semesterId) {
        this.collegeId = collegeId;
        this.studentId = studentId;
        this.courseId = courseId;
        this.semesterId = semesterId;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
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

    public UUID getCourseId() {
        return courseId;
    }

    public UUID getSemesterId() {
        return semesterId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}