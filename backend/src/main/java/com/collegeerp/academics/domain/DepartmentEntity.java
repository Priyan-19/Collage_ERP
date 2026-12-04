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
@Table(name = "departments")
public class DepartmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "program_id", nullable = false)
    private UUID programId;

    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "hod_user_id")
    private UUID hodUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DepartmentEntity() {
    }

    public DepartmentEntity(UUID collegeId, UUID programId, String code, String name, UUID hodUserId) {
        this.collegeId = collegeId;
        this.programId = programId;
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.hodUserId = hodUserId;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void update(UUID programId, String code, String name, UUID hodUserId) {
        this.programId = programId;
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.hodUserId = hodUserId;
    }

    public void assignHod(UUID hodUserId) {
        this.hodUserId = hodUserId;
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

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public UUID getHodUserId() {
        return hodUserId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}