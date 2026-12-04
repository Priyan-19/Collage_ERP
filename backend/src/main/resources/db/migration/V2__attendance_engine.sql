-- V2: Period Attendance Sessions & Student Attendance Records

CREATE TABLE IF NOT EXISTS attendance_sessions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    department_id   UUID        NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    batch_id        UUID        NOT NULL REFERENCES batches(id) ON DELETE CASCADE,
    semester_id     UUID        NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    section         VARCHAR(10) NOT NULL DEFAULT 'A',
    course_id       UUID        NOT NULL REFERENCES courses(id) ON DELETE RESTRICT,
    faculty_user_id UUID        REFERENCES users(id) ON DELETE SET NULL,
    session_date    DATE        NOT NULL,
    period_number   INT         NOT NULL CHECK (period_number BETWEEN 1 AND 8),
    topic_covered   VARCHAR(250),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, department_id, batch_id, semester_id, section, course_id, session_date, period_number)
);

CREATE INDEX IF NOT EXISTS idx_att_sessions_lookup
    ON attendance_sessions (college_id, semester_id, course_id, session_date);

CREATE TABLE IF NOT EXISTS attendance_records (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id  UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    session_id  UUID        NOT NULL REFERENCES attendance_sessions(id) ON DELETE CASCADE,
    student_id  UUID        NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    status      VARCHAR(10) NOT NULL CHECK (status IN ('PRESENT', 'ABSENT', 'OD', 'LEAVE')),
    remarks     VARCHAR(250),
    marked_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, session_id, student_id)
);

CREATE INDEX IF NOT EXISTS idx_att_records_student
    ON attendance_records (college_id, student_id, status);

GRANT SELECT, INSERT, UPDATE, DELETE ON attendance_sessions, attendance_records TO erp_app;

ALTER TABLE attendance_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE attendance_records ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON attendance_sessions;
CREATE POLICY tenant_isolation_policy ON attendance_sessions
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON attendance_records;
CREATE POLICY tenant_isolation_policy ON attendance_records
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);