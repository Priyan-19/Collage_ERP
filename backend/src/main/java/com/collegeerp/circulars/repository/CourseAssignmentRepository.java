package com.collegeerp.circulars.repository;

import com.collegeerp.circulars.domain.CourseAssignmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseAssignmentRepository extends JpaRepository<CourseAssignmentEntity, UUID> {
    List<CourseAssignmentEntity> findAllByCollegeIdOrderByCreatedAtDesc(UUID collegeId);

    Optional<CourseAssignmentEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}