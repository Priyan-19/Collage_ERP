package com.collegeerp.academics.repository;

import com.collegeerp.academics.domain.AcademicCalendarEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicCalendarEventRepository extends JpaRepository<AcademicCalendarEventEntity, UUID> {
    List<AcademicCalendarEventEntity> findAllByCollegeIdOrderByStartDateAsc(UUID collegeId);

    Optional<AcademicCalendarEventEntity> findByIdAndCollegeId(UUID id, UUID collegeId);
}