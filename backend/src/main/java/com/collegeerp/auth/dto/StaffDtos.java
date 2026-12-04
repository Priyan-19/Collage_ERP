package com.collegeerp.auth.dto;

import com.collegeerp.auth.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class StaffDtos {

    private StaffDtos() {
    }

    public record CreateStaffRequest(
            @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @Size(max = 20) String phone,
            @NotNull(message = "Role is required") UserRole role,
            UUID departmentId,
            @NotBlank(message = "Initial password is required") @Size(min = 8, max = 100, message = "Password must be at least 8 characters") String password) {
    }

    public record UpdateStaffRequest(
            @NotBlank(message = "Full name is required") @Size(max = 150) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @Size(max = 20) String phone,
            @NotNull(message = "Role is required") UserRole role,
            UUID departmentId,
            boolean isActive) {
    }

    public record StaffResponse(
            UUID id,
            UUID collegeId,
            UserRole role,
            String fullName,
            String email,
            String phone,
            UUID departmentId,
            boolean isActive,
            Instant createdAt) {
    }
}