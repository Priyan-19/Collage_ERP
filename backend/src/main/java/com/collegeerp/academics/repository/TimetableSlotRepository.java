package com.collegeerp.academics.repository;

import com.collegeerp.academics.domain.TimetableSlotEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TimetableSlotRepository extends JpaRepository<TimetableSlotEntity, UUID> {

    List<TimetableSlotEntity> findAllByCollegeIdAndDepartmentIdAndBatchIdAndSemesterIdAndSectionOrderByPeriodNumberAsc(
            UUID collegeId,
            UUID departmentId,
            UUID batchId,
            UUID semesterId,
            String section);

    Optional<TimetableSlotEntity> findByCollegeIdAndDepartmentIdAndBatchIdAndSemesterIdAndSectionAndDayOfWeekAndPeriodNumber(
            UUID collegeId,
            UUID departmentId,
            UUID batchId,
            UUID semesterId,
            String section,
            String dayOfWeek,
            int periodNumber);

    List<TimetableSlotEntity> findAllByCollegeIdAndFacultyUserIdAndDayOfWeekAndPeriodNumber(
            UUID collegeId,
            UUID facultyUserId,
            String dayOfWeek,
            int periodNumber);

    Optional<TimetableSlotEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}