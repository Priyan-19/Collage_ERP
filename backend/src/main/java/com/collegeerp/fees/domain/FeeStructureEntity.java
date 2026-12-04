package com.collegeerp.fees.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "fee_structures")
public class FeeStructureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "program_id", nullable = false)
    private UUID programId;

    @Column(name = "batch_id", nullable = false)
    private UUID batchId;

    @Column(name = "semester_id", nullable = false)
    private UUID semesterId;

    @Column(name = "fee_head", nullable = false, length = 30)
    private String feeHead;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected FeeStructureEntity() {
    }

    public FeeStructureEntity(
            UUID collegeId,
            UUID programId,
            UUID batchId,
            UUID semesterId,
            String feeHead,
            String title,
            BigDecimal amount,
            LocalDate dueDate) {
        this.collegeId = collegeId;
        this.programId = programId;
        this.batchId = batchId;
        this.semesterId = semesterId;
        this.feeHead = feeHead.trim().toUpperCase();
        this.title = title.trim();
        this.amount = amount;
        this.dueDate = dueDate;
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

    public UUID getProgramId() {
        return programId;
    }

    public UUID getBatchId() {
        return batchId;
    }

    public UUID getSemesterId() {
        return semesterId;
    }

    public String getFeeHead() {
        return feeHead;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}