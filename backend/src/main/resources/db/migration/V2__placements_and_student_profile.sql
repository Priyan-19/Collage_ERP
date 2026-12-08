-- V2: Student Extended Profile, Placement Drives & Student Placement Tracking

ALTER TABLE students
    ADD COLUMN IF NOT EXISTS blood_group VARCHAR(10),
    ADD COLUMN IF NOT EXISTS schooling_details TEXT,
    ADD COLUMN IF NOT EXISTS previous_sem_details TEXT,
    ADD COLUMN IF NOT EXISTS extracurricular_activities TEXT;

CREATE TABLE IF NOT EXISTS placement_drives (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id   UUID           NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    company_name VARCHAR(150)   NOT NULL,
    job_role     VARCHAR(150)   NOT NULL,
    package_lpa  DECIMAL(8, 2),
    drive_date   DATE           NOT NULL,
    description  TEXT,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS student_placement_applications (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id            UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    drive_id              UUID        NOT NULL REFERENCES placement_drives(id) ON DELETE CASCADE,
    student_id            UUID        NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    status                VARCHAR(20) NOT NULL DEFAULT 'APPLIED'
                          CHECK (status IN ('APPLIED', 'IN_PROGRESS', 'SELECTED', 'ELIMINATED')),
    rounds_cleared        INT         NOT NULL DEFAULT 0 CHECK (rounds_cleared >= 0),
    eliminated_round      VARCHAR(100),
    offer_letter_received BOOLEAN     NOT NULL DEFAULT FALSE,
    offer_package         VARCHAR(50),
    remarks               TEXT,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, drive_id, student_id)
);

CREATE INDEX IF NOT EXISTS idx_placement_drives_college
    ON placement_drives (college_id, drive_date DESC);

CREATE INDEX IF NOT EXISTS idx_placement_apps_student
    ON student_placement_applications (college_id, student_id);

GRANT SELECT, INSERT, UPDATE, DELETE ON placement_drives, student_placement_applications TO erp_app;

ALTER TABLE placement_drives ENABLE ROW LEVEL SECURITY;
ALTER TABLE student_placement_applications ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON placement_drives;
CREATE POLICY tenant_isolation_policy ON placement_drives
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON student_placement_applications;
CREATE POLICY tenant_isolation_policy ON student_placement_applications
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);
