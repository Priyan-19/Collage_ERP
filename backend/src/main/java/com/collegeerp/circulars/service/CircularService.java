package com.collegeerp.circulars.service;

import com.collegeerp.academics.repository.BatchRepository;
import com.collegeerp.academics.repository.DepartmentRepository;
import com.collegeerp.academics.repository.SemesterRepository;
import com.collegeerp.circulars.domain.CircularEntity;
import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.CircularResponse;
import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.CreateCircularRequest;
import com.collegeerp.circulars.repository.CircularRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CircularService {

    private final CircularRepository circularRepository;
    private final DepartmentRepository departmentRepository;
    private final BatchRepository batchRepository;
    private final SemesterRepository semesterRepository;

    public CircularService(
            CircularRepository circularRepository,
            DepartmentRepository departmentRepository,
            BatchRepository batchRepository,
            SemesterRepository semesterRepository) {
        this.circularRepository = circularRepository;
        this.departmentRepository = departmentRepository;
        this.batchRepository = batchRepository;
        this.semesterRepository = semesterRepository;
    }

    @Transactional(readOnly = true)
    public List<CircularResponse> listCirculars(String category, String targetAudience) {
        UUID collegeId = TenantContext.requireCollegeId();
        return circularRepository.findAllByCollegeIdOrderByPinnedDescPublishedAtDesc(collegeId).stream()
                .filter(c -> category == null || category.isBlank()
                        || category.equalsIgnoreCase(c.getCategory()))
                .filter(c -> targetAudience == null || targetAudience.isBlank()
                        || targetAudience.equalsIgnoreCase(c.getTargetAudience()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CircularResponse publishCircular(CreateCircularRequest request, UUID publisherUserId) {
        UUID collegeId = TenantContext.requireCollegeId();
        String audience = request.targetAudience().trim().toUpperCase();

        if ("DEPARTMENT".equals(audience)) {
            if (request.targetDepartmentId() == null) {
                throw new BusinessRuleException(
                        HttpStatus.BAD_REQUEST,
                        "DEPARTMENT_REQUIRED",
                        "Target department is required when audience is DEPARTMENT.");
            }
            departmentRepository.findByIdAndCollegeId(request.targetDepartmentId(), collegeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Target department not found."));
        } else if ("BATCH_SEM".equals(audience)) {
            if (request.targetBatchId() == null || request.targetSemesterId() == null) {
                throw new BusinessRuleException(
                        HttpStatus.BAD_REQUEST,
                        "BATCH_SEM_REQUIRED",
                        "Target batch and semester are required when audience is BATCH_SEM.");
            }
            batchRepository.findByIdAndCollegeId(request.targetBatchId(), collegeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Target batch not found."));
            semesterRepository.findByIdAndCollegeId(request.targetSemesterId(), collegeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Target semester not found."));
        }

        CircularEntity entity = new CircularEntity(
                collegeId,
                request.title(),
                request.content(),
                request.category(),
                audience,
                request.targetDepartmentId(),
                request.targetBatchId(),
                request.targetSemesterId(),
                request.attachmentKey(),
                publisherUserId,
                request.pinned());

        return toResponse(circularRepository.save(entity));
    }

    @Transactional
    public CircularResponse togglePin(UUID id) {
        UUID collegeId = TenantContext.requireCollegeId();
        CircularEntity entity = circularRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Circular not found."));
        entity.setPinned(!entity.isPinned());
        return toResponse(circularRepository.save(entity));
    }

    @Transactional
    public void deleteCircular(UUID id) {
        UUID collegeId = TenantContext.requireCollegeId();
        CircularEntity entity = circularRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Circular not found."));
        circularRepository.delete(entity);
    }

    private CircularResponse toResponse(CircularEntity c) {
        return new CircularResponse(
                c.getId(),
                c.getCollegeId(),
                c.getTitle(),
                c.getContent(),
                c.getCategory(),
                c.getTargetAudience(),
                c.getTargetDepartmentId(),
                c.getTargetBatchId(),
                c.getTargetSemesterId(),
                c.getAttachmentKey(),
                c.getPublishedByUserId(),
                c.isPinned(),
                c.getPublishedAt());
    }
}