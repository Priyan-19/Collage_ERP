package com.collegeerp.notifications.service;

import com.collegeerp.common.tenant.TenantContext;
import com.collegeerp.notifications.domain.NotificationLogEntity;
import com.collegeerp.notifications.repository.NotificationLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationDispatchService {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatchService.class);

    private final NotificationLogRepository logRepository;
    private final JdbcTemplate jdbcTemplate;

    public NotificationDispatchService(
            NotificationLogRepository logRepository,
            JdbcTemplate jdbcTemplate) {
        this.logRepository = logRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyStudentParentsAsync(
            UUID collegeId,
            UUID studentId,
            String eventType,
            String title,
            String body) {
        TenantContext.setCollegeId(collegeId);
        try {
            List<UUID> parentUserIds = jdbcTemplate.query(
                    "SELECT parent_user_id FROM student_parent_map WHERE college_id = ? AND student_id = ?",
                    (rs, rowNum) -> UUID.fromString(rs.getString("parent_user_id")),
                    collegeId, studentId);

            if (parentUserIds.isEmpty()) {
                dispatchSingle(collegeId, null, studentId, eventType, title, body);
                return;
            }
            for (UUID parentUserId : parentUserIds) {
                dispatchSingle(collegeId, parentUserId, studentId, eventType, title, body);
            }
        } catch (Exception ex) {
            log.warn("Async notification dispatch failed for student {}: {}", studentId, ex.getMessage());
        } finally {
            TenantContext.clear();
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationLogEntity> listRecent(UUID recipientUserId) {
        UUID collegeId = TenantContext.requireCollegeId();
        if (recipientUserId != null) {
            return logRepository.findTop50ByCollegeIdAndRecipientUserIdOrderByCreatedAtDesc(collegeId, recipientUserId);
        }
        return logRepository.findTop50ByCollegeIdOrderByCreatedAtDesc(collegeId);
    }

    private void dispatchSingle(
            UUID collegeId,
            UUID recipientUserId,
            UUID studentId,
            String eventType,
            String title,
            String body) {
        // Local dev / sandbox dispatcher: records notification and logs payload (ready for Firebase Admin SDK)
        log.info("[FCM-DISPATCH] college={} recipient={} student={} event={} title=\"{}\" body=\"{}\"",
                collegeId, recipientUserId, studentId, eventType, title, body);

        logRepository.save(new NotificationLogEntity(
                collegeId,
                recipientUserId,
                studentId,
                "DEV_LOG",
                eventType,
                title,
                body,
                "MOCKED"));
    }
}
