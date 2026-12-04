package com.collegeerp.fees.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class FeeDtos {

    private FeeDtos() {
    }

    public record CreateFeeStructureRequest(
            @NotNull(message = "Program ID is required") UUID programId,
            @NotNull(message = "Batch ID is required") UUID batchId,
            @NotNull(message = "Semester ID is required") UUID semesterId,
            @NotBlank(message = "Fee head is required") @Pattern(regexp = "^(TUITION|HOSTEL_MESS|EXAM_ARREAR|LAB_LIBRARY|OTHER)$", message = "Invalid fee head") String feeHead,
            @NotBlank(message = "Title is required") @Size(max = 150) String title,
            @NotNull(message = "Amount is required") @DecimalMin(value = "0.00", message = "Amount must be >= 0") BigDecimal amount,
            @NotNull(message = "Due date is required") LocalDate dueDate) {
    }

    public record FeeStructureResponse(
            UUID id,
            UUID collegeId,
            UUID programId,
            UUID batchId,
            UUID semesterId,
            String feeHead,
            String title,
            BigDecimal amount,
            LocalDate dueDate,
            Instant createdAt) {
    }

    public record CreateScholarshipRequest(
            @NotNull(message = "Student ID is required") UUID studentId,
            @NotNull(message = "Semester ID is required") UUID semesterId,
            @NotBlank(message = "Scholarship type is required") @Pattern(regexp = "^(FIRST_GRADUATE|MERIT|SC_ST|SPORTS|MANAGEMENT)$", message = "Invalid scholarship type") String scholarshipType,
            @NotBlank(message = "Title is required") @Size(max = 150) String title,
            @NotBlank(message = "Discount type is required") @Pattern(regexp = "^(FIXED|PERCENTAGE)$", message = "Discount type must be FIXED or PERCENTAGE") String discountType,
            @NotNull(message = "Discount value is required") @DecimalMin(value = "0.00", message = "Discount value must be >= 0") BigDecimal discountValue) {
    }

    public record ScholarshipResponse(
            UUID id,
            UUID studentId,
            String studentRegNo,
            String studentName,
            UUID semesterId,
            String scholarshipType,
            String title,
            String discountType,
            BigDecimal discountValue,
            Instant createdAt) {
    }

    public record GenerateInvoicesRequest(
            @NotNull(message = "Program ID is required") UUID programId,
            @NotNull(message = "Batch ID is required") UUID batchId,
            @NotNull(message = "Semester ID is required") UUID semesterId) {
    }

    public record BatchInvoiceGenerationResponse(
            int totalStudents,
            int createdCount,
            int updatedCount,
            BigDecimal totalNetBilled) {
    }

    public record StudentInvoiceResponse(
            UUID id,
            String invoiceNumber,
            UUID studentId,
            String studentRegNo,
            String studentName,
            UUID semesterId,
            BigDecimal grossAmount,
            BigDecimal scholarshipDiscount,
            BigDecimal netAmount,
            BigDecimal paidAmount,
            String status,
            LocalDate dueDate,
            String lineItemsJson,
            Instant createdAt) {
    }
}