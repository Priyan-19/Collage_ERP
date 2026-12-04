package com.collegeerp.academics.repository;

import com.collegeerp.academics.domain.StudentElectiveEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StudentElectiveRepository extends JpaRepository<StudentElectiveEntity, UUID> {
    List<StudentElectiveEntity> findAllByCollegeIdAndCourseIdAndSemesterId(
            UUID collegeId,
            UUID courseId,
            UUID semesterId);

    void deleteAllByCollegeIdAndCourseIdAndSemesterId(
            UUID collegeId,
            UUID courseId,
            UUID semesterId);
}