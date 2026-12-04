package com.collegeerp.fees.repository;

import com.collegeerp.fees.domain.ScholarshipEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScholarshipRepository extends JpaRepository<ScholarshipEntity, UUID> {
    List<ScholarshipEntity> findAllByCollegeIdOrderByCreatedAtDesc(UUID collegeId);

    List<ScholarshipEntity> findAllByCollegeIdAndSemesterId(UUID collegeId, UUID semesterId);

    Optional<ScholarshipEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}