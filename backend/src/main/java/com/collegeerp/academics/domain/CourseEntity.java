package com.collegeerp.academics.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "courses")
public class CourseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "semester_number", nullable = false)
    private int semesterNumber;

    @Column(name = "course_code", nullable = false, length = 20)
    private String courseCode;

    @Column(name = "course_name", nullable = false, length = 200)
    private String courseName;

    @Column(name = "credits", nullable = false, precision = 3, scale = 1)
    private BigDecimal credits;

    @Column(name = "course_type", nullable = false, length = 20)
    private String courseType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CourseEntity() {
    }

    public CourseEntity(
            UUID collegeId,
            UUID departmentId,
            int semesterNumber,
            String courseCode,
            String courseName,
            BigDecimal credits,
            String courseType) {
        this.collegeId = collegeId;
        this.departmentId = departmentId;
        this.semesterNumber = semesterNumber;
        this.courseCode = courseCode.trim().toUpperCase();
        this.courseName = courseName.trim();
        this.credits = credits;
        this.courseType = courseType.trim().toUpperCase();
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void update(
            UUID departmentId,
            int semesterNumber,
            String courseCode,
            String courseName,
            BigDecimal credits,
            String courseType) {
        this.departmentId = departmentId;
        this.semesterNumber = semesterNumber;
        this.courseCode = courseCode.trim().toUpperCase();
        this.courseName = courseName.trim();
        this.credits = credits;
        this.courseType = courseType.trim().toUpperCase();
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public int getSemesterNumber() {
        return semesterNumber;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getCourseName() {
        return courseName;
    }

    public BigDecimal getCredits() {
        return credits;
    }

    public String getCourseType() {
        return courseType;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}