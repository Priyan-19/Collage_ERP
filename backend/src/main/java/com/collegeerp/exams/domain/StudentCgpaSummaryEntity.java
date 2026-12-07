package com.collegeerp.exams.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_cgpa_summary")
public class StudentCgpaSummaryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "semester_id", nullable = false)
    private UUID semesterId;

    @Column(name = "total_credits", nullable = false, precision = 6, scale = 1)
    private BigDecimal totalCredits;

    @Column(name = "earned_credits", nullable = false, precision = 6, scale = 1)
    private BigDecimal earnedCredits;

    @Column(name = "sgpa", nullable = false, precision = 4, scale = 2)
    private BigDecimal sgpa;

    @Column(name = "cgpa", nullable = false, precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Column(name = "active_arrears", nullable = false)
    private int activeArrears;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;

    protected StudentCgpaSummaryEntity() {}

    public StudentCgpaSummaryEntity(UUID collegeId, UUID studentId, UUID semesterId) {
        this.collegeId = collegeId;
        this.studentId = studentId;
        this.semesterId = semesterId;
    }

    public void updateMetrics(BigDecimal totalCredits, BigDecimal earnedCredits,
                              BigDecimal sgpa, BigDecimal cgpa, int activeArrears) {
        this.totalCredits = totalCredits;
        this.earnedCredits = earnedCredits;
        this.sgpa = sgpa;
        this.cgpa = cgpa;
        this.activeArrears = activeArrears;
        this.calculatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getStudentId() { return studentId; }
    public UUID getSemesterId() { return semesterId; }
    public BigDecimal getTotalCredits() { return totalCredits; }
    public BigDecimal getEarnedCredits() { return earnedCredits; }
    public BigDecimal getSgpa() { return sgpa; }
    public BigDecimal getCgpa() { return cgpa; }
    public int getActiveArrears() { return activeArrears; }
}