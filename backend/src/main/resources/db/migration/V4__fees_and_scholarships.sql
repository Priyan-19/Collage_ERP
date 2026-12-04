-- V4: Fee Structures, Scholarships/Concessions & Student Fee Invoices

CREATE TABLE IF NOT EXISTS fee_structures (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id  UUID           NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    program_id  UUID           NOT NULL REFERENCES programs(id) ON DELETE CASCADE,
    batch_id    UUID           NOT NULL REFERENCES batches(id) ON DELETE CASCADE,
    semester_id UUID           NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    fee_head    VARCHAR(30)    NOT NULL CHECK (fee_head IN ('TUITION', 'HOSTEL_MESS', 'EXAM_ARREAR', 'LAB_LIBRARY', 'OTHER')),
    title       VARCHAR(150)   NOT NULL,
    amount      DECIMAL(12, 2) NOT NULL CHECK (amount >= 0),
    due_date    DATE           NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, program_id, batch_id, semester_id, fee_head, title)
);

CREATE TABLE IF NOT EXISTS scholarships (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id       UUID           NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    student_id       UUID           NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    semester_id      UUID           NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    scholarship_type VARCHAR(30)    NOT NULL CHECK (scholarship_type IN ('FIRST_GRADUATE', 'MERIT', 'SC_ST', 'SPORTS', 'MANAGEMENT')),
    title            VARCHAR(150)   NOT NULL,
    discount_type    VARCHAR(20)    NOT NULL CHECK (discount_type IN ('FIXED', 'PERCENTAGE')),
    discount_value   DECIMAL(12, 2) NOT NULL CHECK (discount_value >= 0),
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, student_id, semester_id, scholarship_type)
);

CREATE TABLE IF NOT EXISTS student_fee_invoices (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id           UUID           NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    invoice_number       VARCHAR(50)    NOT NULL,
    student_id           UUID           NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    semester_id          UUID           NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    gross_amount         DECIMAL(12, 2) NOT NULL CHECK (gross_amount >= 0),
    scholarship_discount DECIMAL(12, 2) NOT NULL DEFAULT 0.00 CHECK (scholarship_discount >= 0),
    net_amount           DECIMAL(12, 2) NOT NULL CHECK (net_amount >= 0),
    paid_amount          DECIMAL(12, 2) NOT NULL DEFAULT 0.00 CHECK (paid_amount >= 0),
    status               VARCHAR(20)    NOT NULL DEFAULT 'UNPAID' CHECK (status IN ('UNPAID', 'PARTIAL', 'PAID', 'OVERDUE')),
    due_date             DATE           NOT NULL,
    line_items_json      TEXT,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, student_id, semester_id),
    UNIQUE (college_id, invoice_number)
);

CREATE INDEX IF NOT EXISTS idx_fee_invoices_student_sem
    ON student_fee_invoices (college_id, semester_id, status);

GRANT SELECT, INSERT, UPDATE, DELETE ON fee_structures, scholarships, student_fee_invoices TO erp_app;

ALTER TABLE fee_structures ENABLE ROW LEVEL SECURITY;
ALTER TABLE scholarships ENABLE ROW LEVEL SECURITY;
ALTER TABLE student_fee_invoices ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON fee_structures;
CREATE POLICY tenant_isolation_policy ON fee_structures
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON scholarships;
CREATE POLICY tenant_isolation_policy ON scholarships
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON student_fee_invoices;
CREATE POLICY tenant_isolation_policy ON student_fee_invoices
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);