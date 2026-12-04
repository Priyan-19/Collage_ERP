-- V3: Parent Leave & On-Duty (OD) Requests with Mentor -> HOD Approval Chain

CREATE TABLE IF NOT EXISTS leave_od_requests (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id              UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    student_id              UUID        NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    requested_by_user_id    UUID        REFERENCES users(id) ON DELETE SET NULL,
    request_type            VARCHAR(20) NOT NULL CHECK (request_type IN ('MEDICAL_LEAVE', 'PERSONAL_LEAVE', 'ON_DUTY')),
    from_date               DATE        NOT NULL,
    to_date                 DATE        NOT NULL,
    reason                  TEXT        NOT NULL,
    proof_key               TEXT,
    approval_stage          VARCHAR(20) NOT NULL DEFAULT 'PENDING_MENTOR'
                            CHECK (approval_stage IN ('PENDING_MENTOR', 'PENDING_HOD', 'APPROVED', 'REJECTED')),
    mentor_reviewed_by      UUID        REFERENCES users(id) ON DELETE SET NULL,
    mentor_reviewed_at      TIMESTAMPTZ,
    mentor_remarks          TEXT,
    hod_reviewed_by         UUID        REFERENCES users(id) ON DELETE SET NULL,
    hod_reviewed_at         TIMESTAMPTZ,
    hod_remarks             TEXT,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (to_date >= from_date)
);

CREATE INDEX IF NOT EXISTS idx_leave_od_college_stage
    ON leave_od_requests (college_id, approval_stage, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_leave_od_student
    ON leave_od_requests (college_id, student_id, from_date, to_date);

GRANT SELECT, INSERT, UPDATE, DELETE ON leave_od_requests TO erp_app;

ALTER TABLE leave_od_requests ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON leave_od_requests;
CREATE POLICY tenant_isolation_policy ON leave_od_requests
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);
    