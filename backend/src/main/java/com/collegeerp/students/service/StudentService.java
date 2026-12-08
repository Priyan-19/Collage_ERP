package com.collegeerp.students.service;

import com.collegeerp.academics.repository.BatchRepository;
import com.collegeerp.academics.repository.DepartmentRepository;
import com.collegeerp.academics.repository.SemesterRepository;
import com.collegeerp.auth.domain.UserEntity;
import com.collegeerp.auth.domain.UserRole;
import com.collegeerp.auth.repository.UserRepository;
import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.security.UserPrincipal;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.students.domain.StudentEntity;
import com.collegeerp.students.dto.StudentDtos.CreateStudentRequest;
import com.collegeerp.students.dto.StudentDtos.StudentResponse;
import com.collegeerp.students.dto.StudentDtos.UpdateStudentRequest;
import com.collegeerp.students.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StudentService {

        private final StudentRepository studentRepository;
        private final DepartmentRepository departmentRepository;
        private final BatchRepository batchRepository;
        private final SemesterRepository semesterRepository;
        private final UserRepository userRepository;
        private final JdbcTemplate jdbcTemplate;

        public StudentService(
                        StudentRepository studentRepository,
                        DepartmentRepository departmentRepository,
                        BatchRepository batchRepository,
                        SemesterRepository semesterRepository,
                        UserRepository userRepository,
                        JdbcTemplate jdbcTemplate) {
                this.studentRepository = studentRepository;
                this.departmentRepository = departmentRepository;
                this.batchRepository = batchRepository;
                this.semesterRepository = semesterRepository;
                this.userRepository = userRepository;
                this.jdbcTemplate = jdbcTemplate;
        }

        @Transactional(readOnly = true)
        public List<StudentResponse> listStudents(
                        UUID departmentId,
                        UUID batchId,
                        UUID semesterId,
                        String accessStatus,
                        String search,
                        UserPrincipal principal) {
                UUID collegeId = TenantContext.requireCollegeId();

                UUID scopedDepartmentId = departmentId;
                UUID scopedMentorUserId = null;

                if (principal != null && (principal.role() == UserRole.HOD || principal.role() == UserRole.FACULTY)) {
                        UUID userDeptId = resolveUserDepartmentId(collegeId, principal);
                        if (departmentId != null && !departmentId.equals(userDeptId)) {
                                throw new AccessDeniedException("You cannot view students from another department.");
                        }
                        scopedDepartmentId = userDeptId;
                        if (principal.role() == UserRole.FACULTY) {
                                scopedMentorUserId = principal.userId();
                        }
                }

                final UUID effectiveDepartmentId = scopedDepartmentId;
                final UUID effectiveMentorUserId = scopedMentorUserId;

                // Fetch primary parent phones in one query to avoid N+1
                Map<UUID, String> parentPhoneByStudent = new HashMap<>();
                jdbcTemplate.query(
                                """
                                                SELECT spm.student_id, p.primary_phone
                                                FROM student_parent_map spm
                                                JOIN parents p ON p.user_id = spm.parent_user_id
                                                WHERE spm.college_id = ?
                                                ORDER BY spm.is_primary DESC
                                                """,
                                rs -> {
                                        UUID sid = UUID.fromString(rs.getString("student_id"));
                                        parentPhoneByStudent.putIfAbsent(sid, rs.getString("primary_phone"));
                                },
                                collegeId);

                String q = search != null ? search.trim().toLowerCase() : "";

                return studentRepository.findAllByCollegeIdOrderByRegNoAsc(collegeId).stream()
                                .filter(s -> effectiveDepartmentId == null || effectiveDepartmentId.equals(s.getDepartmentId()))
                                .filter(s -> effectiveMentorUserId == null || effectiveMentorUserId.equals(s.getMentorUserId()))
                                .filter(s -> batchId == null || batchId.equals(s.getBatchId()))
                                .filter(s -> semesterId == null || semesterId.equals(s.getCurrentSemesterId()))
                                .filter(s -> accessStatus == null || accessStatus.isBlank()
                                                || accessStatus.equalsIgnoreCase(s.getAccessStatus()))
                                .filter(s -> {
                                        if (q.isEmpty())
                                                return true;
                                        String phone = parentPhoneByStudent.getOrDefault(s.getId(), "");
                                        return s.getRegNo().toLowerCase().contains(q)
                                                        || (s.getRollNo() != null
                                                                        && s.getRollNo().toLowerCase().contains(q))
                                                        || s.getFullName().toLowerCase().contains(q)
                                                        || phone.toLowerCase().contains(q);
                                })
                                .map(s -> toResponse(s, parentPhoneByStudent.get(s.getId())))
                                .toList();
        }

        @Transactional
        public StudentResponse createStudent(CreateStudentRequest request) {
                UUID collegeId = TenantContext.requireCollegeId();

                if (studentRepository.existsByCollegeIdAndRegNoIgnoreCase(collegeId, request.regNo().trim())) {
                        throw new BusinessRuleException(
                                        HttpStatus.CONFLICT,
                                        "REG_NO_EXISTS",
                                        "A student with registration number " + request.regNo().toUpperCase()
                                                        + " already exists.");
                }

                validateHierarchy(collegeId, request.departmentId(), request.batchId(), request.currentSemesterId());

                StudentEntity student = new StudentEntity(
                                collegeId,
                                request.regNo(),
                                request.rollNo(),
                                request.fullName(),
                                request.departmentId(),
                                request.batchId(),
                                request.currentSemesterId(),
                                request.section(),
                                request.mentorUserId());

                student.updateExtendedProfile(
                                request.bloodGroup(),
                                request.schoolingDetails(),
                                request.previousSemDetails(),
                                request.extracurricularActivities(),
                                request.dateOfBirth(),
                                request.gender(),
                                request.studentPhone(),
                                request.studentEmail(),
                                request.address(),
                                request.emergencyContact());

                StudentEntity saved = studentRepository.saveAndFlush(student);

                String normalizedPhone = normalizePhone(request.parentPhone());
                if (normalizedPhone != null) {
                        linkParent(
                                        collegeId,
                                        saved.getId(),
                                        normalizedPhone,
                                        request.parentName(),
                                        request.parentEmail(),
                                        request.relationship());
                }

                return toResponse(saved, normalizedPhone);
        }

        @Transactional
        public StudentResponse updateStudent(UUID id, UpdateStudentRequest request) {
                UUID collegeId = TenantContext.requireCollegeId();

                StudentEntity student = studentRepository.findByIdAndCollegeId(id, collegeId)
                                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

                if (studentRepository.existsByCollegeIdAndRegNoIgnoreCaseAndIdNot(collegeId, request.regNo().trim(),
                                id)) {
                        throw new BusinessRuleException(
                                        HttpStatus.CONFLICT,
                                        "REG_NO_EXISTS",
                                        "Another student with registration number " + request.regNo().toUpperCase()
                                                        + " already exists.");
                }

                validateHierarchy(collegeId, request.departmentId(), request.batchId(), request.currentSemesterId());

                student.update(
                                request.regNo(),
                                request.rollNo(),
                                request.fullName(),
                                request.departmentId(),
                                request.batchId(),
                                request.currentSemesterId(),
                                request.section(),
                                request.mentorUserId(),
                                request.accessStatus(),
                                request.restrictionReason());
                student.updateExtendedProfile(
                                request.bloodGroup(),
                                request.schoolingDetails(),
                                request.previousSemDetails(),
                                request.extracurricularActivities(),
                                request.dateOfBirth(),
                                request.gender(),
                                request.studentPhone(),
                                request.studentEmail(),
                                request.address(),
                                request.emergencyContact());

                StudentEntity saved = studentRepository.save(student);
                return toResponse(saved, null);
        }

        @Transactional
        public void deleteStudent(UUID id) {
                UUID collegeId = TenantContext.requireCollegeId();
                StudentEntity student = studentRepository.findByIdAndCollegeId(id, collegeId)
                                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
                studentRepository.delete(student);
        }

        private UUID resolveUserDepartmentId(UUID collegeId, UserPrincipal principal) {
                UserEntity user = userRepository.findByIdAndCollegeId(principal.userId(), collegeId)
                                .orElseThrow(() -> new AccessDeniedException("User account not found."));
                if (user.getDepartmentId() != null) {
                        return user.getDepartmentId();
                }
                if (principal.role() == UserRole.HOD) {
                        return departmentRepository.findAllByCollegeIdAndHodUserId(collegeId, principal.userId())
                                        .stream()
                                        .findFirst()
                                        .map(d -> d.getId())
                                        .orElseThrow(() -> new AccessDeniedException("HOD is not assigned to a department."));
                }
                throw new AccessDeniedException("User is not assigned to a department.");
        }

        private void validateHierarchy(UUID collegeId, UUID departmentId, UUID batchId, UUID semesterId) {
                departmentRepository.findByIdAndCollegeId(departmentId, collegeId)
                                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
                batchRepository.findByIdAndCollegeId(batchId, collegeId)
                                .orElseThrow(() -> new ResourceNotFoundException("Batch not found."));
                semesterRepository.findByIdAndCollegeId(semesterId, collegeId)
                                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        }

        private void linkParent(
                        UUID collegeId,
                        UUID studentId,
                        String phone,
                        String parentName,
                        String parentEmail,
                        String relationship) {
                UUID parentUserId = userRepository
                                .findByCollegeIdAndPhoneAndRoleAndIsActiveTrue(collegeId, phone, UserRole.PARENT)
                                .map(UserEntity::getId)
                                .orElseGet(() -> {
                                        String name = (parentName != null && !parentName.isBlank())
                                                        ? parentName.trim()
                                                        : "Parent (" + phone + ")";
                                        UserEntity created = userRepository.saveAndFlush(UserEntity.createStaff(
                                                        collegeId,
                                                        UserRole.PARENT,
                                                        name,
                                                        parentEmail,
                                                        phone,
                                                        null,
                                                        null));
                                        jdbcTemplate.update(
                                                        "INSERT INTO parents (user_id, college_id, primary_phone) VALUES (?, ?, ?) ON CONFLICT DO NOTHING",
                                                        created.getId(), collegeId, phone);
                                        return created.getId();
                                });

                String rel = (relationship != null && !relationship.isBlank()) ? relationship.toUpperCase()
                                : "GUARDIAN";
                jdbcTemplate.update(
                                """
                                                INSERT INTO student_parent_map (college_id, parent_user_id, student_id, relationship, is_primary)
                                                VALUES (?, ?, ?, ?, true)
                                                ON CONFLICT (parent_user_id, student_id) DO NOTHING
                                                """,
                                collegeId, parentUserId, studentId, rel);
        }

        private String normalizePhone(String phone) {
                if (phone == null || phone.isBlank())
                        return null;
                return phone.replaceAll("[\\s-]", "").trim();
        }

        private StudentResponse toResponse(StudentEntity s, String parentPhone) {
                return new StudentResponse(
                                s.getId(),
                                s.getCollegeId(),
                                s.getRegNo(),
                                s.getRollNo(),
                                s.getFullName(),
                                s.getDepartmentId(),
                                s.getBatchId(),
                                s.getCurrentSemesterId(),
                                s.getSection(),
                                s.getMentorUserId(),
                                s.getAccessStatus(),
                                s.getRestrictionReason(),
                                parentPhone,
                                s.getBloodGroup(),
                                s.getSchoolingDetails(),
                                s.getPreviousSemDetails(),
                                s.getExtracurricularActivities(),
                                s.getDateOfBirth(),
                                s.getGender(),
                                s.getStudentPhone(),
                                s.getStudentEmail(),
                                s.getAddress(),
                                s.getEmergencyContact(),
                                s.getCreatedAt());
        }
}