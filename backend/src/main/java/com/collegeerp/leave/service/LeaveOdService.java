package com.collegeerp.leave.service;

import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.notifications.service.NotificationDispatchService;
import com.collegeerp.leave.domain.LeaveOdRequestEntity;
import com.collegeerp.leave.dto.LeaveOdDtos.CreateLeaveOdRequest;
import com.collegeerp.leave.dto.LeaveOdDtos.LeaveOdResponse;
import com.collegeerp.leave.dto.LeaveOdDtos.ReviewDecisionRequest;
import com.collegeerp.leave.repository.LeaveOdRequestRepository;
import com.collegeerp.students.domain.StudentEntity;
import com.collegeerp.students.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class LeaveOdService {

    private final LeaveOdRequestRepository leaveOdRepository;
    private final StudentRepository studentRepository;
    private final JdbcTemplate jdbcTemplate;
    private final NotificationDispatchService notificationService;

    public LeaveOdService(
            LeaveOdRequestRepository leaveOdRepository,
            StudentRepository studentRepository,
            JdbcTemplate jdbcTemplate,
            NotificationDispatchService notificationService) {
        this.leaveOdRepository = leaveOdRepository;
        this.studentRepository = studentRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<LeaveOdResponse> listForStaff(String approvalStage, String requestType) {
        UUID collegeId = TenantContext.requireCollegeId();
        Map<UUID, StudentMeta> studentMetaMap = loadStudentMetaMap(collegeId);

        return leaveOdRepository.findAllByCollegeIdOrderByCreatedAtDesc(collegeId).stream()
                .filter(r -> approvalStage == null || approvalStage.isBlank()
                        || approvalStage.equalsIgnoreCase(r.getApprovalStage()))
                .filter(r -> requestType == null || requestType.isBlank()
                        || requestType.equalsIgnoreCase(r.getRequestType()))
                .map(r -> toResponse(r, studentMetaMap.get(r.getStudentId()), 0))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveOdResponse> listForParent(UUID parentUserId, UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        verifyParentWardLink(collegeId, parentUserId, studentId);
        Map<UUID, StudentMeta> studentMetaMap = loadStudentMetaMap(collegeId);

        return leaveOdRepository.findAllByCollegeIdAndStudentIdOrderByCreatedAtDesc(collegeId, studentId).stream()
                .map(r -> toResponse(r, studentMetaMap.get(r.getStudentId()), 0))
                .toList();
    }

    @Transactional
    public LeaveOdResponse submitRequest(CreateLeaveOdRequest request, UUID requesterUserId, boolean isParent) {
        UUID collegeId = TenantContext.requireCollegeId();

        if (request.toDate().isBefore(request.fromDate())) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_DATE_RANGE",
                    "To date cannot be earlier than from date.");
        }

        StudentEntity student = studentRepository.findByIdAndCollegeId(request.studentId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        if (isParent) {
            verifyParentWardLink(collegeId, requesterUserId, student.getId());
        }

        LeaveOdRequestEntity entity = new LeaveOdRequestEntity(
                collegeId,
                student.getId(),
                requesterUserId,
                request.requestType(),
                request.fromDate(),
                request.toDate(),
                request.reason(),
                request.proofKey());

        LeaveOdRequestEntity saved = leaveOdRepository.save(entity);
        StudentMeta meta = loadStudentMetaMap(collegeId).get(student.getId());
        return toResponse(saved, meta, 0);
    }

    @Transactional
    public LeaveOdResponse mentorDecision(UUID id, ReviewDecisionRequest request, UUID reviewerId) {
        UUID collegeId = TenantContext.requireCollegeId();
        LeaveOdRequestEntity entity = leaveOdRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave/OD request not found."));

        if (!"PENDING_MENTOR".equals(entity.getApprovalStage())) {
            throw new BusinessRuleException(
                    HttpStatus.CONFLICT,
                    "INVALID_APPROVAL_STAGE",
                    "Request is currently in stage " + entity.getApprovalStage() + ", expected PENDING_MENTOR.");
        }

        boolean approved = "APPROVE".equalsIgnoreCase(request.decision());
        entity.applyMentorDecision(approved, reviewerId, request.remarks());
        LeaveOdRequestEntity saved = leaveOdRepository.save(entity);

        notificationService.notifyStudentParentsAsync(
                collegeId,
                saved.getStudentId(),
                "LEAVE_OD_STATUS",
                "Leave/OD Update: " + saved.getApprovalStage(),
                "Mentor " + (approved ? "approved (forwarded to HOD)" : "rejected")
                        + " the " + saved.getRequestType() + " request.");

        StudentMeta meta = loadStudentMetaMap(collegeId).get(saved.getStudentId());
        return toResponse(saved, meta, 0);
    }

    @Transactional
    public LeaveOdResponse hodDecision(UUID id, ReviewDecisionRequest request, UUID reviewerId) {
        UUID collegeId = TenantContext.requireCollegeId();
        LeaveOdRequestEntity entity = leaveOdRepository.findByIdAndCollegeId(id, collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave/OD request not found."));

        if (!"PENDING_HOD".equals(entity.getApprovalStage())) {
            throw new BusinessRuleException(
                    HttpStatus.CONFLICT,
                    "INVALID_APPROVAL_STAGE",
                    "Request is currently in stage " + entity.getApprovalStage() + ", expected PENDING_HOD.");
        }

        boolean approved = "APPROVE".equalsIgnoreCase(request.decision());
        entity.applyHodDecision(approved, reviewerId, request.remarks());
        LeaveOdRequestEntity saved = leaveOdRepository.save(entity);

        int syncedCount = 0;
        if (approved) {
            syncedCount = syncApprovedLeaveToAttendance(saved);
        }

        notificationService.notifyStudentParentsAsync(
                collegeId,
                saved.getStudentId(),
                "LEAVE_OD_STATUS",
                "Leave/OD " + (approved ? "Approved" : "Rejected"),
                "HOD has " + (approved ? "approved" : "rejected")
                        + " the " + saved.getRequestType() + " request.");

        StudentMeta meta = loadStudentMetaMap(collegeId).get(saved.getStudentId());
        return toResponse(saved, meta, syncedCount);
    }

    private int syncApprovedLeaveToAttendance(LeaveOdRequestEntity entity) {
        String attendanceStatus = "ON_DUTY".equalsIgnoreCase(entity.getRequestType()) ? "OD" : "LEAVE";
        String autoRemark = "Auto-synced from approved " + entity.getRequestType();

        return jdbcTemplate.update(
                """
                        INSERT INTO attendance_records (college_id, session_id, student_id, status, remarks)
                        SELECT ses.college_id, ses.id, st.id, ?, ?
                        FROM attendance_sessions ses
                        JOIN students st ON st.id = ? AND st.college_id = ses.college_id
                        WHERE ses.college_id = ?
                          AND ses.department_id = st.department_id
                          AND ses.batch_id = st.batch_id
                          AND ses.semester_id = st.current_semester_id
                          AND UPPER(ses.section) = UPPER(st.section)
                          AND ses.session_date BETWEEN ? AND ?
                        ON CONFLICT (college_id, session_id, student_id)
                        DO UPDATE SET status = EXCLUDED.status, remarks = EXCLUDED.remarks, marked_at = NOW()
                        """,
                attendanceStatus,
                autoRemark,
                entity.getStudentId(),
                entity.getCollegeId(),
                entity.getFromDate(),
                entity.getToDate());
    }

    private void verifyParentWardLink(UUID collegeId, UUID parentUserId, UUID studentId) {
        Boolean linked = jdbcTemplate.queryForObject(
                """
                        SELECT EXISTS(
                            SELECT 1 FROM student_parent_map
                            WHERE college_id = ? AND parent_user_id = ? AND student_id = ?
                        )
                        """,
                Boolean.class,
                collegeId, parentUserId, studentId);
        if (!Boolean.TRUE.equals(linked)) {
            throw new BusinessRuleException(
                    HttpStatus.FORBIDDEN,
                    "WARD_ACCESS_DENIED",
                    "You are not linked as a parent/guardian for this student.");
        }
    }

    private Map<UUID, StudentMeta> loadStudentMetaMap(UUID collegeId) {
        Map<UUID, StudentMeta> map = new HashMap<>();
        jdbcTemplate.query(
                """
                        SELECT st.id, st.reg_no, st.full_name, d.code AS dept_code
                        FROM students st
                        JOIN departments d ON d.id = st.department_id
                        WHERE st.college_id = ?
                        """,
                rs -> {
                    map.put(
                            UUID.fromString(rs.getString("id")),
                            new StudentMeta(
                                    rs.getString("reg_no"),
                                    rs.getString("full_name"),
                                    rs.getString("dept_code")));
                },
                collegeId);
        return map;
    }

    private LeaveOdResponse toResponse(LeaveOdRequestEntity e, StudentMeta meta, int syncedCount) {
        return new LeaveOdResponse(
                e.getId(),
                e.getCollegeId(),
                e.getStudentId(),
                meta != null ? meta.regNo() : "",
                meta != null ? meta.fullName() : "",
                meta != null ? meta.deptCode() : "",
                e.getRequestType(),
                e.getFromDate(),
                e.getToDate(),
                e.getReason(),
                e.getProofKey(),
                e.getApprovalStage(),
                e.getMentorRemarks(),
                e.getHodRemarks(),
                syncedCount,
                e.getCreatedAt());
    }

    private record StudentMeta(String regNo, String fullName, String deptCode) {
    }
}