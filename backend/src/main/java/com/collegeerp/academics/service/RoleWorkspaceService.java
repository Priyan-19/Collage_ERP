package com.collegeerp.academics.service;

import com.collegeerp.academics.dto.RoleWorkspaceDtos.*;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class RoleWorkspaceService {

    private final JdbcTemplate jdbcTemplate;

    public RoleWorkspaceService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public HodWorkspaceResponse getHodWorkspace(UUID userId) {
        UUID collegeId = TenantContext.requireCollegeId();

        UUID departmentId = resolveHodDepartmentId(collegeId, userId);
        if (departmentId == null) {
            throw new ResourceNotFoundException("No department is assigned to this HOD account.");
        }

        DepartmentInfo department = fetchDepartmentInfo(collegeId, departmentId);

        List<DeptFacultyItem> faculty = jdbcTemplate.query(
                """
                SELECT id, full_name, email, phone, role, is_active
                FROM users
                WHERE college_id = ? AND department_id = ? AND role IN ('HOD', 'FACULTY')
                ORDER BY CASE WHEN role = 'HOD' THEN 0 ELSE 1 END, full_name ASC
                """,
                (rs, rowNum) -> new DeptFacultyItem(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("role"),
                        rs.getBoolean("is_active")),
                collegeId, departmentId);

        List<DeptCourseItem> courses = jdbcTemplate.query(
                """
                SELECT id, course_code, course_name, semester_number, credits, course_type
                FROM courses
                WHERE college_id = ? AND department_id = ?
                ORDER BY semester_number ASC, course_code ASC
                """,
                (rs, rowNum) -> new DeptCourseItem(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("course_code"),
                        rs.getString("course_name"),
                        rs.getInt("semester_number"),
                        rs.getBigDecimal("credits"),
                        rs.getString("course_type")),
                collegeId, departmentId);

        List<DeptStudentItem> students = jdbcTemplate.query(
                """
                SELECT st.id, st.reg_no, st.roll_no, st.full_name,
                       b.name AS batch_name, sem.semester_number, st.section, st.access_status
                FROM students st
                JOIN batches b ON b.id = st.batch_id
                JOIN semesters sem ON sem.id = st.current_semester_id
                WHERE st.college_id = ? AND st.department_id = ?
                ORDER BY st.reg_no ASC
                """,
                (rs, rowNum) -> new DeptStudentItem(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("reg_no"),
                        rs.getString("roll_no"),
                        rs.getString("full_name"),
                        rs.getString("batch_name"),
                        rs.getInt("semester_number"),
                        rs.getString("section"),
                        rs.getString("access_status")),
                collegeId, departmentId);

        List<WorkspaceTimetableItem> timetable = jdbcTemplate.query(
                """
                SELECT ts.id, ts.day_of_week, ts.period_number,
                       c.course_code, c.course_name,
                       COALESCE(u.full_name, 'Unassigned') AS faculty_name,
                       b.name AS batch_name, sem.semester_number, ts.section, ts.room_code
                FROM timetable_slots ts
                JOIN courses c ON c.id = ts.course_id
                LEFT JOIN users u ON u.id = ts.faculty_user_id
                JOIN batches b ON b.id = ts.batch_id
                JOIN semesters sem ON sem.id = ts.semester_id
                WHERE ts.college_id = ? AND ts.department_id = ?
                ORDER BY ts.period_number ASC, ts.day_of_week ASC, ts.section ASC
                """,
                (rs, rowNum) -> new WorkspaceTimetableItem(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("day_of_week"),
                        rs.getInt("period_number"),
                        rs.getString("course_code"),
                        rs.getString("course_name"),
                        rs.getString("faculty_name"),
                        rs.getString("batch_name"),
                        rs.getInt("semester_number"),
                        rs.getString("section"),
                        rs.getString("room_code")),
                collegeId, departmentId);

        return new HodWorkspaceResponse(department, faculty, courses, students, timetable);
    }

    @Transactional(readOnly = true)
    public FacultyWorkspaceResponse getFacultyWorkspace(UUID userId) {
        UUID collegeId = TenantContext.requireCollegeId();

        UUID departmentId = jdbcTemplate.query(
                "SELECT department_id FROM users WHERE id = ? AND college_id = ?",
                rs -> rs.next() && rs.getString("department_id") != null
                        ? UUID.fromString(rs.getString("department_id"))
                        : null,
                userId, collegeId);

        DepartmentInfo department = departmentId != null ? fetchDepartmentInfo(collegeId, departmentId) : null;

        List<FacultyCourseClassItem> courses = jdbcTemplate.query(
                """
                SELECT DISTINCT c.id AS course_id, c.course_code, c.course_name, c.course_type, c.credits,
                       b.id AS batch_id, b.name AS batch_name,
                       sem.id AS semester_id, sem.semester_number, ts.section
                FROM timetable_slots ts
                JOIN courses c ON c.id = ts.course_id
                JOIN batches b ON b.id = ts.batch_id
                JOIN semesters sem ON sem.id = ts.semester_id
                WHERE ts.college_id = ? AND ts.faculty_user_id = ?
                ORDER BY sem.semester_number ASC, c.course_code ASC, ts.section ASC
                """,
                (rs, rowNum) -> new FacultyCourseClassItem(
                        UUID.fromString(rs.getString("course_id")),
                        rs.getString("course_code"),
                        rs.getString("course_name"),
                        rs.getString("course_type"),
                        rs.getBigDecimal("credits"),
                        UUID.fromString(rs.getString("batch_id")),
                        rs.getString("batch_name"),
                        UUID.fromString(rs.getString("semester_id")),
                        rs.getInt("semester_number"),
                        rs.getString("section")),
                collegeId, userId);

        List<FacultyStudentItem> students = jdbcTemplate.query(
                """
                SELECT DISTINCT st.id, st.reg_no, st.roll_no, st.full_name,
                       c.course_code, b.name AS batch_name, sem.semester_number, st.section, st.access_status
                FROM timetable_slots ts
                JOIN courses c ON c.id = ts.course_id
                JOIN batches b ON b.id = ts.batch_id
                JOIN semesters sem ON sem.id = ts.semester_id
                JOIN students st ON st.college_id = ts.college_id
                    AND st.department_id = ts.department_id
                    AND st.batch_id = ts.batch_id
                    AND st.current_semester_id = ts.semester_id
                    AND UPPER(st.section) = UPPER(ts.section)
                WHERE ts.college_id = ? AND ts.faculty_user_id = ?
                  AND (
                      c.course_type <> 'ELECTIVE'
                      OR EXISTS (
                          SELECT 1 FROM student_electives se
                          WHERE se.college_id = st.college_id
                            AND se.student_id = st.id
                            AND se.course_id = c.id
                            AND se.semester_id = sem.id
                      )
                  )
                ORDER BY c.course_code ASC, st.reg_no ASC
                """,
                (rs, rowNum) -> new FacultyStudentItem(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("reg_no"),
                        rs.getString("roll_no"),
                        rs.getString("full_name"),
                        rs.getString("course_code"),
                        rs.getString("batch_name"),
                        rs.getInt("semester_number"),
                        rs.getString("section"),
                        rs.getString("access_status")),
                collegeId, userId);

        List<WorkspaceTimetableItem> timetable = jdbcTemplate.query(
                """
                SELECT ts.id, ts.day_of_week, ts.period_number,
                       c.course_code, c.course_name,
                       COALESCE(u.full_name, 'Unassigned') AS faculty_name,
                       b.name AS batch_name, sem.semester_number, ts.section, ts.room_code
                FROM timetable_slots ts
                JOIN courses c ON c.id = ts.course_id
                LEFT JOIN users u ON u.id = ts.faculty_user_id
                JOIN batches b ON b.id = ts.batch_id
                JOIN semesters sem ON sem.id = ts.semester_id
                WHERE ts.college_id = ? AND ts.faculty_user_id = ?
                ORDER BY ts.period_number ASC, ts.day_of_week ASC
                """,
                (rs, rowNum) -> new WorkspaceTimetableItem(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("day_of_week"),
                        rs.getInt("period_number"),
                        rs.getString("course_code"),
                        rs.getString("course_name"),
                        rs.getString("faculty_name"),
                        rs.getString("batch_name"),
                        rs.getInt("semester_number"),
                        rs.getString("section"),
                        rs.getString("room_code")),
                collegeId, userId);

        return new FacultyWorkspaceResponse(department, courses, students, timetable);
    }

    private UUID resolveHodDepartmentId(UUID collegeId, UUID userId) {
        UUID deptId = jdbcTemplate.query(
                "SELECT department_id FROM users WHERE id = ? AND college_id = ?",
                rs -> rs.next() && rs.getString("department_id") != null
                        ? UUID.fromString(rs.getString("department_id"))
                        : null,
                userId, collegeId);
        if (deptId != null) return deptId;

        return jdbcTemplate.query(
                "SELECT id FROM departments WHERE hod_user_id = ? AND college_id = ? LIMIT 1",
                rs -> rs.next() ? UUID.fromString(rs.getString("id")) : null,
                userId, collegeId);
    }

    private DepartmentInfo fetchDepartmentInfo(UUID collegeId, UUID departmentId) {
        return jdbcTemplate.query(
                """
                SELECT d.id, d.code, d.name, p.code AS program_code, p.name AS program_name
                FROM departments d
                JOIN programs p ON p.id = d.program_id
                WHERE d.college_id = ? AND d.id = ?
                """,
                rs -> {
                    if (!rs.next()) {
                        throw new ResourceNotFoundException("Department not found.");
                    }
                    return new DepartmentInfo(
                            UUID.fromString(rs.getString("id")),
                            rs.getString("code"),
                            rs.getString("name"),
                            rs.getString("program_code"),
                            rs.getString("program_name"));
                },
                collegeId, departmentId);
    }
}
