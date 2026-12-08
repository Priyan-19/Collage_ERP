package com.collegeerp.placements.service;

import com.collegeerp.common.exception.BusinessRuleException;
import com.collegeerp.common.exception.ResourceNotFoundException;
import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.placements.dto.PlacementDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PlacementService {

    private static final Set<String> VALID_STATUSES = Set.of("APPLIED", "IN_PROGRESS", "SELECTED", "ELIMINATED");
    private final JdbcTemplate jdbcTemplate;

    public PlacementService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<DriveResponse> listDrives() {
        UUID collegeId = TenantContext.requireCollegeId();
        return jdbcTemplate.query(
                """
                SELECT d.id, d.company_name, d.job_role, d.package_lpa, d.drive_date, d.description, d.created_at,
                       (SELECT COUNT(*) FROM student_placement_applications a WHERE a.drive_id = d.id) AS applicants_count,
                       (SELECT COUNT(*) FROM student_placement_applications a WHERE a.drive_id = d.id AND a.offer_letter_received = TRUE) AS offers_count
                FROM placement_drives d
                WHERE d.college_id = ?
                ORDER BY d.drive_date DESC, d.created_at DESC
                """,
                (rs, rowNum) -> new DriveResponse(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("company_name"),
                        rs.getString("job_role"),
                        rs.getBigDecimal("package_lpa"),
                        rs.getDate("drive_date").toLocalDate(),
                        rs.getString("description"),
                        rs.getInt("applicants_count"),
                        rs.getInt("offers_count"),
                        rs.getTimestamp("created_at").toInstant()),
                collegeId);
    }

    @Transactional
    public DriveResponse createDrive(CreateDriveRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                """
                INSERT INTO placement_drives (id, college_id, company_name, job_role, package_lpa, drive_date, description)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                id, collegeId, req.companyName().trim(), req.jobRole().trim(),
                req.packageLpa(), Date.valueOf(req.driveDate()),
                req.description() != null ? req.description().trim() : null);

        return listDrives().stream()
                .filter(d -> d.id().equals(id))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public void deleteDrive(UUID driveId) {
        UUID collegeId = TenantContext.requireCollegeId();
        int deleted = jdbcTemplate.update(
                "DELETE FROM placement_drives WHERE id = ? AND college_id = ?",
                driveId, collegeId);
        if (deleted == 0) {
            throw new ResourceNotFoundException("Placement drive not found.");
        }
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listDriveApplications(UUID driveId) {
        UUID collegeId = TenantContext.requireCollegeId();
        return jdbcTemplate.query(
                """
                SELECT a.id, a.drive_id, a.student_id, s.reg_no, s.full_name, d.code AS dept_code,
                       a.status, a.rounds_cleared, a.eliminated_round, a.offer_letter_received,
                       a.offer_package, a.remarks, a.updated_at
                FROM student_placement_applications a
                JOIN students s ON s.id = a.student_id
                JOIN departments d ON d.id = s.department_id
                WHERE a.college_id = ? AND a.drive_id = ?
                ORDER BY s.reg_no ASC
                """,
                (rs, rowNum) -> new ApplicationResponse(
                        UUID.fromString(rs.getString("id")),
                        UUID.fromString(rs.getString("drive_id")),
                        UUID.fromString(rs.getString("student_id")),
                        rs.getString("reg_no"),
                        rs.getString("full_name"),
                        rs.getString("dept_code"),
                        rs.getString("status"),
                        rs.getInt("rounds_cleared"),
                        rs.getString("eliminated_round"),
                        rs.getBoolean("offer_letter_received"),
                        rs.getString("offer_package"),
                        rs.getString("remarks"),
                        rs.getTimestamp("updated_at").toInstant()),
                collegeId, driveId);
    }

    @Transactional
    public List<ApplicationResponse> upsertApplication(UUID driveId, UpsertApplicationRequest req) {
        UUID collegeId = TenantContext.requireCollegeId();
        String status = req.status().trim().toUpperCase();
        if (!VALID_STATUSES.contains(status)) {
            throw new BusinessRuleException(HttpStatus.BAD_REQUEST, "INVALID_STATUS", "Invalid placement status.");
        }

        Integer driveExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM placement_drives WHERE id = ? AND college_id = ?",
                Integer.class, driveId, collegeId);
        if (driveExists == null || driveExists == 0) {
            throw new ResourceNotFoundException("Placement drive not found.");
        }

        String elimRound = "ELIMINATED".equals(status) && req.eliminatedRound() != null && !req.eliminatedRound().isBlank()
                ? req.eliminatedRound().trim()
                : null;

        jdbcTemplate.update(
                """
                INSERT INTO student_placement_applications
                    (college_id, drive_id, student_id, status, rounds_cleared, eliminated_round, offer_letter_received, offer_package, remarks, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
                ON CONFLICT (college_id, drive_id, student_id)
                DO UPDATE SET
                    status = EXCLUDED.status,
                    rounds_cleared = EXCLUDED.rounds_cleared,
                    eliminated_round = EXCLUDED.eliminated_round,
                    offer_letter_received = EXCLUDED.offer_letter_received,
                    offer_package = EXCLUDED.offer_package,
                    remarks = EXCLUDED.remarks,
                    updated_at = NOW()
                """,
                collegeId, driveId, req.studentId(), status, req.roundsCleared(), elimRound,
                req.offerLetterReceived(),
                req.offerPackage() != null ? req.offerPackage().trim() : null,
                req.remarks() != null ? req.remarks().trim() : null);

        return listDriveApplications(driveId);
    }
}
