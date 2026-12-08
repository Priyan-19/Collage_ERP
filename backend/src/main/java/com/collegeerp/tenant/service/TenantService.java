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
import org.springframework.jdbc.core.JdbcTemplate;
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
    private final JdbcTemplate jdbcTemplate;

    public TenantService(
            CollegeRepository collegeRepository,
            SuperAdminCollegeRepository superAdminCollegeRepository,
            PasswordEncoder passwordEncoder,
            JdbcTemplate jdbcTemplate) {
        this.collegeRepository = collegeRepository;
        this.superAdminCollegeRepository = superAdminCollegeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public OnboardedCollegeResult onboardCollege(OnboardCollegeRequest request) {
        String passwordHash = passwordEncoder.encode(request.adminPassword());
        OnboardedCollegeResult result = superAdminCollegeRepository.createCollegeWithAdmin(
                request.code(),
                request.name(),
                request.primaryColor(),
                request.getEffectiveAdminName(),
                request.adminEmail(),
                passwordHash);
        seedDefaultProgramsAndDepartments(result.collegeId(), request.collegeType());
        return result;
    }

    private void seedDefaultProgramsAndDepartments(UUID collegeId, String collegeType) {
        if (collegeType == null || collegeType.isBlank()) {
            return;
        }
        String type = collegeType.trim().toUpperCase();
        if (!"ENGINEERING".equals(type) && !"ARTS_AND_SCIENCE".equals(type)) {
            return;
        }

        jdbcTemplate.execute("SELECT set_config('app.current_college_id', '" + collegeId + "', true)");

        if ("ENGINEERING".equals(type)) {
            UUID beId = insertProgram(collegeId, "B.E", "Bachelor of Engineering", 4, 8);
            insertDept(collegeId, beId, "CSE", "Computer Science and Engineering");
            insertDept(collegeId, beId, "ECE", "Electronics and Communication Engineering");
            insertDept(collegeId, beId, "EEE", "Electrical and Electronics Engineering");
            insertDept(collegeId, beId, "MECH", "Mechanical Engineering");

            UUID btechId = insertProgram(collegeId, "B.TECH", "Bachelor of Technology", 4, 8);
            insertDept(collegeId, btechId, "IT", "Information Technology");
            insertDept(collegeId, btechId, "AIDS", "Artificial Intelligence and Data Science");
        } else {
            UUID bscId = insertProgram(collegeId, "B.SC", "Bachelor of Science", 3, 6);
            insertDept(collegeId, bscId, "CS", "Computer Science");
            insertDept(collegeId, bscId, "IT", "Information Technology");
            insertDept(collegeId, bscId, "MATHS", "Mathematics");
            insertDept(collegeId, bscId, "PHYSICS", "Physics");

            UUID mscId = insertProgram(collegeId, "M.SC", "Master of Science", 2, 4);
            insertDept(collegeId, mscId, "CS", "Computer Science");
            insertDept(collegeId, mscId, "DATA_SCI", "Data Science");
        }
    }

    private UUID insertProgram(UUID collegeId, String code, String name, int years, int sems) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO programs (id, college_id, code, name, duration_years, total_semesters) VALUES (?, ?, ?, ?, ?, ?)",
                id, collegeId, code, name, years, sems);
        return id;
    }

    private void insertDept(UUID collegeId, UUID programId, String code, String name) {
        jdbcTemplate.update(
                "INSERT INTO departments (id, college_id, program_id, code, name) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID(), collegeId, programId, code, name);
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