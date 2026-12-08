package com.collegeerp.parent.service;

import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.parent.dto.ParentPortalDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ParentPortalService {

    private final JdbcTemplate jdbcTemplate;

    public ParentPortalService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public WardDashboardResponse getWardDashboard(UUID parentUserId, UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        WardContext ctx = requireLinkedWard(collegeId, parentUserId, studentId);

        List<SubjectAttendanceItem> subjects = fetchSubjectAttendance(collegeId, studentId);
        int attended = subjects.stream().mapToInt(SubjectAttendanceItem::attendedPeriods).sum();
        int total = subjects.stream().mapToInt(SubjectAttendanceItem::totalPeriods).sum();
        BigDecimal overallPct = total == 0
                ? BigDecimal.valueOf(100.0).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(attended * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
        boolean below75 = total > 0 && overallPct.compareTo(BigDecimal.valueOf(75.0)) < 0;

        BigDecimal pendingFees = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(net_amount), 0)
                FROM student_fee_invoices
                WHERE college_id = ? AND student_id = ? AND status <> 'PAID'
                """,
                BigDecimal.class,
                collegeId, studentId);

        Integer upcomingEvents = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM academic_calendar_events
                WHERE college_id = ? AND end_date >= ?
                """,
                Integer.class,
                collegeId, Date.valueOf(LocalDate.now()));

        List<TodayPeriodStatus> todayPeriods = jdbcTemplate.query(
                """
                SELECT s.period_number, c.course_code, c.course_name, r.status, s.topic_covered
                FROM attendance_records r
                JOIN attendance_sessions s ON s.id = r.session_id
                JOIN courses c ON c.id = s.course_id
                WHERE r.college_id = ? AND r.student_id = ? AND s.session_date = ?
                ORDER BY s.period_number ASC
                """,
                (rs, rowNum) -> new TodayPeriodStatus(
                        rs.getInt("period_number"),
                        rs.getString("course_code"),
                        rs.getString("course_name"),
                        rs.getString("status"),
                        rs.getString("topic_covered")),
                collegeId, studentId, Date.valueOf(LocalDate.now()));

        return new WardDashboardResponse(
                ctx.profile(),
                attended,
                total,
                overallPct,
                below75,
                pendingFees != null ? pendingFees : BigDecimal.ZERO,
                upcomingEvents != null ? upcomingEvents : 0,
                todayPeriods);
    }

    @Transactional(readOnly = true)
    public WardAttendanceResponse getWardAttendance(UUID parentUserId, UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        requireLinkedWard(collegeId, parentUserId, studentId);

        List<SubjectAttendanceItem> subjects = fetchSubjectAttendance(collegeId, studentId);
        int attended = subjects.stream().mapToInt(SubjectAttendanceItem::attendedPeriods).sum();
        int total = subjects.stream().mapToInt(SubjectAttendanceItem::totalPeriods).sum();
        BigDecimal overallPct = total == 0
                ? BigDecimal.valueOf(100.0).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(attended * 100.0 / total).setScale(2, RoundingMode.HALF_UP);

        List<RecentAttendanceRecord> recent = jdbcTemplate.query(
                """
                SELECT s.session_date, s.period_number, c.course_code, c.course_name, r.status, r.remarks
                FROM attendance_records r
                JOIN attendance_sessions s ON s.id = r.session_id
                JOIN courses c ON c.id = s.course_id
                WHERE r.college_id = ? AND r.student_id = ?
                ORDER BY s.session_date DESC, s.period_number DESC
                LIMIT 20
                """,
                (rs, rowNum) -> new RecentAttendanceRecord(
                        rs.getDate("session_date").toLocalDate(),
                        rs.getInt("period_number"),
                        rs.getString("course_code"),
                        rs.getString("course_name"),
                        rs.getString("status"),
                        rs.getString("remarks")),
                collegeId, studentId);

        return new WardAttendanceResponse(attended, total, overallPct, subjects, recent);
    }

    @Transactional(readOnly = true)
    public List<WardTimetableSlot> getWardTimetable(UUID parentUserId, UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        WardContext ctx = requireLinkedWard(collegeId, parentUserId, studentId);

        return jdbcTemplate.query(
                """
                SELECT ts.day_of_week, ts.period_number, c.course_code, c.course_name,
                       u.full_name AS faculty_name, ts.room_code
                FROM timetable_slots ts
                JOIN courses c ON c.id = ts.course_id
                LEFT JOIN users u ON u.id = ts.faculty_user_id
                WHERE ts.college_id = ?
                  AND ts.department_id = ?
                  AND ts.batch_id = ?
                  AND ts.semester_id = ?
                  AND UPPER(ts.section) = UPPER(?)
                ORDER BY CASE ts.day_of_week
                    WHEN 'MON' THEN 1
                    WHEN 'TUE' THEN 2
                    WHEN 'WED' THEN 3
                    WHEN 'THU' THEN 4
                    WHEN 'FRI' THEN 5
                    WHEN 'SAT' THEN 6
                    ELSE 7 END,
                    ts.period_number ASC
                """,
                (rs, rowNum) -> new WardTimetableSlot(
                        rs.getString("day_of_week"),
                        rs.getInt("period_number"),
                        rs.getString("course_code"),
                        rs.getString("course_name"),
                        rs.getString("faculty_name"),
                        rs.getString("room_code")),
                collegeId, ctx.departmentId(), ctx.batchId(), ctx.semesterId(), ctx.profile().section());
    }

    @Transactional(readOnly = true)
    public List<WardCalendarEvent> getWardCalendar(UUID parentUserId, UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        requireLinkedWard(collegeId, parentUserId, studentId);

        return jdbcTemplate.query(
                """
                SELECT id, title, event_type, start_date, end_date, description
                FROM academic_calendar_events
                WHERE college_id = ?
                ORDER BY start_date ASC
                """,
                (rs, rowNum) -> new WardCalendarEvent(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("title"),
                        rs.getString("event_type"),
                        rs.getDate("start_date").toLocalDate(),
                        rs.getDate("end_date").toLocalDate(),
                        rs.getString("description")),
                collegeId);
    }

    @Transactional(readOnly = true)
    public List<WardAssignmentItem> getWardAssignments(UUID parentUserId, UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        WardContext ctx = requireLinkedWard(collegeId, parentUserId, studentId);

        return jdbcTemplate.query(
                """
                SELECT a.id, c.course_code, c.course_name, a.title, a.description,
                       a.due_date, a.max_marks, u.full_name AS faculty_name
                FROM course_assignments a
                JOIN courses c ON c.id = a.course_id
                JOIN users u ON u.id = a.faculty_user_id
                WHERE a.college_id = ?
                  AND a.semester_id = ?
                  AND c.department_id = ?
                ORDER BY a.due_date ASC NULLS LAST, a.created_at DESC
                """,
                (rs, rowNum) -> {
                    Date d = rs.getDate("due_date");
                    return new WardAssignmentItem(
                            UUID.fromString(rs.getString("id")),
                            rs.getString("course_code"),
                            rs.getString("course_name"),
                            rs.getString("title"),
                            rs.getString("description"),
                            d != null ? d.toLocalDate() : null,
                            rs.getBigDecimal("max_marks"),
                            rs.getString("faculty_name"));
                },
                collegeId, ctx.semesterId(), ctx.departmentId());
    }

    @Transactional(readOnly = true)
    public List<WardInvoiceItem> getWardInvoices(UUID parentUserId, UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        requireLinkedWard(collegeId, parentUserId, studentId);

        return jdbcTemplate.query(
                """
                SELECT id, invoice_number, gross_amount, scholarship_discount, net_amount,
                       due_date, status, updated_at
                FROM student_fee_invoices
                WHERE college_id = ? AND student_id = ?
                ORDER BY due_date DESC
                """,
                (rs, rowNum) -> {
                    Timestamp paid = rs.getTimestamp("updated_at");
                    return new WardInvoiceItem(
                            UUID.fromString(rs.getString("id")),
                            rs.getString("invoice_number"),
                            rs.getBigDecimal("gross_amount"),
                            rs.getBigDecimal("scholarship_discount"),
                            rs.getBigDecimal("net_amount"),
                            rs.getDate("due_date").toLocalDate(),
                            rs.getString("status"),
                            paid != null ? paid.toInstant() : null);
                },
                collegeId, studentId);
    }

    @Transactional(readOnly = true)
    public WardPlacementSummaryResponse getWardPlacements(UUID parentUserId, UUID studentId) {
        UUID collegeId = TenantContext.requireCollegeId();
        requireLinkedWard(collegeId, parentUserId, studentId);

        List<WardPlacementApplicationItem> apps = jdbcTemplate.query(
                """
                SELECT a.id, d.company_name, d.job_role, d.package_lpa, d.drive_date,
                       a.status, a.rounds_cleared, a.eliminated_round, a.offer_letter_received,
                       a.offer_package, a.remarks
                FROM student_placement_applications a
                JOIN placement_drives d ON d.id = a.drive_id
                WHERE a.college_id = ? AND a.student_id = ?
                ORDER BY d.drive_date DESC
                """,
                (rs, rowNum) -> new WardPlacementApplicationItem(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("company_name"),
                        rs.getString("job_role"),
                        rs.getBigDecimal("package_lpa"),
                        rs.getDate("drive_date").toLocalDate(),
                        rs.getString("status"),
                        rs.getInt("rounds_cleared"),
                        rs.getString("eliminated_round"),
                        rs.getBoolean("offer_letter_received"),
                        rs.getString("offer_package"),
                        rs.getString("remarks")),
                collegeId, studentId);

        int attended = apps.size();
        int totalRounds = apps.stream().mapToInt(WardPlacementApplicationItem::roundsCleared).sum();
        int offers = (int) apps.stream().filter(WardPlacementApplicationItem::offerLetterReceived).count();
        int eliminated = (int) apps.stream().filter(a -> "ELIMINATED".equals(a.status())).count();

        return new WardPlacementSummaryResponse(attended, totalRounds, offers, eliminated, apps);
    }

    @Transactional(readOnly = true)
    public List<ParentCircularItem> listCirculars(String category) {
        UUID collegeId = TenantContext.requireCollegeId();
        if (category != null && !category.isBlank()) {
            return jdbcTemplate.query(
                    """
                    SELECT id, title, content, category, target_audience, is_pinned, published_at
                    FROM circulars
                    WHERE college_id = ? AND UPPER(category) = UPPER(?)
                    ORDER BY is_pinned DESC, published_at DESC
                    """,
                    (rs, rowNum) -> mapCircular(rs),
                    collegeId, category.trim());
        }
        return jdbcTemplate.query(
                """
                SELECT id, title, content, category, target_audience, is_pinned, published_at
                FROM circulars
                WHERE college_id = ?
                ORDER BY is_pinned DESC, published_at DESC
                """,
                (rs, rowNum) -> mapCircular(rs),
                collegeId);
    }

    private ParentCircularItem mapCircular(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new ParentCircularItem(
                UUID.fromString(rs.getString("id")),
                rs.getString("title"),
                rs.getString("content"),
                rs.getString("category"),
                rs.getString("target_audience"),
                rs.getBoolean("is_pinned"),
                rs.getTimestamp("published_at").toInstant());
    }

    private List<SubjectAttendanceItem> fetchSubjectAttendance(UUID collegeId, UUID studentId) {
        return jdbcTemplate.query(
                """
                SELECT c.id AS course_id, c.course_code, c.course_name,
                       COUNT(*) AS total_periods,
                       COUNT(*) FILTER (WHERE r.status IN ('PRESENT', 'OD')) AS attended_periods
                FROM attendance_records r
                JOIN attendance_sessions s ON s.id = r.session_id
                JOIN courses c ON c.id = s.course_id
                WHERE r.college_id = ? AND r.student_id = ?
                GROUP BY c.id, c.course_code, c.course_name
                ORDER BY c.course_code ASC
                """,
                (rs, rowNum) -> {
                    int total = rs.getInt("total_periods");
                    int attended = rs.getInt("attended_periods");
                    double pctVal = total == 0 ? 100.0 : (attended * 100.0) / total;
                    BigDecimal pct = BigDecimal.valueOf(pctVal).setScale(2, RoundingMode.HALF_UP);
                    String status = pctVal < 75.0 ? "DANGER" : (pctVal < 80.0 ? "WARNING" : "SAFE");
                    int needed = pctVal >= 75.0 ? 0 : Math.max(0, (int) Math.ceil(3.0 * total - 4.0 * attended));
                    return new SubjectAttendanceItem(
                            UUID.fromString(rs.getString("course_id")),
                            rs.getString("course_code"),
                            rs.getString("course_name"),
                            attended,
                            total,
                            pct,
                            status,
                            needed);
                },
                collegeId, studentId);
    }

    private WardContext requireLinkedWard(UUID collegeId, UUID parentUserId, UUID studentId) {
        Integer linked = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM student_parent_map
                WHERE college_id = ? AND parent_user_id = ? AND student_id = ?
                """,
                Integer.class,
                collegeId, parentUserId, studentId);
        if (linked == null || linked == 0) {
            throw new BusinessRuleException(
                    HttpStatus.FORBIDDEN,
                    "WARD_ACCESS_DENIED",
                    "You do not have access to this student's records.");
        }

        List<WardContext> rows = jdbcTemplate.query(
                """
                SELECT st.id, st.reg_no, st.roll_no, st.full_name, st.section, st.access_status,
                       st.blood_group, st.schooling_details, st.previous_sem_details, st.extracurricular_activities,
                       st.date_of_birth, st.gender, st.student_phone, st.student_email, st.address, st.emergency_contact,
                       st.department_id, st.batch_id, st.current_semester_id,
                       d.code AS dept_code, d.name AS dept_name,
                       b.name AS batch_name, sem.semester_number
                FROM students st
                JOIN departments d ON d.id = st.department_id
                JOIN batches b ON b.id = st.batch_id
                JOIN semesters sem ON sem.id = st.current_semester_id
                WHERE st.college_id = ? AND st.id = ?
                """,
                (rs, rowNum) -> {
                    Date dob = rs.getDate("date_of_birth");
                    return new WardContext(
                            new WardProfileSummary(
                                    UUID.fromString(rs.getString("id")),
                                    rs.getString("reg_no"),
                                    rs.getString("roll_no"),
                                    rs.getString("full_name"),
                                    rs.getString("dept_code"),
                                    rs.getString("dept_name"),
                                    rs.getString("batch_name"),
                                    rs.getInt("semester_number"),
                                    rs.getString("section"),
                                    rs.getString("access_status"),
                                    rs.getString("blood_group"),
                                    rs.getString("schooling_details"),
                                    rs.getString("previous_sem_details"),
                                    rs.getString("extracurricular_activities"),
                                    dob != null ? dob.toLocalDate() : null,
                                    rs.getString("gender"),
                                    rs.getString("student_phone"),
                                    rs.getString("student_email"),
                                    rs.getString("address"),
                                    rs.getString("emergency_contact")),
                            UUID.fromString(rs.getString("department_id")),
                            UUID.fromString(rs.getString("batch_id")),
                            UUID.fromString(rs.getString("current_semester_id")));
                },
                collegeId, studentId);

        if (rows.isEmpty()) {
            throw new ResourceNotFoundException("Student not found.");
        }
        return rows.get(0);
    }

    private record WardContext(
            WardProfileSummary profile,
            UUID departmentId,
            UUID batchId,
            UUID semesterId) {
    }
}
