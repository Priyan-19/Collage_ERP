package com.collegeerp.campusdesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class CampusDeskDtos {
    private CampusDeskDtos() {}

    public record IssueBookRequest(
            @NotNull UUID studentId,
            @NotBlank @Size(max = 200) String bookTitle,
            @Size(max = 40) String bookIsbn,
            LocalDate issuedDate,
            @NotNull LocalDate dueDate
    ) {}

    public record ReturnBookRequest(
            BigDecimal fineAmount
    ) {}

    public record LibraryLoanResponse(
            UUID id,
            UUID studentId,
            String studentRegNo,
            String studentName,
            String bookTitle,
            String bookIsbn,
            LocalDate issuedDate,
            LocalDate dueDate,
            Instant returnedAt,
            BigDecimal fineAmount,
            String status
    ) {}

    public record CreateGrievanceRequest(
            UUID studentId,
            @NotBlank @Pattern(regexp = "^(ACADEMIC|ATTENDANCE|FEES|TRANSPORT|HOSTEL|OTHER)$") String category,
            @NotBlank @Size(max = 150) String subject,
            @NotBlank String description
    ) {}

    public record ResolveGrievanceRequest(
            @NotBlank @Pattern(regexp = "^(OPEN|IN_PROGRESS|RESOLVED|CLOSED)$") String status,
            String resolutionNotes
    ) {}

    public record GrievanceResponse(
            UUID id,
            UUID studentId,
            String studentRegNo,
            String studentName,
            UUID raisedByUserId,
            String raisedByName,
            String category,
            String subject,
            String description,
            String status,
            String resolutionNotes,
            Instant resolvedAt,
            Instant createdAt
    ) {}

    public record DirectoryContactResponse(
            UUID userId,
            String fullName,
            String role,
            String email,
            String phone,
            String departmentName
    ) {}
}
