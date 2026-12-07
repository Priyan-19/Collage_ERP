package com.collegeerp.academics.service;

import com.collegeerp.academics.domain.TimetableSlotEntity;
import com.collegeerp.academics.dto.TimetableAndCalendarDtos.TimetableSlotResponse;
import com.collegeerp.academics.dto.TimetableAndCalendarDtos.UpsertTimetableSlotRequest;
import com.collegeerp.academics.repository.BatchRepository;
import com.collegeerp.academics.repository.CourseRepository;
import com.collegeerp.academics.repository.DepartmentRepository;
import com.collegeerp.academics.repository.SemesterRepository;
import com.collegeerp.academics.repository.TimetableSlotRepository;
import com.collegeerp.auth.domain.UserEntity;
import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.auth.repository.UserRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TimetableService {

    private final TimetableSlotRepository timetableSlotRepository;
    private final DepartmentRepository departmentRepository;
    private final BatchRepository batchRepository;
    private final SemesterRepository semesterRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public TimetableService(
            TimetableSlotRepository timetableSlotRepository,
            DepartmentRepository departmentRepository,
            BatchRepository batchRepository,
            SemesterRepository semesterRepository,
            CourseRepository courseRepository,
            UserRepository userRepository) {
        this.timetableSlotRepository = timetableSlotRepository;
        this.departmentRepository = departmentRepository;
        this.batchRepository = batchRepository;
        this.semesterRepository = semesterRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<TimetableSlotResponse> getGrid(
            UUID departmentId,
            UUID batchId,
            UUID semesterId,
            String section,
            UserPrincipal principal) {
        UUID collegeId = TenantContext.requireCollegeId();
        enforceDepartmentAccess(collegeId, departmentId, principal);
        String sec = (section == null || section.isBlank()) ? "A" : section.trim().toUpperCase();
        return timetableSlotRepository
                .findAllByCollegeIdAndDepartmentIdAndBatchIdAndSemesterIdAndSectionOrderByPeriodNumberAsc(
                        collegeId, departmentId, batchId, semesterId, sec)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TimetableSlotResponse upsertSlot(UpsertTimetableSlotRequest request, UserPrincipal principal) {
        UUID collegeId = TenantContext.requireCollegeId();
        enforceDepartmentAccess(collegeId, request.departmentId(), principal);
        String sec = request.section().trim().toUpperCase();
        String day = request.dayOfWeek().trim().toUpperCase();

        departmentRepository.findByIdAndCollegeId(request.departmentId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        batchRepository.findByIdAndCollegeId(request.batchId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found."));
        semesterRepository.findByIdAndCollegeId(request.semesterId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        courseRepository.findByIdAndCollegeId(request.courseId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        if (request.facultyUserId() != null) {
            userRepository.findByIdAndCollegeId(request.facultyUserId(), collegeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Faculty user not found."));
        }

        TimetableSlotEntity existingSlot = timetableSlotRepository
                .findByCollegeIdAndDepartmentIdAndBatchIdAndSemesterIdAndSectionAndDayOfWeekAndPeriodNumber(
                        collegeId, request.departmentId(), request.batchId(), request.semesterId(),
                        sec, day, request.periodNumber())
                .orElse(null);

        // Faculty double-booking conflict check
        if (request.facultyUserId() != null) {
            List<TimetableSlotEntity> conflicts = timetableSlotRepository
                    .findAllByCollegeIdAndFacultyUserIdAndDayOfWeekAndPeriodNumber(
                            collegeId, request.facultyUserId(), day, request.periodNumber());
            for (TimetableSlotEntity conflict : conflicts) {
                if (existingSlot == null || !conflict.getId().equals(existingSlot.getId())) {
                    throw new BusinessRuleException(
                            HttpStatus.CONFLICT,
                            "FACULTY_TIME_CONFLICT",
                            "Selected faculty member is already assigned to another class on "
                                    + day + " Period " + request.periodNumber() + ".");
                }
            }
        }

        if (existingSlot != null) {
            existingSlot.updateSlot(request.courseId(), request.facultyUserId(), request.roomCode());
            return toResponse(timetableSlotRepository.save(existingSlot));
        }

        TimetableSlotEntity newSlot = new TimetableSlotEntity(
                collegeId,
                request.departmentId(),
                request.batchId(),
                request.semesterId(),
                sec,
                day,
                request.periodNumber(),
                request.courseId(),
                request.facultyUserId(),
                request.roomCode());
        return toResponse(timetableSlotRepository.save(newSlot));
    }

    @Transactional
    public void deleteSlot(UUID id, UserPrincipal principal) {
        UUID collegeId = TenantContext.requireCollegeId();
        TimetableSlotEntity slot = timetableSlotRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable slot not found."));
        enforceDepartmentAccess(collegeId, slot.getDepartmentId(), principal);
        timetableSlotRepository.delete(slot);
    }

    private void enforceDepartmentAccess(UUID collegeId, UUID departmentId, UserPrincipal principal) {
        if (principal == null || principal.role() == UserRole.COLLEGE_ADMIN) {
            return;
        }
        if (principal.role() == UserRole.HOD || principal.role() == UserRole.FACULTY) {
            UserEntity user = userRepository.findByIdAndCollegeId(principal.userId(), collegeId)
                    .orElseThrow(() -> new AccessDeniedException("User account not found."));
            UUID userDeptId = user.getDepartmentId();
            if (userDeptId == null && principal.role() == UserRole.HOD) {
                userDeptId = departmentRepository.findAllByCollegeIdAndHodUserId(collegeId, principal.userId())
                        .stream()
                        .findFirst()
                        .map(d -> d.getId())
                        .orElse(null);
            }
            if (userDeptId == null || !userDeptId.equals(departmentId)) {
                throw new AccessDeniedException("You can only view or edit timetables within your own department.");
            }
        } else {
            throw new AccessDeniedException("Role not authorized for timetable management.");
        }
    }

    private TimetableSlotResponse toResponse(TimetableSlotEntity s) {
        return new TimetableSlotResponse(
                s.getId(),
                s.getCollegeId(),
                s.getDepartmentId(),
                s.getBatchId(),
                s.getSemesterId(),
                s.getSection(),
                s.getDayOfWeek(),
                s.getPeriodNumber(),
                s.getCourseId(),
                s.getFacultyUserId(),
                s.getRoomCode());
    }
}