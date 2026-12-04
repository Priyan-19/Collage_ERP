package com.collegeerp.academics.repository;

import com.collegeerp.academics.domain.BatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BatchRepository extends JpaRepository<BatchEntity, UUID> {
    List<BatchEntity> findAllByCollegeIdOrderByStartYearDescNameAsc(UUID collegeId);

    Optional<BatchEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}