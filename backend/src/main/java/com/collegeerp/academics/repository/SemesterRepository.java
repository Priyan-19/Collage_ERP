package com.collegeerp.academics.repository;

import com.collegeerp.academics.domain.SemesterEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SemesterRepository extends JpaRepository<SemesterEntity, UUID> {
    List<SemesterEntity> findAllByCollegeIdAndBatchIdOrderBySemesterNumberAsc(UUID collegeId, UUID batchId);

    List<SemesterEntity> findAllByCollegeIdOrderBySemesterNumberAsc(UUID collegeId);

    Optional<SemesterEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}