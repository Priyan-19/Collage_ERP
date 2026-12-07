package com.collegeerp.exams.repository;

import com.collegeerp.exams.domain.ExamMarkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamMarkRepository extends JpaRepository<ExamMarkEntity, UUID> {
    List<ExamMarkEntity> findByCollegeIdAndExamSessionId(UUID collegeId, UUID examSessionId);
    Optional<ExamMarkEntity> findByCollegeIdAndExamSessionIdAndStudentId(UUID collegeId, UUID examSessionId, UUID studentId);
    List<ExamMarkEntity> findByCollegeIdAndStudentId(UUID collegeId, UUID studentId);
}