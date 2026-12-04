package com.collegeerp.circulars.repository;

import com.collegeerp.circulars.domain.CircularEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CircularRepository extends JpaRepository<CircularEntity, UUID> {
    List<CircularEntity> findAllByCollegeIdOrderByPinnedDescPublishedAtDesc(UUID collegeId);

    Optional<CircularEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}