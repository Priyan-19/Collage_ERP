-- V7: Async Notification Logs (FCM / Dev Log Dispatcher)

CREATE TABLE IF NOT EXISTS notification_logs (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id        UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    recipient_user_id UUID         REFERENCES users(id) ON DELETE SET NULL,
    student_id        UUID         REFERENCES students(id) ON DELETE CASCADE,
    channel           VARCHAR(20)  NOT NULL DEFAULT 'FCM' CHECK (channel IN ('FCM', 'DEV_LOG')),
    event_type        VARCHAR(40)  NOT NULL,
    title             VARCHAR(150) NOT NULL,
    body              TEXT         NOT NULL,
    status            VARCHAR(20)  NOT NULL DEFAULT 'SENT' CHECK (status IN ('SENT', 'FAILED', 'MOCKED')),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_notifications_college_created
    ON notification_logs (college_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_notifications_recipient
    ON notification_logs (college_id, recipient_user_id, created_at DESC);

GRANT SELECT, INSERT, UPDATE, DELETE ON notification_logs TO erp_app;

ALTER TABLE notification_logs ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON notification_logs;
CREATE POLICY tenant_isolation_policy ON notification_logs
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);
