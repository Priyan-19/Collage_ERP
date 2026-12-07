package com.collegeerp.notifications.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_logs")
public class NotificationLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "recipient_user_id")
    private UUID recipientUserId;

    @Column(name = "student_id")
    private UUID studentId;

    @Column(name = "channel", nullable = false, length = 20)
    private String channel;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "body", nullable = false, columnDefinition = "text")
    private String body;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected NotificationLogEntity() {}

    public NotificationLogEntity(
            UUID collegeId,
            UUID recipientUserId,
            UUID studentId,
            String channel,
            String eventType,
            String title,
            String body,
            String status) {
        this.collegeId = collegeId;
        this.recipientUserId = recipientUserId;
        this.studentId = studentId;
        this.channel = channel;
        this.eventType = eventType;
        this.title = title;
        this.body = body;
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCollegeId() { return collegeId; }
    public UUID getRecipientUserId() { return recipientUserId; }
    public UUID getStudentId() { return studentId; }
    public String getChannel() { return channel; }
    public String getEventType() { return eventType; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
