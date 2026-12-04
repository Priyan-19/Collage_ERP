package com.collegeerp.tenant.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class SuperAdminCollegeRepository {

        private final JdbcTemplate jdbcTemplate;

        public SuperAdminCollegeRepository(JdbcTemplate jdbcTemplate) {
                this.jdbcTemplate = jdbcTemplate;
        }

        public OnboardedCollegeResult createCollegeWithAdmin(
                        String code,
                        String name,
                        String primaryColor,
                        String adminName,
                        String adminEmail,
                        String adminPasswordHash) {
                return jdbcTemplate.queryForObject(
                                """
                                                SELECT college_id, college_code, college_name, primary_color, admin_user_id
                                                FROM create_college_with_admin(?, ?, ?, ?, ?, ?)
                                                """,
                                (rs, rowNum) -> new OnboardedCollegeResult(
                                                UUID.fromString(rs.getString("college_id")),
                                                rs.getString("college_code"),
                                                rs.getString("college_name"),
                                                rs.getString("primary_color"),
                                                UUID.fromString(rs.getString("admin_user_id"))),
                                code,
                                name,
                                primaryColor,
                                adminName,
                                adminEmail,
                                adminPasswordHash);
        }

        public boolean deleteCollege(UUID collegeId) {
                Boolean result = jdbcTemplate.queryForObject(
                                "SELECT delete_college(?)",
                                Boolean.class,
                                collegeId);
                return Boolean.TRUE.equals(result);
        }

        public CollegeStatsResult getCollegeStats(UUID collegeId) {
                return jdbcTemplate.queryForObject(
                                """
                                                SELECT college_admins, hods, faculty, coe, accounts, parents,
                                                       total_students, active_students, restricted_students,
                                                       programs_count, departments_count, batches_count, courses_count,
                                                       total_billed_amount, total_collected_amount
                                                FROM get_college_stats(?)
                                                """,
                                (rs, rowNum) -> new CollegeStatsResult(
                                                rs.getLong("college_admins"),
                                                rs.getLong("hods"),
                                                rs.getLong("faculty"),
                                                rs.getLong("coe"),
                                                rs.getLong("accounts"),
                                                rs.getLong("parents"),
                                                rs.getLong("total_students"),
                                                rs.getLong("active_students"),
                                                rs.getLong("restricted_students"),
                                                rs.getLong("programs_count"),
                                                rs.getLong("departments_count"),
                                                rs.getLong("batches_count"),
                                                rs.getLong("courses_count"),
                                                rs.getBigDecimal("total_billed_amount"),
                                                rs.getBigDecimal("total_collected_amount")),
                                collegeId);
        }

        public record CollegeStatsResult(
                        long collegeAdmins,
                        long hods,
                        long faculty,
                        long coe,
                        long accounts,
                        long parents,
                        long totalStudents,
                        long activeStudents,
                        long restrictedStudents,
                        long programsCount,
                        long departmentsCount,
                        long batchesCount,
                        long coursesCount,
                        java.math.BigDecimal totalBilledAmount,
                        java.math.BigDecimal totalCollectedAmount) {
        }

        public record OnboardedCollegeResult(
                        UUID collegeId,
                        String code,
                        String name,
                        String primaryColor,
                        UUID adminUserId) {
        }
}
