package com.collegeerp.academics.service;

import com.collegeerp.academics.domain.BatchEntity;
import com.collegeerp.academics.dto.AcademicDtos.BatchResponse;
import com.collegeerp.academics.dto.AcademicDtos.CreateBatchRequest;
import com.collegeerp.academics.dto.AcademicDtos.UpdateBatchRequest;
import com.collegeerp.academics.repository.BatchRepository;
import com.collegeerp.academics.repository.ProgramRepository;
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
public class BatchService {

    private final BatchRepository batchRepository;
    private final ProgramRepository programRepository;

    public BatchService(BatchRepository batchRepository, ProgramRepository programRepository) {
        this.batchRepository = batchRepository;
        this.programRepository = programRepository;
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> listBatches() {
        UUID collegeId = TenantContext.requireCollegeId();
        return batchRepository.findAllByCollegeIdOrderByStartYearDescNameAsc(collegeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BatchResponse getBatch(UUID batchId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return batchRepository.findByIdAndCollegeId(batchId, collegeId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found with ID: " + batchId));
    }

    public BatchResponse createBatch(CreateBatchRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        if (req.endYear() < req.startYear()) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_YEAR_RANGE",
                    "Batch end year cannot be before start year");
        }
        if (!programRepository.findByIdAndCollegeId(req.programId(), collegeId).isPresent()) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PROGRAM",
                    "Referenced Program ID does not belong to this college");
        }

        BatchEntity entity = new BatchEntity(
                collegeId,
                req.programId(),
                req.name(),
                req.startYear(),
                req.endYear(),
                req.currentSemester());
        return toResponse(batchRepository.save(entity));
    }

    public BatchResponse updateBatch(UUID batchId, UpdateBatchRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        if (req.endYear() < req.startYear()) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_YEAR_RANGE",
                    "Batch end year cannot be before start year");
        }
        BatchEntity entity = batchRepository.findByIdAndCollegeId(batchId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found with ID: " + batchId));

        if (!programRepository.findByIdAndCollegeId(req.programId(), collegeId).isPresent()) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PROGRAM",
                    "Referenced Program ID does not belong to this college");
        }

        entity.update(req.programId(), req.name(), req.startYear(), req.endYear(), req.currentSemester(), req.active());
        return toResponse(batchRepository.save(entity));
    }

    public void deleteBatch(UUID batchId) {
        UUID collegeId = TenantContext.requireCollegeId();
        BatchEntity entity = batchRepository.findByIdAndCollegeId(batchId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found with ID: " + batchId));
        batchRepository.delete(entity);
    }

    private BatchResponse toResponse(BatchEntity e) {
        return new BatchResponse(
                e.getId(),
                e.getCollegeId(),
                e.getProgramId(),
                e.getName(),
                e.getStartYear(),
                e.getEndYear(),
                e.getCurrentSemester(),
                e.isActive(),
                e.getCreatedAt());
    }
}
