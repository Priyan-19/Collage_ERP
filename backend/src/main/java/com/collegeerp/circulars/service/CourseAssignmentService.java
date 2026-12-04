package com.collegeerp.circulars.service;

import com.collegeerp.academics.repository.CourseRepository;
import com.collegeerp.academics.repository.SemesterRepository;
import com.collegeerp.circulars.domain.CourseAssignmentEntity;
import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.AssignmentResponse;
import com.collegeerp.circulars.dto.CircularAndAssignmentDtos.CreateAssignmentRequest;
import com.collegeerp.circulars.repository.CourseAssignmentRepository;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CourseAssignmentService {

    private final CourseAssignmentRepository assignmentRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;

    public CourseAssignmentService(
            CourseAssignmentRepository assignmentRepository,
            CourseRepository courseRepository,
            SemesterRepository semesterRepository) {
        this.assignmentRepository = assignmentRepository;
        this.courseRepository = courseRepository;
        this.semesterRepository = semesterRepository;
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> listAssignments(UUID courseId, UUID semesterId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return assignmentRepository.findAllByCollegeIdOrderByCreatedAtDesc(collegeId).stream()
                .filter(a -> courseId == null || courseId.equals(a.getCourseId()))
                .filter(a -> semesterId == null || semesterId.equals(a.getSemesterId()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AssignmentResponse createAssignment(CreateAssignmentRequest request, UUID facultyUserId) {
        UUID collegeId = TenantContext.requireCollegeId();

        courseRepository.findByIdAndCollegeId(request.courseId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));
        semesterRepository.findByIdAndCollegeId(request.semesterId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));

        CourseAssignmentEntity entity = new CourseAssignmentEntity(
                collegeId,
                request.courseId(),
                request.semesterId(),
                facultyUserId,
                request.title(),
                request.description(),
                request.dueDate(),
                request.maxMarks(),
                request.attachmentKey());

        return toResponse(assignmentRepository.save(entity));
    }

    @Transactional
    public void deleteAssignment(UUID id) {
        UUID collegeId = TenantContext.requireCollegeId();
        CourseAssignmentEntity entity = assignmentRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found."));
        assignmentRepository.delete(entity);
    }

    private AssignmentResponse toResponse(CourseAssignmentEntity a) {
        return new AssignmentResponse(
                a.getId(),
                a.getCollegeId(),
                a.getCourseId(),
                a.getSemesterId(),
                a.getFacultyUserId(),
                a.getTitle(),
                a.getDescription(),
                a.getDueDate(),
                a.getMaxMarks(),
                a.getAttachmentKey(),
                a.getCreatedAt());
    }
}