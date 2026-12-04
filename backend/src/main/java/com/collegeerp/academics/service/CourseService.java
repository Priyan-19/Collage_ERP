package com.collegeerp.academics.service;

import com.collegeerp.academics.domain.CourseEntity;
import com.collegeerp.academics.domain.StudentElectiveEntity;
import com.collegeerp.academics.dto.CourseDtos.AllocateElectiveRequest;
import com.collegeerp.academics.dto.CourseDtos.CourseResponse;
import com.collegeerp.academics.dto.CourseDtos.CreateCourseRequest;
import com.collegeerp.academics.dto.CourseDtos.ElectiveAllocationResponse;
import com.collegeerp.academics.dto.CourseDtos.UpdateCourseRequest;
import com.collegeerp.academics.repository.CourseRepository;
import com.collegeerp.academics.repository.DepartmentRepository;
import com.collegeerp.academics.repository.SemesterRepository;
import com.collegeerp.academics.repository.StudentElectiveRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final DepartmentRepository departmentRepository;
    private final SemesterRepository semesterRepository;
    private final StudentElectiveRepository studentElectiveRepository;

    public CourseService(
            CourseRepository courseRepository,
            DepartmentRepository departmentRepository,
            SemesterRepository semesterRepository,
            StudentElectiveRepository studentElectiveRepository) {
        this.courseRepository = courseRepository;
        this.departmentRepository = departmentRepository;
        this.semesterRepository = semesterRepository;
        this.studentElectiveRepository = studentElectiveRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> listCourses(UUID departmentId, Integer semesterNumber) {
        UUID collegeId = TenantContext.requireCollegeId();
        List<CourseEntity> courses;

        if (departmentId != null && semesterNumber != null) {
            courses = courseRepository.findAllByCollegeIdAndDepartmentIdAndSemesterNumberOrderByCourseCodeAsc(
                    collegeId, departmentId, semesterNumber);
        } else if (departmentId != null) {
            courses = courseRepository.findAllByCollegeIdAndDepartmentIdOrderBySemesterNumberAscCourseCodeAsc(
                    collegeId, departmentId);
        } else {
            courses = courseRepository.findAllByCollegeIdOrderBySemesterNumberAscCourseCodeAsc(collegeId);
        }

        return courses.stream().map(this::toResponse).toList();
    }

    @Transactional
    public CourseResponse createCourse(CreateCourseRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();

        departmentRepository.findByIdAndCollegeId(request.departmentId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        if (courseRepository.existsByCollegeIdAndDepartmentIdAndSemesterNumberAndCourseCodeIgnoreCase(
                collegeId, request.departmentId(), request.semesterNumber(), request.courseCode().trim())) {
            throw new BusinessRuleException(
                    HttpStatus.CONFLICT,
                    "COURSE_ALREADY_EXISTS",
                    "Course code " + request.courseCode().toUpperCase()
                            + " already exists for this department and semester.");
        }

        CourseEntity entity = new CourseEntity(
                collegeId,
                request.departmentId(),
                request.semesterNumber(),
                request.courseCode(),
                request.courseName(),
                request.credits(),
                request.courseType());

        return toResponse(courseRepository.save(entity));
    }

    @Transactional
    public CourseResponse updateCourse(UUID id, UpdateCourseRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();

        CourseEntity entity = courseRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        departmentRepository.findByIdAndCollegeId(request.departmentId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        entity.update(
                request.departmentId(),
                request.semesterNumber(),
                request.courseCode(),
                request.courseName(),
                request.credits(),
                request.courseType());

        return toResponse(courseRepository.save(entity));
    }

    @Transactional
    public void deleteCourse(UUID id) {
        UUID collegeId = TenantContext.requireCollegeId();
        CourseEntity entity = courseRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));
        courseRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public ElectiveAllocationResponse getElectiveAllocations(UUID courseId, UUID semesterId) {
        UUID collegeId = TenantContext.requireCollegeId();
        courseRepository.findByIdAndCollegeId(courseId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        List<UUID> studentIds = studentElectiveRepository
                .findAllByCollegeIdAndCourseIdAndSemesterId(collegeId, courseId, semesterId)
                .stream()
                .map(StudentElectiveEntity::getStudentId)
                .toList();

        return new ElectiveAllocationResponse(courseId, semesterId, studentIds);
    }

    @Transactional
    public ElectiveAllocationResponse allocateElective(UUID courseId, AllocateElectiveRequest request) {
        UUID collegeId = TenantContext.requireCollegeId();

        CourseEntity course = courseRepository.findByIdAndCollegeId(courseId, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        if (!"ELECTIVE".equalsIgnoreCase(course.getCourseType())) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "NOT_AN_ELECTIVE",
                    "Only ELECTIVE courses can be allocated to individual students.");
        }

        semesterRepository.findByIdAndCollegeId(request.semesterId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));

        studentElectiveRepository.deleteAllByCollegeIdAndCourseIdAndSemesterId(
                collegeId, courseId, request.semesterId());

        List<StudentElectiveEntity> allocations = request.studentIds().stream()
                .distinct()
                .map(studentId -> new StudentElectiveEntity(collegeId, studentId, courseId, request.semesterId()))
                .toList();

        studentElectiveRepository.saveAll(allocations);

        return new ElectiveAllocationResponse(
                courseId,
                request.semesterId(),
                allocations.stream().map(StudentElectiveEntity::getStudentId).toList());
    }

    private CourseResponse toResponse(CourseEntity entity) {
        return new CourseResponse(
                entity.getId(),
                entity.getCollegeId(),
                entity.getDepartmentId(),
                entity.getSemesterNumber(),
                entity.getCourseCode(),
                entity.getCourseName(),
                entity.getCredits(),
                entity.getCourseType(),
                entity.getCreatedAt());
    }
}