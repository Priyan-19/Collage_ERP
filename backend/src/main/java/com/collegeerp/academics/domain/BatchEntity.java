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
@Table(name = "batches")
public class BatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "program_id", nullable = false)
    private UUID programId;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "start_year", nullable = false)
    private int startYear;

    @Column(name = "end_year", nullable = false)
    private int endYear;

    @Column(name = "current_semester", nullable = false)
    private int currentSemester;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BatchEntity() {
    }

    public BatchEntity(UUID collegeId, UUID programId, String name, int startYear, int endYear, int currentSemester) {
        this.collegeId = collegeId;
        this.programId = programId;
        this.name = name.trim();
        this.startYear = startYear;
        this.endYear = endYear;
        this.currentSemester = currentSemester;
        this.active = true;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void update(UUID programId, String name, int startYear, int endYear, int currentSemester, boolean active) {
        this.programId = programId;
        this.name = name.trim();
        this.startYear = startYear;
        this.endYear = endYear;
        this.currentSemester = currentSemester;
        this.active = active;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public UUID getProgramId() {
        return programId;
    }

    public String getName() {
        return name;
    }

    public int getStartYear() {
        return startYear;
    }

    public int getEndYear() {
        return endYear;
    }

    public int getCurrentSemester() {
        return currentSemester;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}