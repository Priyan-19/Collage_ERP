package com.collegeerp.leave.repository;

import com.collegeerp.leave.domain.LeaveOdRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaveOdRequestRepository extends JpaRepository<LeaveOdRequestEntity, UUID> {
    List<LeaveOdRequestEntity> findAllByCollegeIdOrderByCreatedAtDesc(UUID collegeId);

    List<LeaveOdRequestEntity> findAllByCollegeIdAndStudentIdOrderByCreatedAtDesc(UUID collegeId, UUID studentId);

    Optional<LeaveOdRequestEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}