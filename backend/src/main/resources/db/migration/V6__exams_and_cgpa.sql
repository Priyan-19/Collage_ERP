-- V6: Exam Sessions, Marks, Credit-Weighted GPA/CGPA & CoE Publish Gate

CREATE TABLE IF NOT EXISTS exam_sessions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    semester_id     UUID         NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    course_id       UUID         NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    exam_type       VARCHAR(20)  NOT NULL CHECK (exam_type IN ('CIA_1', 'CIA_2', 'MODEL', 'LAB', 'END_SEM')),
    title           VARCHAR(150) NOT NULL,
    max_marks       DECIMAL(6,2) NOT NULL CHECK (max_marks > 0),
    pass_marks      DECIMAL(6,2) NOT NULL CHECK (pass_marks >= 0),
    status          VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'VERIFIED', 'PUBLISHED')),
    published_by    UUID         REFERENCES users(id),
    published_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, semester_id, course_id, exam_type)
);

CREATE TABLE IF NOT EXISTS exam_marks (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    exam_session_id UUID         NOT NULL REFERENCES exam_sessions(id) ON DELETE CASCADE,
    student_id      UUID         NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    marks_obtained  DECIMAL(6,2) NOT NULL CHECK (marks_obtained >= 0),
    is_absent       BOOLEAN      NOT NULL DEFAULT FALSE,
    grade_letter    VARCHAR(5),
    grade_point     DECIMAL(4,2),
    is_arrear       BOOLEAN      NOT NULL DEFAULT FALSE,
    remarks         VARCHAR(255),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, exam_session_id, student_id)
);

CREATE TABLE IF NOT EXISTS student_cgpa_summary (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id         UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    student_id         UUID         NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    semester_id        UUID         NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    total_credits      DECIMAL(6,1) NOT NULL DEFAULT 0.0,
    earned_credits     DECIMAL(6,1) NOT NULL DEFAULT 0.0,
    sgpa               DECIMAL(4,2) NOT NULL DEFAULT 0.00,
    cgpa               DECIMAL(4,2) NOT NULL DEFAULT 0.00,
    active_arrears     INT          NOT NULL DEFAULT 0,
    calculated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, student_id, semester_id)
);

CREATE INDEX IF NOT EXISTS idx_exam_marks_student ON exam_marks (college_id, student_id);
CREATE INDEX IF NOT EXISTS idx_cgpa_student ON student_cgpa_summary (college_id, student_id);

GRANT SELECT, INSERT, UPDATE, DELETE ON exam_sessions, exam_marks, student_cgpa_summary TO erp_app;

ALTER TABLE exam_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE exam_marks ENABLE ROW LEVEL SECURITY;
ALTER TABLE student_cgpa_summary ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON exam_sessions;
CREATE POLICY tenant_isolation_policy ON exam_sessions
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON exam_marks;
CREATE POLICY tenant_isolation_policy ON exam_marks
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON student_cgpa_summary;
CREATE POLICY tenant_isolation_policy ON student_cgpa_summary
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);