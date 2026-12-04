package com.collegeerp.fees.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "student_fee_invoices")
public class StudentFeeInvoiceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "invoice_number", nullable = false, length = 50)
    private String invoiceNumber;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "semester_id", nullable = false)
    private UUID semesterId;

    @Column(name = "gross_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "scholarship_discount", nullable = false, precision = 12, scale = 2)
    private BigDecimal scholarshipDiscount;

    @Column(name = "net_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal netAmount;

    @Column(name = "paid_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "UNPAID";

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "line_items_json", columnDefinition = "text")
    private String lineItemsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StudentFeeInvoiceEntity() {
    }

    public StudentFeeInvoiceEntity(
            UUID collegeId,
            String invoiceNumber,
            UUID studentId,
            UUID semesterId,
            BigDecimal grossAmount,
            BigDecimal scholarshipDiscount,
            BigDecimal netAmount,
            LocalDate dueDate,
            String lineItemsJson) {
        this.collegeId = collegeId;
        this.invoiceNumber = invoiceNumber;
        this.studentId = studentId;
        this.semesterId = semesterId;
        this.grossAmount = grossAmount;
        this.scholarshipDiscount = scholarshipDiscount;
        this.netAmount = netAmount;
        this.paidAmount = BigDecimal.ZERO.setScale(2);
        this.status = netAmount.compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "UNPAID";
        this.dueDate = dueDate;
        this.lineItemsJson = lineItemsJson;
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

    public void recalculateAmounts(
            BigDecimal grossAmount,
            BigDecimal scholarshipDiscount,
            BigDecimal netAmount,
            LocalDate dueDate,
            String lineItemsJson) {
        this.grossAmount = grossAmount;
        this.scholarshipDiscount = scholarshipDiscount;
        this.netAmount = netAmount;
        this.dueDate = dueDate;
        this.lineItemsJson = lineItemsJson;
        if (this.paidAmount.compareTo(netAmount) >= 0) {
            this.status = "PAID";
        } else if (this.paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            this.status = "PARTIAL";
        } else {
            this.status = "UNPAID";
        }
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public UUID getSemesterId() {
        return semesterId;
    }

    public BigDecimal getGrossAmount() {
        return grossAmount;
    }

    public BigDecimal getScholarshipDiscount() {
        return scholarshipDiscount;
    }

    public BigDecimal getNetAmount() {
        return netAmount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public String getStatus() {
        return status;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public String getLineItemsJson() {
        return lineItemsJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}