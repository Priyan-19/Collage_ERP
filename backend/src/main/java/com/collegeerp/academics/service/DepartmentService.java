package com.collegeerp.academics.service;

import com.collegeerp.academics.domain.DepartmentEntity;
import com.collegeerp.academics.dto.AcademicDtos.CreateDepartmentRequest;
import com.collegeerp.academics.dto.AcademicDtos.DepartmentResponse;
import com.collegeerp.academics.dto.AcademicDtos.UpdateDepartmentRequest;
import com.collegeerp.academics.repository.DepartmentRepository;
import com.collegeerp.academics.repository.ProgramRepository;
import com.collegeerp.auth.repository.UserRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final UserRepository userRepository;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            ProgramRepository programRepository,
            UserRepository userRepository) {
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments() {
        UUID collegeId = TenantContext.requireCollegeId();
        return departmentRepository.findAllByCollegeIdOrderByCodeAsc(collegeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getDepartment(UUID departmentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return departmentRepository.findByIdAndCollegeId(departmentId, collegeId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentId));
    }

    public DepartmentResponse createDepartment(CreateDepartmentRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        validateProgramBelongsToTenant(req.programId(), collegeId);
        validateHodBelongsToTenant(req.hodUserId(), collegeId);

        DepartmentEntity entity = new DepartmentEntity(
                collegeId,
                req.programId(),
                req.code(),
                req.name(),
                req.hodUserId());
        return toResponse(departmentRepository.save(entity));
    }

    public DepartmentResponse updateDepartment(UUID departmentId, UpdateDepartmentRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        DepartmentEntity entity = departmentRepository.findByIdAndCollegeId(departmentId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentId));

        validateProgramBelongsToTenant(req.programId(), collegeId);
        validateHodBelongsToTenant(req.hodUserId(), collegeId);

        UUID resolvedHodId = req.hodUserId() != null ? req.hodUserId() : entity.getHodUserId();
        entity.update(req.programId(), req.code(), req.name(), resolvedHodId);
        return toResponse(departmentRepository.save(entity));
    }

    public void deleteDepartment(UUID departmentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        DepartmentEntity entity = departmentRepository.findByIdAndCollegeId(departmentId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentId));
        departmentRepository.delete(entity);
    }

    private void validateProgramBelongsToTenant(UUID programId, UUID collegeId) {
        if (!programRepository.findByIdAndCollegeId(programId, collegeId).isPresent()) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PROGRAM",
                    "Referenced Program ID does not belong to this college");
        }
    }

    private void validateHodBelongsToTenant(UUID hodUserId, UUID collegeId) {
        if (hodUserId != null && !userRepository.findByIdAndCollegeIdAndIsActiveTrue(hodUserId, collegeId).isPresent()) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_HOD",
                    "Referenced HOD User does not belong to this college");
        }
    }

    private DepartmentResponse toResponse(DepartmentEntity e) {
        return new DepartmentResponse(
                e.getId(),
                e.getCollegeId(),
                e.getProgramId(),
                e.getCode(),
                e.getName(),
                e.getHodUserId(),
                e.getCreatedAt());
    }
}
