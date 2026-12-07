package com.collegeerp.campusdesk.repository;

import com.collegeerp.campusdesk.domain.LibraryLoanEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LibraryLoanRepository extends JpaRepository<LibraryLoanEntity, UUID> {
    List<LibraryLoanEntity> findAllByCollegeIdOrderByCreatedAtDesc(UUID collegeId);
    List<LibraryLoanEntity> findAllByCollegeIdAndStudentIdOrderByCreatedAtDesc(UUID collegeId, UUID studentId);
    Optional<LibraryLoanEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}
