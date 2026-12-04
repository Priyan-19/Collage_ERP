package com.collegeerp.attendance.repository;

import com.collegeerp.attendance.domain.AttendanceSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSessionEntity, UUID> {

    Optional<AttendanceSessionEntity> findByCollegeIdAndDepartmentIdAndBatchIdAndSemesterIdAndSectionAndCourseIdAndSessionDateAndPeriodNumber(
            UUID collegeId,
            UUID departmentId,
            UUID batchId,
            UUID semesterId,
            String section,
            UUID courseId,
            LocalDate sessionDate,
            int periodNumber);
}
