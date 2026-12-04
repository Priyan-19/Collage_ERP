package com.collegeerp.tenant.repository;

import com.collegeerp.tenant.domain.CollegeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CollegeRepository extends JpaRepository<CollegeEntity, UUID> {

    List<CollegeEntity> findAllByOrderByCreatedAtDesc();
}
