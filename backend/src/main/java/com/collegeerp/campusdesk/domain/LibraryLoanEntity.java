package com.collegeerp.campusdesk.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "library_loans")
public class LibraryLoanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "book_title", nullable = false, length = 200)
    private String bookTitle;

    @Column(name = "book_isbn", length = 40)
    private String bookIsbn;

    @Column(name = "issued_date", nullable = false)
    private LocalDate issuedDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "returned_at")
    private Instant returnedAt;

    @Column(name = "fine_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal fineAmount = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ISSUED";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LibraryLoanEntity() {}

    public LibraryLoanEntity(UUID collegeId, UUID studentId, String bookTitle, String bookIsbn,
                             LocalDate issuedDate, LocalDate dueDate) {
        this.collegeId = collegeId;
        this.studentId = studentId;
        this.bookTitle = bookTitle.trim();
        this.bookIsbn = bookIsbn != null && !bookIsbn.isBlank() ? bookIsbn.trim() : null;
        this.issuedDate = issuedDate != null ? issuedDate : LocalDate.now();
        this.dueDate = dueDate;
        this.fineAmount = BigDecimal.ZERO;
        this.status = "ISSUED";
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) this.createdAt = Instant.now();
    }

    public void markReturned(BigDecimal fineAmount) {
        this.returnedAt = Instant.now();
        this.fineAmount = fineAmount != null ? fineAmount : BigDecimal.ZERO;
        this.status = "RETURNED";
    }

    public UUID getId() { return id; }
    public UUID getCollegeId() { return collegeId; }
    public UUID getStudentId() { return studentId; }
    public String getBookTitle() { return bookTitle; }
    public String getBookIsbn() { return bookIsbn; }
    public LocalDate getIssuedDate() { return issuedDate; }
    public LocalDate getDueDate() { return dueDate; }
    public Instant getReturnedAt() { return returnedAt; }
    public BigDecimal getFineAmount() { return fineAmount; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
