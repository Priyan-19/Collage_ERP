package com.collegeerp.students.domain;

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
@Table(name = "students")
public class StudentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "reg_no", nullable = false, length = 50)
    private String regNo;

    @Column(name = "roll_no", length = 50)
    private String rollNo;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "batch_id", nullable = false)
    private UUID batchId;

    @Column(name = "current_semester_id", nullable = false)
    private UUID currentSemesterId;

    @Column(name = "section", nullable = false, length = 10)
    private String section;

    @Column(name = "mentor_user_id")
    private UUID mentorUserId;

    @Column(name = "access_status", nullable = false, length = 20)
    private String accessStatus = "ACTIVE";

    @Column(name = "restriction_reason", columnDefinition = "text")
    private String restrictionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StudentEntity() {
    }

    public StudentEntity(
            UUID collegeId,
            String regNo,
            String rollNo,
            String fullName,
            UUID departmentId,
            UUID batchId,
            UUID currentSemesterId,
            String section,
            UUID mentorUserId) {
        this.collegeId = collegeId;
        this.regNo = regNo.trim().toUpperCase();
        this.rollNo = rollNo != null && !rollNo.isBlank() ? rollNo.trim().toUpperCase() : null;
        this.fullName = fullName.trim();
        this.departmentId = departmentId;
        this.batchId = batchId;
        this.currentSemesterId = currentSemesterId;
        this.section = section.trim().toUpperCase();
        this.mentorUserId = mentorUserId;
        this.accessStatus = "ACTIVE";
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

    public void update(
            String regNo,
            String rollNo,
            String fullName,
            UUID departmentId,
            UUID batchId,
            UUID currentSemesterId,
            String section,
            UUID mentorUserId,
            String accessStatus,
            String restrictionReason) {
        this.regNo = regNo.trim().toUpperCase();
        this.rollNo = rollNo != null && !rollNo.isBlank() ? rollNo.trim().toUpperCase() : null;
        this.fullName = fullName.trim();
        this.departmentId = departmentId;
        this.batchId = batchId;
        this.currentSemesterId = currentSemesterId;
        this.section = section.trim().toUpperCase();
        this.mentorUserId = mentorUserId;
        this.accessStatus = accessStatus != null ? accessStatus.trim().toUpperCase() : "ACTIVE";
        this.restrictionReason = "RESTRICTED".equals(this.accessStatus) ? restrictionReason : null;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public String getRegNo() {
        return regNo;
    }

    public String getRollNo() {
        return rollNo;
    }

    public String getFullName() {
        return fullName;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public UUID getBatchId() {
        return batchId;
    }

    public UUID getCurrentSemesterId() {
        return currentSemesterId;
    }

    public String getSection() {
        return section;
    }

    public UUID getMentorUserId() {
        return mentorUserId;
    }

    public String getAccessStatus() {
        return accessStatus;
    }

    public String getRestrictionReason() {
        return restrictionReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}