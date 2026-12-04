package com.collegeerp.auth.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ParentWardRepository {

    private final JdbcTemplate jdbcTemplate;

    public ParentWardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean isCollegeActive(UUID collegeId) {
        Boolean active = jdbcTemplate.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM colleges WHERE id = ? AND status = 'ACTIVE')",
                Boolean.class,
                collegeId);
        return Boolean.TRUE.equals(active);
    }

    public List<WardSummary> findWardsByParentUserId(UUID parentUserId) {
        String sql = """
                SELECT s.id AS student_id,
                       s.reg_no,
                       s.roll_no,
                       s.full_name,
                       d.code AS department_code,
                       d.name AS department_name,
                       b.name AS batch_name,
                       sem.semester_number,
                       s.section,
                       s.access_status,
                       s.restriction_reason,
                       spm.relationship,
                       spm.is_primary
                FROM student_parent_map spm
                JOIN students s ON s.id = spm.student_id
                JOIN departments d ON d.id = s.department_id
                JOIN batches b ON b.id = s.batch_id
                JOIN semesters sem ON sem.id = s.current_semester_id
                WHERE spm.parent_user_id = ?
                ORDER BY spm.is_primary DESC, s.full_name ASC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new WardSummary(
                        UUID.fromString(rs.getString("student_id")),
                        rs.getString("reg_no"),
                        rs.getString("roll_no"),
                        rs.getString("full_name"),
                        rs.getString("department_code"),
                        rs.getString("department_name"),
                        rs.getString("batch_name"),
                        rs.getInt("semester_number"),
                        rs.getString("section"),
                        rs.getString("access_status"),
                        rs.getString("restriction_reason"),
                        rs.getString("relationship"),
                        rs.getBoolean("is_primary")),
                parentUserId);
    }

    public record WardSummary(
            UUID studentId,
            String regNo,
            String rollNo,
            String fullName,
            String departmentCode,
            String departmentName,
            String batchName,
            int semesterNumber,
            String section,
            String accessStatus,
            String restrictionReason,
            String relationship,
            boolean isPrimary) {
    }
}