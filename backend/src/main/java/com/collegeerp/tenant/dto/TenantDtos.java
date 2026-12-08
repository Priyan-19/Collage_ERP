package com.collegeerp.tenant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TenantDtos {

        private TenantDtos() {
        }

        public record OnboardCollegeRequest(
                        @NotBlank(message = "College code is required") @Pattern(regexp = "^[A-Za-z0-9_-]{2,20}$", message = "College code must be 2-20 alphanumeric/underscore/dash characters") String code,
                        @NotBlank(message = "College name is required") @Size(max = 255) String name,
                        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Primary color must be a 6-digit hex color like #1E3A8A") String primaryColor,
                        @Size(max = 150) String adminFullName,
                        @Size(max = 150) String adminName,
                        @NotBlank(message = "Admin email is required") @Email String adminEmail,
                        @NotBlank(message = "Admin password is required") @Size(min = 8, max = 100, message = "Password must be 8-100 characters") String adminPassword,
                        String collegeType) {
                public OnboardCollegeRequest(
                                String code, String name, String primaryColor,
                                String adminFullName, String adminName,
                                String adminEmail, String adminPassword) {
                        this(code, name, primaryColor, adminFullName, adminName, adminEmail, adminPassword, null);
                }
                public String getEffectiveAdminName() {
                        if (adminFullName != null && !adminFullName.isBlank()) {
                                return adminFullName.trim();
                        }
                        if (adminName != null && !adminName.isBlank()) {
                                return adminName.trim();
                        }
                        return "Campus Administrator";
                }
        }

        public record UpdateCampusBrandingRequest(
                        @NotBlank(message = "College name is required") @Size(max = 255) String name,
                        @Size(max = 2048) String logoUrl,
                        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Primary color must be a 6-digit hex color like #1E3A8A") String primaryColor) {
        }

        public record CollegeSummaryResponse(
                        UUID id,
                        String code,
                        String name,
                        String logoUrl,
                        String primaryColor,
                        String status,
                        Instant createdAt) {
        }
}
