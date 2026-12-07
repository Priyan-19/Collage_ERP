package com.collegeerp.exams.repository;

import com.collegeerp.exams.domain.ExamSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ExamSessionRepository extends JpaRepository<ExamSessionEntity, UUID> {
    List<ExamSessionEntity> findByCollegeIdAndSemesterIdOrderByCreatedAtDesc(UUID collegeId, UUID semesterId);
    List<ExamSessionEntity> findByCollegeIdAndSemesterIdAndStatus(UUID collegeId, UUID semesterId, String status);
}