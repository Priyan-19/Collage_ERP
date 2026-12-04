package com.collegeerp.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id")
    private UUID collegeId;

    @Column(name = "department_id")
    private UUID departmentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private UserRole role;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "password_hash", columnDefinition = "text")
    private String passwordHash;

    @Column(name = "fcm_token", columnDefinition = "text")
    private String fcmToken;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserEntity() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public UserRole getRole() {
        return role;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActive() {
        return isActive;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static UserEntity createStaff(
            UUID collegeId,
            UserRole role,
            String fullName,
            String email,
            String phone,
            String passwordHash,
            UUID departmentId) {
        UserEntity user = new UserEntity();
        user.collegeId = collegeId;
        user.role = role;
        user.fullName = fullName;
        user.email = email != null ? email.toLowerCase().trim() : null;
        user.phone = phone != null && !phone.isBlank() ? phone.trim() : null;
        user.passwordHash = passwordHash;
        user.departmentId = departmentId;
        user.isActive = true;
        user.createdAt = Instant.now();
        user.updatedAt = Instant.now();
        return user;
    }

    public void updateStaff(
            String fullName,
            String email,
            String phone,
            UserRole role,
            UUID departmentId,
            boolean isActive) {
        this.fullName = fullName;
        if (email != null)
            this.email = email.toLowerCase().trim();
        if (phone != null)
            this.phone = phone.trim();
        this.role = role;
        this.departmentId = departmentId;
        this.isActive = isActive;
        this.updatedAt = Instant.now();
    }
}