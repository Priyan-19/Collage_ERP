-- V8: Library Loans & Parent Grievance Desk

CREATE TABLE IF NOT EXISTS library_loans (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id  UUID           NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    student_id  UUID           NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    book_title  VARCHAR(200)   NOT NULL,
    book_isbn   VARCHAR(40),
    issued_date DATE           NOT NULL DEFAULT CURRENT_DATE,
    due_date    DATE           NOT NULL,
    returned_at TIMESTAMPTZ,
    fine_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00 CHECK (fine_amount >= 0),
    status      VARCHAR(20)    NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED', 'RETURNED', 'OVERDUE')),
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS grievance_tickets (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id         UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    student_id         UUID         REFERENCES students(id) ON DELETE CASCADE,
    raised_by_user_id  UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category           VARCHAR(30)  NOT NULL CHECK (category IN ('ACADEMIC', 'ATTENDANCE', 'FEES', 'TRANSPORT', 'HOSTEL', 'OTHER')),
    subject            VARCHAR(150) NOT NULL,
    description        TEXT         NOT NULL,
    status             VARCHAR(20)  NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    assigned_to_user_id UUID        REFERENCES users(id) ON DELETE SET NULL,
    resolution_notes   TEXT,
    resolved_at        TIMESTAMPTZ,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_library_loans_student
    ON library_loans (college_id, student_id, status);

CREATE INDEX IF NOT EXISTS idx_grievance_tickets_college
    ON grievance_tickets (college_id, status, created_at DESC);

GRANT SELECT, INSERT, UPDATE, DELETE ON library_loans, grievance_tickets TO erp_app;

ALTER TABLE library_loans ENABLE ROW LEVEL SECURITY;
ALTER TABLE grievance_tickets ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON library_loans;
CREATE POLICY tenant_isolation_policy ON library_loans
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON grievance_tickets;
CREATE POLICY tenant_isolation_policy ON grievance_tickets
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);
