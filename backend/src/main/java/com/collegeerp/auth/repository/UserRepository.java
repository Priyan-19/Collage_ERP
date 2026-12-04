package com.collegeerp.auth.repository;

import java.util.List;
import com.collegeerp.auth.domain.UserEntity;
import com.collegeerp.auth.domain.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

        Optional<UserEntity> findByCollegeIdAndPhoneAndRoleAndIsActiveTrue(
                        UUID collegeId,
                        String phone,
                        UserRole role);

        Optional<UserEntity> findByCollegeIdAndEmailIgnoreCaseAndIsActiveTrue(
                        UUID collegeId,
                        String email);

        Optional<UserEntity> findByIdAndCollegeIdAndIsActiveTrue(UUID id, UUID collegeId);

        List<UserEntity> findAllByCollegeIdOrderByCreatedAtDesc(UUID collegeId);

        List<UserEntity> findAllByCollegeIdAndDepartmentIdOrderByCreatedAtDesc(UUID collegeId, UUID departmentId);

        List<UserEntity> findAllByCollegeIdAndRoleOrderByCreatedAtDesc(UUID collegeId, UserRole role);

        Optional<UserEntity> findByIdAndCollegeId(UUID id, UUID collegeId);

        boolean existsByCollegeIdAndEmailIgnoreCase(UUID collegeId, String email);

        boolean existsByCollegeIdAndEmailIgnoreCaseAndIdNot(UUID collegeId, String email, UUID id);
}