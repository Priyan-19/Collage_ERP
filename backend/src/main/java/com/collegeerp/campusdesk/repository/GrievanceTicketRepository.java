package com.collegeerp.campusdesk.repository;

import com.collegeerp.campusdesk.domain.GrievanceTicketEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GrievanceTicketRepository extends JpaRepository<GrievanceTicketEntity, UUID> {
    List<GrievanceTicketEntity> findAllByCollegeIdOrderByCreatedAtDesc(UUID collegeId);
    List<GrievanceTicketEntity> findAllByCollegeIdAndRaisedByUserIdOrderByCreatedAtDesc(UUID collegeId, UUID raisedByUserId);
    Optional<GrievanceTicketEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}
