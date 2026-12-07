package com.collegeerp.notifications.repository;

import com.collegeerp.notifications.domain.NotificationLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationLogRepository extends JpaRepository<NotificationLogEntity, UUID> {
    List<NotificationLogEntity> findTop50ByCollegeIdOrderByCreatedAtDesc(UUID collegeId);
    List<NotificationLogEntity> findTop50ByCollegeIdAndRecipientUserIdOrderByCreatedAtDesc(UUID collegeId, UUID recipientUserId);
}
