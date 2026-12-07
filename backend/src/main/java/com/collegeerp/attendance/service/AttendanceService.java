package com.collegeerp.attendance.service;

import com.collegeerp.academics.repository.BatchRepository;
import com.collegeerp.academics.repository.CourseRepository;
import com.collegeerp.academics.repository.DepartmentRepository;
import com.collegeerp.academics.repository.SemesterRepository;
import com.collegeerp.attendance.domain.AttendanceSessionEntity;
import com.collegeerp.attendance.dto.AttendanceDtos.*;
import com.collegeerp.attendance.repository.AttendanceSessionRepository;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.notifications.service.NotificationDispatchService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
public class AttendanceService {

    private final AttendanceSessionRepository sessionRepository;
    private final DepartmentRepository departmentRepository;
    private final BatchRepository batchRepository;
    private final SemesterRepository semesterRepository;
    private final CourseRepository courseRepository;
    private final JdbcTemplate jdbcTemplate;
    private final NotificationDispatchService notificationService;

    public AttendanceService(
            AttendanceSessionRepository sessionRepository,
            DepartmentRepository departmentRepository,
            BatchRepository batchRepository,
            SemesterRepository semesterRepository,
            CourseRepository courseRepository,
            JdbcTemplate jdbcTemplate,
            NotificationDispatchService notificationService) {
        this.sessionRepository = sessionRepository;
        this.departmentRepository = departmentRepository;
        this.batchRepository = batchRepository;
        this.semesterRepository = semesterRepository;
        this.courseRepository = courseRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public SessionRosterResponse getSessionRoster(
            UUID departmentId,
            UUID batchId,
            UUID semesterId,
            String section,
            UUID courseId,
            LocalDate sessionDate,
            int periodNumber) {
        UUID collegeId = TenantContext.requireCollegeId();
        String sec = (section == null || section.isBlank()) ? "A" : section.trim().toUpperCase();

        AttendanceSessionEntity existingSession = sessionRepository
                .findByCollegeIdAndDepartmentIdAndBatchIdAndSemesterIdAndSectionAndCourseIdAndSessionDateAndPeriodNumber(
                        collegeId, departmentId, batchId, semesterId, sec, courseId, sessionDate, periodNumber)
                .orElse(null);

        Map<UUID, String[]> existingMarks = new HashMap<>();
        if (existingSession != null) {
            jdbcTemplate.query(
                    "SELECT student_id, status, remarks FROM attendance_records WHERE college_id = ? AND session_id = ?",
                    rs -> {
                        existingMarks.put(
                                UUID.fromString(rs.getString("student_id")),
                                new String[] { rs.getString("status"), rs.getString("remarks") });
                    },
                    collegeId, existingSession.getId());
        }

        List<RosterStudentItem> roster = jdbcTemplate.query(
                """
                        SELECT id, reg_no, roll_no, full_name
                        FROM students
                        WHERE college_id = ? AND department_id = ? AND batch_id = ? AND current_semester_id = ? AND UPPER(section) = ?
                        ORDER BY reg_no ASC
                        """,
                (rs, rowNum) -> {
                    UUID studentId = UUID.fromString(rs.getString("id"));
                    String[] mark = existingMarks.get(studentId);
                    return new RosterStudentItem(
                            studentId,
                            rs.getString("reg_no"),
                            rs.getString("roll_no"),
                            rs.getString("full_name"),
                            mark != null ? mark[0] : "PRESENT",
                            mark != null ? mark[1] : null);
                },
                collegeId, departmentId, batchId, semesterId, sec);

        return new SessionRosterResponse(
                existingSession != null ? existingSession.getId() : null,
                existingSession != null ? existingSession.getTopicCovered() : null,
                existingSession != null,
                roster);
    }

    @Transactional
    public MarkAttendanceResponse markAttendance(MarkAttendanceRequest request, UUID facultyUserId) {
        long startNs = System.nanoTime();
        UUID collegeId = TenantContext.requireCollegeId();
        String sec = request.section().trim().toUpperCase();

        departmentRepository.findByIdAndCollegeId(request.departmentId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        batchRepository.findByIdAndCollegeId(request.batchId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found."));
        semesterRepository.findByIdAndCollegeId(request.semesterId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        courseRepository.findByIdAndCollegeId(request.courseId(), collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        AttendanceSessionEntity session = sessionRepository
                .findByCollegeIdAndDepartmentIdAndBatchIdAndSemesterIdAndSectionAndCourseIdAndSessionDateAndPeriodNumber(
                        collegeId, request.departmentId(), request.batchId(), request.semesterId(),
                        sec, request.courseId(), request.sessionDate(), request.periodNumber())
                .orElse(null);

        if (session == null) {
            session = sessionRepository.saveAndFlush(new AttendanceSessionEntity(
                    collegeId,
                    request.departmentId(),
                    request.batchId(),
                    request.semesterId(),
                    sec,
                    request.courseId(),
                    facultyUserId,
                    request.sessionDate(),
                    request.periodNumber(),
                    request.topicCovered()));
        } else {
            session.updateTopic(request.topicCovered(), facultyUserId);
            session = sessionRepository.saveAndFlush(session);
        }

        UUID sessionId = session.getId();
        int present = 0, absent = 0, od = 0, leave = 0;
        List<Object[]> batchArgs = new ArrayList<>(request.records().size());

        for (StudentAttendanceMark rec : request.records()) {
            String st = rec.status().trim().toUpperCase();
            switch (st) {
                case "PRESENT" -> present++;
                case "ABSENT" -> absent++;
                case "OD" -> od++;
                case "LEAVE" -> leave++;
            }
            batchArgs.add(new Object[] {
                    collegeId,
                    sessionId,
                    rec.studentId(),
                    st,
                    rec.remarks() != null && !rec.remarks().isBlank() ? rec.remarks().trim() : null
            });
        }

        jdbcTemplate.batchUpdate(
                """
                        INSERT INTO attendance_records (college_id, session_id, student_id, status, remarks)
                        VALUES (?, ?, ?, ?, ?)
                        ON CONFLICT (college_id, session_id, student_id)
                        DO UPDATE SET status = EXCLUDED.status, remarks = EXCLUDED.remarks, marked_at = NOW()
                        """,
                batchArgs);

        for (StudentAttendanceMark rec : request.records()) {
            if ("ABSENT".equalsIgnoreCase(rec.status().trim())) {
                notificationService.notifyStudentParentsAsync(
                        collegeId,
                        rec.studentId(),
                        "ATTENDANCE_ABSENT",
                        "Period Absence Alert",
                        "Your ward was marked ABSENT for Period " + request.periodNumber()
                                + " on " + request.sessionDate() + ".");
            }
        }

        long durationMs = (System.nanoTime() - startNs) / 1_000_000;
        return new MarkAttendanceResponse(
                sessionId,
                request.records().size(),
                present,
                absent,
                od,
                leave,
                durationMs);
    }

    @Transactional(readOnly = true)
    public List<StudentShortageSummary> getCourseShortageReport(
            UUID departmentId,
            UUID batchId,
            UUID semesterId,
            String section,
            UUID courseId) {
        UUID collegeId = TenantContext.requireCollegeId();
        String sec = (section == null || section.isBlank()) ? "A" : section.trim().toUpperCase();

        return jdbcTemplate.query(
                """
                        SELECT st.id AS student_id,
                               st.reg_no,
                               st.full_name,
                               COALESCE(SUM(CASE WHEN ar.status IN ('PRESENT', 'OD') THEN 1 ELSE 0 END), 0) AS attended_periods,
                               COUNT(ar.id) AS total_periods
                        FROM students st
                        LEFT JOIN attendance_records ar ON ar.student_id = st.id AND ar.college_id = st.college_id
                        LEFT JOIN attendance_sessions ses ON ses.id = ar.session_id
                            AND ses.course_id = ? AND ses.semester_id = ?
                        WHERE st.college_id = ? AND st.department_id = ? AND st.batch_id = ?
                          AND st.current_semester_id = ? AND UPPER(st.section) = ?
                          AND (ar.id IS NULL OR ses.id IS NOT NULL)
                        GROUP BY st.id, st.reg_no, st.full_name
                        ORDER BY st.reg_no ASC
                        """,
                (rs, rowNum) -> {
                    long attended = rs.getLong("attended_periods");
                    long total = rs.getLong("total_periods");
                    double pct = calculatePercentage(attended, total);
                    return new StudentShortageSummary(
                            UUID.fromString(rs.getString("student_id")),
                            rs.getString("reg_no"),
                            rs.getString("full_name"),
                            attended,
                            total,
                            pct,
                            classifyThreshold(pct, total),
                            calculateClassesNeededFor75(attended, total));
                },
                courseId, semesterId, collegeId, departmentId, batchId, semesterId, sec);
    }

    @Transactional(readOnly = true)
    public List<SubjectAttendanceSummary> getStudentSubjectSummary(UUID studentId, UUID semesterId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return jdbcTemplate.query(
                """
                        SELECT c.id AS course_id,
                               c.course_code,
                               c.course_name,
                               SUM(CASE WHEN ar.status IN ('PRESENT', 'OD') THEN 1 ELSE 0 END) AS attended_periods,
                               COUNT(ar.id) AS total_periods
                        FROM attendance_records ar
                        JOIN attendance_sessions ses ON ses.id = ar.session_id
                        JOIN courses c ON c.id = ses.course_id
                        WHERE ar.college_id = ? AND ar.student_id = ? AND ses.semester_id = ?
                        GROUP BY c.id, c.course_code, c.course_name
                        ORDER BY c.course_code ASC
                        """,
                (rs, rowNum) -> {
                    long attended = rs.getLong("attended_periods");
                    long total = rs.getLong("total_periods");
                    double pct = calculatePercentage(attended, total);
                    return new SubjectAttendanceSummary(
                            UUID.fromString(rs.getString("course_id")),
                            rs.getString("course_code"),
                            rs.getString("course_name"),
                            attended,
                            total,
                            pct,
                            classifyThreshold(pct, total),
                            calculateClassesNeededFor75(attended, total));
                },
                collegeId, studentId, semesterId);
    }

    public static double calculatePercentage(long attended, long total) {
        if (total <= 0)
            return 100.0;
        return BigDecimal.valueOf((attended * 100.0) / total)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public static String classifyThreshold(double percentage, long total) {
        if (total == 0)
            return "SAFE";
        if (percentage >= 80.0)
            return "SAFE";
        if (percentage >= 75.0)
            return "WARNING";
        return "DANGER";
    }

    public static int calculateClassesNeededFor75(long attended, long total) {
        if (total == 0 || (attended * 100.0 / total) >= 75.0)
            return 0;
        // (attended + x) / (total + x) >= 0.75 => 0.25 * x >= 0.75 * total - attended
        double needed = (0.75 * total - attended) / 0.25;
        return Math.max(0, (int) Math.ceil(needed));
    }
}