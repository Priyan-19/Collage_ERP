package com.collegeerp.exams.repository;

import com.collegeerp.exams.domain.StudentCgpaSummaryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentCgpaSummaryRepository extends JpaRepository<StudentCgpaSummaryEntity, UUID> {
    Optional<StudentCgpaSummaryEntity> findByCollegeIdAndStudentIdAndSemesterId(UUID collegeId, UUID studentId, UUID semesterId);
    List<StudentCgpaSummaryEntity> findByCollegeIdAndStudentIdOrderByCalculatedAtAsc(UUID collegeId, UUID studentId);
}