package com.collegeerp.academics.repository;

import com.collegeerp.academics.domain.ProgramEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProgramRepository extends JpaRepository<ProgramEntity, UUID> {
    List<ProgramEntity> findAllByCollegeIdOrderByCodeAsc(UUID collegeId);

    Optional<ProgramEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}
