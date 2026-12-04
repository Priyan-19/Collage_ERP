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
@Table(name = "programs")
public class ProgramEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "duration_years", nullable = false)
    private short durationYears;

    @Column(name = "total_semesters", nullable = false)
    private short totalSemesters;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ProgramEntity() {
    }

    public ProgramEntity(UUID collegeId, String code, String name, short durationYears, short totalSemesters) {
        this.collegeId = collegeId;
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.durationYears = durationYears;
        this.totalSemesters = totalSemesters;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void update(String code, String name, short durationYears, short totalSemesters) {
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.durationYears = durationYears;
        this.totalSemesters = totalSemesters;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public short getDurationYears() {
        return durationYears;
    }

    public short getTotalSemesters() {
        return totalSemesters;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}