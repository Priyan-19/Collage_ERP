package com.collegeerp.auth.service;

import com.collegeerp.academics.domain.DepartmentEntity;
import com.collegeerp.academics.repository.DepartmentRepository;
import com.collegeerp.auth.domain.UserEntity;
import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.auth.dto.StaffDtos.CreateStaffRequest;
import com.collegeerp.auth.dto.StaffDtos.StaffResponse;
import com.collegeerp.auth.dto.StaffDtos.UpdateStaffRequest;
import com.collegeerp.auth.repository.UserRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StaffService {

    private static final Set<UserRole> ALLOWED_STAFF_ROLES = Set.of(
            UserRole.COLLEGE_ADMIN,
            UserRole.COE,
            UserRole.HOD,
            UserRole.FACULTY,
            UserRole.ACCOUNTS);

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public StaffService(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> listStaff(UUID departmentId, UserRole role, UserPrincipal principal) {
        UUID collegeId = TenantContext.requireCollegeId();
        UUID effectiveDepartmentId = departmentId;

        if (principal != null && (principal.role() == UserRole.HOD || principal.role() == UserRole.FACULTY)) {
            UUID userDeptId = resolveHodDepartmentId(collegeId, principal.userId());
            if (departmentId != null && !departmentId.equals(userDeptId)) {
                throw new AccessDeniedException("You can only view staff in their own department.");
            }
            effectiveDepartmentId = userDeptId;
        }

        List<UserEntity> staffList;
        if (effectiveDepartmentId != null) {
            staffList = userRepository.findAllByCollegeIdAndDepartmentIdOrderByCreatedAtDesc(collegeId, effectiveDepartmentId);
        } else if (role != null) {
            staffList = userRepository.findAllByCollegeIdAndRoleOrderByCreatedAtDesc(collegeId, role);
        } else {
            staffList = userRepository.findAllByCollegeIdOrderByCreatedAtDesc(collegeId);
        }

        return staffList.stream()
                .filter(u -> ALLOWED_STAFF_ROLES.contains(u.getRole()))
                .filter(u -> role == null || u.getRole() == role)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StaffResponse getStaff(UUID staffId, UserPrincipal principal) {
        UUID collegeId = TenantContext.requireCollegeId();
        UserEntity user = userRepository.findByIdAndCollegeId(staffId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found with ID: " + staffId));

        if (!ALLOWED_STAFF_ROLES.contains(user.getRole())) {
            throw new ResourceNotFoundException("Staff member not found with ID: " + staffId);
        }

        if (principal != null && principal.role() == UserRole.HOD) {
            UUID hodDeptId = resolveHodDepartmentId(collegeId, principal.userId());
            if (!hodDeptId.equals(user.getDepartmentId())) {
                throw new AccessDeniedException("HOD cannot access staff from another department.");
            }
        }

        return toResponse(user);
    }

    @Transactional
    public StaffResponse createStaff(CreateStaffRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();

        if (!ALLOWED_STAFF_ROLES.contains(request.role())) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_ROLE",
                    "Cannot assign non-staff role: " + request.role());
        }

        if (userRepository.existsByCollegeIdAndEmailIgnoreCase(collegeId, request.email())) {
            throw new BusinessRuleException(
                    HttpStatus.CONFLICT,
                    "EMAIL_ALREADY_EXISTS",
                    "A user with this email address already exists in this institution.");
        }

        if (request.departmentId() != null) {
            departmentRepository.findByIdAndCollegeId(request.departmentId(), collegeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Academic department not found."));
        }

        String passwordHash = passwordEncoder.encode(request.password());
        UserEntity newStaff = UserEntity.createStaff(
                collegeId,
                request.role(),
                request.fullName().trim(),
                request.email(),
                request.phone(),
                passwordHash,
                request.departmentId());

        UserEntity saved = userRepository.save(newStaff);
        syncDepartmentHod(collegeId, saved);
        return toResponse(saved);
    }

    @Transactional
    public StaffResponse updateStaff(UUID staffId, UpdateStaffRequest request, UserPrincipal principal) {
        UUID collegeId = TenantContext.requireCollegeId();

        UserEntity user = userRepository.findByIdAndCollegeId(staffId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found with ID: " + staffId));

        if (principal != null && principal.role() == UserRole.HOD) {
            UUID hodDeptId = resolveHodDepartmentId(collegeId, principal.userId());
            if (!hodDeptId.equals(user.getDepartmentId())) {
                throw new AccessDeniedException("HOD cannot edit staff from another department.");
            }
            if (!hodDeptId.equals(request.departmentId())) {
                throw new AccessDeniedException("HOD cannot transfer staff to another department.");
            }
            if (request.role() != UserRole.FACULTY && request.role() != UserRole.HOD) {
                throw new AccessDeniedException("HOD can only manage FACULTY or HOD roles within their department.");
            }
        }

        if (!ALLOWED_STAFF_ROLES.contains(request.role())) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_ROLE",
                    "Cannot assign non-staff role: " + request.role());
        }

        if (userRepository.existsByCollegeIdAndEmailIgnoreCaseAndIdNot(collegeId, request.email(), staffId)) {
            throw new BusinessRuleException(
                    HttpStatus.CONFLICT,
                    "EMAIL_ALREADY_EXISTS",
                    "Another user with this email address already exists in this institution.");
        }

        if (request.departmentId() != null) {
            departmentRepository.findByIdAndCollegeId(request.departmentId(), collegeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Academic department not found."));
        }

        user.updateStaff(
                request.fullName().trim(),
                request.email(),
                request.phone(),
                request.role(),
                request.departmentId(),
                request.isActive());

        UserEntity saved = userRepository.save(user);
        syncDepartmentHod(collegeId, saved);
        return toResponse(saved);
    }

    @Transactional
    public void deleteStaff(UUID staffId) {
        UUID collegeId = TenantContext.requireCollegeId();

        UserEntity user = userRepository.findByIdAndCollegeId(staffId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found with ID: " + staffId));

        clearDepartmentHod(collegeId, staffId);
        userRepository.delete(user);
    }

    private void syncDepartmentHod(UUID collegeId, UserEntity staff) {
        UUID targetDeptId = (staff.getRole() == UserRole.HOD && staff.isActive())
                ? staff.getDepartmentId()
                : null;

        List<DepartmentEntity> currentHeaded = departmentRepository.findAllByCollegeIdAndHodUserId(collegeId, staff.getId());
        for (DepartmentEntity dept : currentHeaded) {
            if (!dept.getId().equals(targetDeptId)) {
                dept.assignHod(null);
                departmentRepository.save(dept);
            }
        }

        if (targetDeptId != null) {
            departmentRepository.findByIdAndCollegeId(targetDeptId, collegeId).ifPresent(dept -> {
                if (!staff.getId().equals(dept.getHodUserId())) {
                    dept.assignHod(staff.getId());
                    departmentRepository.save(dept);
                }
            });
        }
    }

    private void clearDepartmentHod(UUID collegeId, UUID staffId) {
        List<DepartmentEntity> currentHeaded = departmentRepository.findAllByCollegeIdAndHodUserId(collegeId, staffId);
        for (DepartmentEntity dept : currentHeaded) {
            dept.assignHod(null);
            departmentRepository.save(dept);
        }
    }

    private UUID resolveHodDepartmentId(UUID collegeId, UUID userId) {
        UserEntity user = userRepository.findByIdAndCollegeId(userId, collegeId)
                .orElseThrow(() -> new AccessDeniedException("User account not found."));
        if (user.getDepartmentId() != null) {
            return user.getDepartmentId();
        }
        return departmentRepository.findAllByCollegeIdAndHodUserId(collegeId, userId).stream()
                .map(DepartmentEntity::getId)
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("User account is not assigned to any department."));
    }

    private StaffResponse toResponse(UserEntity user) {
        return new StaffResponse(
                user.getId(),
                user.getCollegeId(),
                user.getRole(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getDepartmentId(),
                user.isActive(),
                user.getCreatedAt());
    }
}