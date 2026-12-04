package com.collegeerp.fees.repository;

import com.collegeerp.fees.domain.FeeStructureEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeStructureRepository extends JpaRepository<FeeStructureEntity, UUID> {
    List<FeeStructureEntity> findAllByCollegeIdOrderByFeeHeadAscTitleAsc(UUID collegeId);

    List<FeeStructureEntity> findAllByCollegeIdAndProgramIdAndBatchIdAndSemesterIdOrderByFeeHeadAsc(
            UUID collegeId, UUID programId, UUID batchId, UUID semesterId);

    Optional<FeeStructureEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}