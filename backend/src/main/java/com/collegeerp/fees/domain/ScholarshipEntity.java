package com.collegeerp.fees.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "scholarships")
public class ScholarshipEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "semester_id", nullable = false)
    private UUID semesterId;

    @Column(name = "scholarship_type", nullable = false, length = 30)
    private String scholarshipType;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "discount_type", nullable = false, length = 20)
    private String discountType;

    @Column(name = "discount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ScholarshipEntity() {
    }

    public ScholarshipEntity(
            UUID collegeId,
            UUID studentId,
            UUID semesterId,
            String scholarshipType,
            String title,
            String discountType,
            BigDecimal discountValue) {
        this.collegeId = collegeId;
        this.studentId = studentId;
        this.semesterId = semesterId;
        this.scholarshipType = scholarshipType.trim().toUpperCase();
        this.title = title.trim();
        this.discountType = discountType.trim().toUpperCase();
        this.discountValue = discountValue;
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

    public UUID getStudentId() {
        return studentId;
    }

    public UUID getSemesterId() {
        return semesterId;
    }

    public String getScholarshipType() {
        return scholarshipType;
    }

    public String getTitle() {
        return title;
    }

    public String getDiscountType() {
        return discountType;
    }

    public BigDecimal getDiscountValue() {
        return discountValue;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}