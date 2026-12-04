package com.collegeerp.academics.repository;

import com.collegeerp.academics.domain.CourseEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<CourseEntity, UUID> {
    List<CourseEntity> findAllByCollegeIdOrderBySemesterNumberAscCourseCodeAsc(UUID collegeId);

    List<CourseEntity> findAllByCollegeIdAndDepartmentIdOrderBySemesterNumberAscCourseCodeAsc(
            UUID collegeId,
            UUID departmentId);

    List<CourseEntity> findAllByCollegeIdAndDepartmentIdAndSemesterNumberOrderByCourseCodeAsc(
            UUID collegeId,
            UUID departmentId,
            int semesterNumber);

    Optional<CourseEntity> findByIdAndCollegeId(UUID id, UUID collegeId);

    boolean existsByCollegeIdAndDepartmentIdAndSemesterNumberAndCourseCodeIgnoreCase(
            UUID collegeId,
            UUID departmentId,
            int semesterNumber,
            String courseCode);
}