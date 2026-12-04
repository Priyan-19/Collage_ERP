package com.collegeerp.academics.service;

import com.collegeerp.academics.domain.SemesterEntity;
import com.collegeerp.academics.dto.AcademicDtos.CreateSemesterRequest;
import com.collegeerp.academics.dto.AcademicDtos.SemesterResponse;
import com.collegeerp.academics.dto.AcademicDtos.UpdateSemesterRequest;
import com.collegeerp.academics.repository.BatchRepository;
import com.collegeerp.academics.repository.SemesterRepository;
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
public class SemesterService {

    private final SemesterRepository semesterRepository;
    private final BatchRepository batchRepository;

    public SemesterService(SemesterRepository semesterRepository, BatchRepository batchRepository) {
        this.semesterRepository = semesterRepository;
        this.batchRepository = batchRepository;
    }

    @Transactional(readOnly = true)
    public List<SemesterResponse> listSemesters(UUID batchId) {
        UUID collegeId = TenantContext.requireCollegeId();
        List<SemesterEntity> semesters = (batchId != null)
                ? semesterRepository.findAllByCollegeIdAndBatchIdOrderBySemesterNumberAsc(collegeId, batchId)
                : semesterRepository.findAllByCollegeIdOrderBySemesterNumberAsc(collegeId);
        return semesters.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SemesterResponse getSemester(UUID semesterId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return semesterRepository.findByIdAndCollegeId(semesterId, collegeId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with ID: " + semesterId));
    }

    public SemesterResponse createSemester(CreateSemesterRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        if (!batchRepository.findByIdAndCollegeId(req.batchId(), collegeId).isPresent()) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_BATCH",
                    "Referenced Batch ID does not belong to this college");
        }
        if (req.startDate() != null && req.endDate() != null && req.endDate().isBefore(req.startDate())) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_DATE_RANGE",
                    "Semester end date cannot be before start date");
        }

        SemesterEntity entity = new SemesterEntity(
                collegeId,
                req.batchId(),
                req.semesterNumber(),
                req.label(),
                req.startDate(),
                req.endDate(),
                req.current());
        return toResponse(semesterRepository.save(entity));
    }

    public SemesterResponse updateSemester(UUID semesterId, UpdateSemesterRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        if (req.startDate() != null && req.endDate() != null && req.endDate().isBefore(req.startDate())) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_DATE_RANGE",
                    "Semester end date cannot be before start date");
        }
        SemesterEntity entity = semesterRepository.findByIdAndCollegeId(semesterId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with ID: " + semesterId));

        entity.update(req.semesterNumber(), req.label(), req.startDate(), req.endDate(), req.current());
        return toResponse(semesterRepository.save(entity));
    }

    public void deleteSemester(UUID semesterId) {
        UUID collegeId = TenantContext.requireCollegeId();
        SemesterEntity entity = semesterRepository.findByIdAndCollegeId(semesterId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with ID: " + semesterId));
        semesterRepository.delete(entity);
    }

    private SemesterResponse toResponse(SemesterEntity e) {
        return new SemesterResponse(
                e.getId(),
                e.getCollegeId(),
                e.getBatchId(),
                e.getSemesterNumber(),
                e.getLabel(),
                e.getStartDate(),
                e.getEndDate(),
                e.isCurrent(),
                e.getCreatedAt());
    }
}
