package com.collegeerp.academics.service;

import com.collegeerp.academics.domain.ProgramEntity;
import com.collegeerp.academics.dto.AcademicDtos.CreateProgramRequest;
import com.collegeerp.academics.dto.AcademicDtos.ProgramResponse;
import com.collegeerp.academics.dto.AcademicDtos.UpdateProgramRequest;
import com.collegeerp.academics.repository.ProgramRepository;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ProgramService {

    private final ProgramRepository programRepository;

    public ProgramService(ProgramRepository programRepository) {
        this.programRepository = programRepository;
    }

    @Transactional(readOnly = true)
    public List<ProgramResponse> listPrograms() {
        UUID collegeId = TenantContext.requireCollegeId();
        return programRepository.findAllByCollegeIdOrderByCodeAsc(collegeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProgramResponse getProgram(UUID programId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return programRepository.findByIdAndCollegeId(programId, collegeId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Program not found with ID: " + programId));
    }

    public ProgramResponse createProgram(CreateProgramRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        ProgramEntity entity = new ProgramEntity(
                collegeId,
                req.code(),
                req.name(),
                req.durationYears(),
                req.totalSemesters());
        return toResponse(programRepository.save(entity));
    }

    public ProgramResponse updateProgram(UUID programId, UpdateProgramRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        ProgramEntity entity = programRepository.findByIdAndCollegeId(programId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Program not found with ID: " + programId));
        entity.update(req.code(), req.name(), req.durationYears(), req.totalSemesters());
        return toResponse(programRepository.save(entity));
    }

    public void deleteProgram(UUID programId) {
        UUID collegeId = TenantContext.requireCollegeId();
        ProgramEntity entity = programRepository.findByIdAndCollegeId(programId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Program not found with ID: " + programId));
        programRepository.delete(entity);
    }

    private ProgramResponse toResponse(ProgramEntity e) {
        return new ProgramResponse(
                e.getId(),
                e.getCollegeId(),
                e.getCode(),
                e.getName(),
                e.getDurationYears(),
                e.getTotalSemesters(),
                e.getCreatedAt());
    }
}