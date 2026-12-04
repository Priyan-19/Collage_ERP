package com.collegeerp.tenant.service;

import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.tenant.domain.CollegeEntity;
import com.collegeerp.tenant.dto.TenantDtos.CollegeSummaryResponse;
import com.collegeerp.tenant.dto.TenantDtos.OnboardCollegeRequest;
import com.collegeerp.tenant.dto.TenantDtos.UpdateCampusBrandingRequest;
import com.collegeerp.tenant.repository.CollegeRepository;
import com.collegeerp.tenant.repository.SuperAdminCollegeRepository;
import com.collegeerp.tenant.repository.SuperAdminCollegeRepository.OnboardedCollegeResult;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TenantService {

    private final CollegeRepository collegeRepository;
    private final SuperAdminCollegeRepository superAdminCollegeRepository;
    private final PasswordEncoder passwordEncoder;

    public TenantService(
            CollegeRepository collegeRepository,
            SuperAdminCollegeRepository superAdminCollegeRepository,
            PasswordEncoder passwordEncoder) {
        this.collegeRepository = collegeRepository;
        this.superAdminCollegeRepository = superAdminCollegeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public OnboardedCollegeResult onboardCollege(OnboardCollegeRequest request) {
        String passwordHash = passwordEncoder.encode(request.adminPassword());
        return superAdminCollegeRepository.createCollegeWithAdmin(
                request.code(),
                request.name(),
                request.primaryColor(),
                request.getEffectiveAdminName(),
                request.adminEmail(),
                passwordHash);
    }

    @Transactional
    public void deleteCollege(UUID collegeId) {
        boolean deleted = superAdminCollegeRepository.deleteCollege(collegeId);
        if (!deleted) {
            throw new ResourceNotFoundException("College not found with id: " + collegeId);
        }
    }

    @Transactional(readOnly = true)
    public com.collegeerp.tenant.repository.SuperAdminCollegeRepository.CollegeStatsResult getCollegeStats(
            UUID collegeId) {
        if (!collegeRepository.existsById(collegeId)) {
            throw new com.collegeerp.common.exception.ResourceNotFoundException("College not found.");
        }
        return superAdminCollegeRepository.getCollegeStats(collegeId);
    }

    @Transactional(readOnly = true)
    public List<CollegeSummaryResponse> listAllColleges() {
        return collegeRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public CollegeSummaryResponse getCurrentCampus() {
        UUID collegeId = TenantContext.requireCollegeId();
        CollegeEntity college = collegeRepository.findById(collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));
        return toSummary(college);
    }

    @Transactional
    public CollegeSummaryResponse updateCurrentCampusBranding(UpdateCampusBrandingRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();
        CollegeEntity college = collegeRepository.findById(collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));
        college.updateBranding(request.name(), request.logoUrl(), request.primaryColor());
        return toSummary(collegeRepository.save(college));
    }

    private CollegeSummaryResponse toSummary(CollegeEntity entity) {
        return new CollegeSummaryResponse(
                entity.getId(),
                entity.getCode(),
                entity.getName(),
                entity.getLogoUrl(),
                entity.getPrimaryColor(),
                entity.getStatus(),
                entity.getCreatedAt());
    }
}