package com.collegeerp.students.repository;

import com.collegeerp.students.domain.StudentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentRepository extends JpaRepository<StudentEntity, UUID> {
    List<StudentEntity> findAllByCollegeIdOrderByRegNoAsc(UUID collegeId);

    Optional<StudentEntity> findByIdAndCollegeId(UUID id, UUID collegeId);

    boolean existsByCollegeIdAndRegNoIgnoreCase(UUID collegeId, String regNo);

    boolean existsByCollegeIdAndRegNoIgnoreCaseAndIdNot(UUID collegeId, String regNo, UUID id);

    Optional<StudentEntity> findByCollegeIdAndRegNoIgnoreCase(UUID collegeId, String regNo);
}