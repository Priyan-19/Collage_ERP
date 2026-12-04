package com.collegeerp.academics.domain;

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
@Table(name = "semesters")
public class SemesterEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "batch_id", nullable = false)
    private UUID batchId;

    @Column(name = "semester_number", nullable = false)
    private int semesterNumber;

    @Column(name = "label", nullable = false, length = 50)
    private String label;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_current", nullable = false)
    private boolean current;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SemesterEntity() {
    }

    public SemesterEntity(
            UUID collegeId,
            UUID batchId,
            int semesterNumber,
            String label,
            LocalDate startDate,
            LocalDate endDate,
            boolean current) {
        this.collegeId = collegeId;
        this.batchId = batchId;
        this.semesterNumber = semesterNumber;
        this.label = label.trim();
        this.startDate = startDate;
        this.endDate = endDate;
        this.current = current;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void update(int semesterNumber, String label, LocalDate startDate, LocalDate endDate, boolean current) {
        this.semesterNumber = semesterNumber;
        this.label = label.trim();
        this.startDate = startDate;
        this.endDate = endDate;
        this.current = current;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public UUID getBatchId() {
        return batchId;
    }

    public int getSemesterNumber() {
        return semesterNumber;
    }

    public String getLabel() {
        return label;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public boolean isCurrent() {
        return current;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}