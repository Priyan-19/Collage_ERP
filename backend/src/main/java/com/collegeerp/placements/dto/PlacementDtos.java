package com.collegeerp.placements.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class PlacementDtos {

    private PlacementDtos() {
    }

    public record CreateDriveRequest(
            @NotBlank String companyName,
            @NotBlank String jobRole,
            BigDecimal packageLpa,
            @NotNull LocalDate driveDate,
            String description) {
    }

    public record DriveResponse(
            UUID id,
            String companyName,
            String jobRole,
            BigDecimal packageLpa,
            LocalDate driveDate,
            String description,
            int applicantsCount,
            int offersCount,
            Instant createdAt) {
    }

    public record UpsertApplicationRequest(
            @NotNull UUID studentId,
            @NotBlank String status,
            @Min(0) int roundsCleared,
            String eliminatedRound,
            boolean offerLetterReceived,
            String offerPackage,
            String remarks) {
    }

    public record ApplicationResponse(
            UUID id,
            UUID driveId,
            UUID studentId,
            String studentRegNo,
            String studentName,
            String departmentCode,
            String status,
            int roundsCleared,
            String eliminatedRound,
            boolean offerLetterReceived,
            String offerPackage,
            String remarks,
            Instant updatedAt) {
    }
}
