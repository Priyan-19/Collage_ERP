package com.collegeerp.academics.repository;

import com.collegeerp.academics.domain.DepartmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DepartmentRepository extends JpaRepository<DepartmentEntity, UUID> {
    List<DepartmentEntity> findAllByCollegeIdOrderByCodeAsc(UUID collegeId);

    Optional<DepartmentEntity> findByIdAndCollegeId(UUID id, UUID collegeId);

    List<DepartmentEntity> findAllByCollegeIdAndHodUserId(UUID collegeId, UUID hodUserId);
}