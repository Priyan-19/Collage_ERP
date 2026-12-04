package com.collegeerp.academics.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "timetable_slots")
public class TimetableSlotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "batch_id", nullable = false)
    private UUID batchId;

    @Column(name = "semester_id", nullable = false)
    private UUID semesterId;

    @Column(name = "section", nullable = false, length = 10)
    private String section;

    @Column(name = "day_of_week", nullable = false, length = 10)
    private String dayOfWeek;

    @Column(name = "period_number", nullable = false)
    private int periodNumber;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "faculty_user_id")
    private UUID facultyUserId;

    @Column(name = "room_code", length = 30)
    private String roomCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TimetableSlotEntity() {
    }

    public TimetableSlotEntity(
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
        this.collegeId = collegeId;
        this.departmentId = departmentId;
        this.batchId = batchId;
        this.semesterId = semesterId;
        this.section = section.trim().toUpperCase();
        this.dayOfWeek = dayOfWeek.trim().toUpperCase();
        this.periodNumber = periodNumber;
        this.courseId = courseId;
        this.facultyUserId = facultyUserId;
        this.roomCode = roomCode != null && !roomCode.isBlank() ? roomCode.trim().toUpperCase() : null;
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

    public void updateSlot(UUID courseId, UUID facultyUserId, String roomCode) {
        this.courseId = courseId;
        this.facultyUserId = facultyUserId;
        this.roomCode = roomCode != null && !roomCode.isBlank() ? roomCode.trim().toUpperCase() : null;
        this.updatedAt = Instant.now();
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

    public UUID getBatchId() {
        return batchId;
    }

    public UUID getSemesterId() {
        return semesterId;
    }

    public String getSection() {
        return section;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public int getPeriodNumber() {
        return periodNumber;
    }

    public UUID getCourseId() {
        return courseId;
    }

    public UUID getFacultyUserId() {
        return facultyUserId;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}