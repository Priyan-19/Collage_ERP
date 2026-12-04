package com.collegeerp.fees.repository;

import com.collegeerp.fees.domain.StudentFeeInvoiceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentFeeInvoiceRepository extends JpaRepository<StudentFeeInvoiceEntity, UUID> {
    List<StudentFeeInvoiceEntity> findAllByCollegeIdOrderByCreatedAtDesc(UUID collegeId);

    Optional<StudentFeeInvoiceEntity> findByCollegeIdAndStudentIdAndSemesterId(
            UUID collegeId, UUID studentId, UUID semesterId);

    Optional<StudentFeeInvoiceEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}