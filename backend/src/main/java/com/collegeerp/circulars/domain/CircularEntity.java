package com.collegeerp.circulars.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "circulars")
public class CircularEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "college_id", nullable = false)
    private UUID collegeId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "content", nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "category", nullable = false, length = 30)
    private String category;

    @Column(name = "target_audience", nullable = false, length = 30)
    private String targetAudience;

    @Column(name = "target_department_id")
    private UUID targetDepartmentId;

    @Column(name = "target_batch_id")
    private UUID targetBatchId;

    @Column(name = "target_semester_id")
    private UUID targetSemesterId;

    @Column(name = "attachment_key", columnDefinition = "text")
    private String attachmentKey;

    @Column(name = "published_by_user_id")
    private UUID publishedByUserId;

    @Column(name = "is_pinned", nullable = false)
    private boolean pinned;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CircularEntity() {
    }

    public CircularEntity(
            UUID collegeId,
            String title,
            String content,
            String category,
            String targetAudience,
            UUID targetDepartmentId,
            UUID targetBatchId,
            UUID targetSemesterId,
            String attachmentKey,
            UUID publishedByUserId,
            boolean pinned) {
        this.collegeId = collegeId;
        this.title = title.trim();
        this.content = content.trim();
        this.category = category.trim().toUpperCase();
        this.targetAudience = targetAudience.trim().toUpperCase();
        this.targetDepartmentId = targetDepartmentId;
        this.targetBatchId = targetBatchId;
        this.targetSemesterId = targetSemesterId;
        this.attachmentKey = attachmentKey != null && !attachmentKey.isBlank() ? attachmentKey.trim() : null;
        this.publishedByUserId = publishedByUserId;
        this.pinned = pinned;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.publishedAt == null)
            this.publishedAt = now;
        if (this.createdAt == null)
            this.createdAt = now;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCollegeId() {
        return collegeId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getCategory() {
        return category;
    }

    public String getTargetAudience() {
        return targetAudience;
    }

    public UUID getTargetDepartmentId() {
        return targetDepartmentId;
    }

    public UUID getTargetBatchId() {
        return targetBatchId;
    }

    public UUID getTargetSemesterId() {
        return targetSemesterId;
    }

    public String getAttachmentKey() {
        return attachmentKey;
    }

    public UUID getPublishedByUserId() {
        return publishedByUserId;
    }

    public boolean isPinned() {
        return pinned;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}