-- V1: Core Multi-Tenant Root, Academic Hierarchy, and Identity Tables

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. Multi-Tenant Root
CREATE TABLE colleges (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code          VARCHAR(20)  NOT NULL UNIQUE,
    name          VARCHAR(255) NOT NULL,
    logo_url      TEXT,
    primary_color VARCHAR(10)  NOT NULL DEFAULT '#1E3A8A',
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. Academic Hierarchy
CREATE TABLE programs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    code            VARCHAR(20) NOT NULL,
    name            VARCHAR(150) NOT NULL,
    duration_years  SMALLINT    NOT NULL CHECK (duration_years > 0),
    total_semesters SMALLINT    NOT NULL CHECK (total_semesters > 0),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, code)
);

CREATE TABLE departments (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id  UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    program_id  UUID         NOT NULL REFERENCES programs(id) ON DELETE RESTRICT,
    code        VARCHAR(20)  NOT NULL,
    name        VARCHAR(150) NOT NULL,
    hod_user_id UUID,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, program_id, code)
);

CREATE TABLE batches (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id       UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    program_id       UUID        NOT NULL REFERENCES programs(id) ON DELETE RESTRICT,
    name             VARCHAR(50) NOT NULL,
    start_year       INT         NOT NULL CHECK (start_year >= 2000),
    end_year         INT         NOT NULL CHECK (end_year >= start_year),
    current_semester INT         NOT NULL DEFAULT 1 CHECK (current_semester >= 1),
    is_active        BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, program_id, name)
);

CREATE TABLE semesters (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    batch_id        UUID        NOT NULL REFERENCES batches(id) ON DELETE CASCADE,
    semester_number INT         NOT NULL CHECK (semester_number BETWEEN 1 AND 12),
    label           VARCHAR(50) NOT NULL,
    start_date      DATE,
    end_date        DATE,
    is_current      BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, batch_id, semester_number),
    CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date)
);

CREATE TABLE courses (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    department_id   UUID         NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    semester_number INT          NOT NULL CHECK (semester_number BETWEEN 1 AND 12),
    course_code     VARCHAR(20)  NOT NULL,
    course_name     VARCHAR(200) NOT NULL,
    credits         DECIMAL(3,1) NOT NULL CHECK (credits >= 0),
    course_type     VARCHAR(20)  NOT NULL DEFAULT 'CORE' CHECK (course_type IN ('CORE', 'LAB', 'ELECTIVE')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, department_id, semester_number, course_code)
);

-- 3. Identities & Parent-Ward Linkage
CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id    UUID         REFERENCES colleges(id) ON DELETE CASCADE,
    role          VARCHAR(30)  NOT NULL CHECK (
        role IN ('SUPER_ADMIN', 'COLLEGE_ADMIN', 'COE', 'HOD', 'FACULTY', 'ACCOUNTS', 'PARENT')
    ),
    full_name     VARCHAR(150) NOT NULL,
    phone         VARCHAR(20),
    email         VARCHAR(150),
    password_hash TEXT,
    fcm_token     TEXT,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_users_super_admin_college CHECK (
        (role = 'SUPER_ADMIN' AND college_id IS NULL)
        OR (role <> 'SUPER_ADMIN' AND college_id IS NOT NULL)
    )
);

CREATE UNIQUE INDEX uq_users_college_phone
    ON users (college_id, phone)
    WHERE phone IS NOT NULL AND college_id IS NOT NULL;

CREATE UNIQUE INDEX uq_users_college_email
    ON users (college_id, email)
    WHERE email IS NOT NULL AND college_id IS NOT NULL;

CREATE UNIQUE INDEX uq_users_super_admin_email
    ON users (email)
    WHERE role = 'SUPER_ADMIN' AND email IS NOT NULL;

CREATE TABLE parents (
    user_id         UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    college_id      UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    primary_phone   VARCHAR(20) NOT NULL,
    secondary_phone VARCHAR(20),
    occupation      VARCHAR(100),
    address         TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, primary_phone)
);

CREATE TABLE students (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id          UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    reg_no              VARCHAR(50)  NOT NULL,
    roll_no             VARCHAR(50),
    full_name           VARCHAR(150) NOT NULL,
    department_id       UUID         NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    batch_id            UUID         NOT NULL REFERENCES batches(id) ON DELETE RESTRICT,
    current_semester_id UUID         NOT NULL REFERENCES semesters(id) ON DELETE RESTRICT,
    section             VARCHAR(10)  NOT NULL,
    mentor_user_id      UUID         REFERENCES users(id) ON DELETE SET NULL,
    access_status       VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (access_status IN ('ACTIVE', 'RESTRICTED')),
    restriction_reason  TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, reg_no)
);

CREATE TABLE student_parent_map (
    college_id     UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    parent_user_id UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    student_id     UUID        NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    relationship   VARCHAR(30) NOT NULL DEFAULT 'GUARDIAN' CHECK (relationship IN ('FATHER', 'MOTHER', 'GUARDIAN')),
    is_primary     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (parent_user_id, student_id)
);

CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id  UUID         REFERENCES colleges(id) ON DELETE CASCADE,
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL UNIQUE,
    device_info TEXT,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Deferred FK from departments.hod_user_id -> users.id
ALTER TABLE departments
    ADD CONSTRAINT fk_departments_hod_user
    FOREIGN KEY (hod_user_id) REFERENCES users(id) ON DELETE SET NULL;


-- V2: Composite Performance Indexes, Role Grants, and Strict Tenant RLS Policies

-- 1. Composite B-Tree Indexes
CREATE INDEX idx_students_college_reg
    ON students (college_id, reg_no);

CREATE INDEX idx_students_roster
    ON students (college_id, department_id, batch_id, section);

CREATE INDEX idx_users_college_phone
    ON users (college_id, phone)
    WHERE phone IS NOT NULL;

CREATE INDEX idx_parents_college_phone
    ON parents (college_id, primary_phone);

CREATE INDEX idx_spm_college_parent
    ON student_parent_map (college_id, parent_user_id);

CREATE INDEX idx_refresh_tokens_active_user
    ON refresh_tokens (college_id, user_id)
    WHERE revoked_at IS NULL;

-- 2. Runtime Role Permissions (erp_app)
GRANT USAGE ON SCHEMA public TO erp_app;
GRANT SELECT ON colleges TO erp_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON
    programs,
    departments,
    batches,
    semesters,
    courses,
    users,
    parents,
    students,
    student_parent_map,
    refresh_tokens
TO erp_app;

-- 3. Strict PostgreSQL Row-Level Security (RLS)
-- When app.current_college_id is unset/empty, NULLIF returns NULL, blocking all reads/writes.
-- SUPER_ADMIN rows (users.college_id IS NULL) also remain invisible to tenant-scoped requests.
DO $$
DECLARE
    tbl TEXT;
    tenant_tables TEXT[] := ARRAY[
        'programs',
        'departments',
        'batches',
        'semesters',
        'courses',
        'users',
        'parents',
        'students',
        'student_parent_map',
        'refresh_tokens'
    ];
BEGIN
    FOREACH tbl IN ARRAY tenant_tables LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', tbl);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', tbl);
        EXECUTE format('DROP POLICY IF EXISTS tenant_isolation_policy ON %I', tbl);
        EXECUTE format(
            'CREATE POLICY tenant_isolation_policy ON %I '
            'USING (college_id = NULLIF(current_setting(''app.current_college_id'', true), '''')::uuid) '
            'WITH CHECK (college_id = NULLIF(current_setting(''app.current_college_id'', true), '''')::uuid)',
            tbl
        );
    END LOOP;
END
$$;

-- V2.1: Scoped SuperAdmin Auth & Refresh Token Functions Under Strict RLS

-- Allow SUPER_ADMIN rows (college_id IS NULL) ONLY when explicitly invoked inside
-- our SECURITY DEFINER functions below (never during normal tenant queries).
DROP POLICY IF EXISTS super_admin_auth_scope_policy ON users;
CREATE POLICY super_admin_auth_scope_policy ON users
    FOR SELECT
    USING (
        current_setting('app.super_admin_auth_scope', true) = 'on'
        AND role = 'SUPER_ADMIN'
        AND college_id IS NULL
    );

DROP POLICY IF EXISTS super_admin_refresh_scope_policy ON refresh_tokens;
CREATE POLICY super_admin_refresh_scope_policy ON refresh_tokens
    USING (
        current_setting('app.super_admin_auth_scope', true) = 'on'
        AND college_id IS NULL
    )
    WITH CHECK (
        current_setting('app.super_admin_auth_scope', true) = 'on'
        AND college_id IS NULL
    );

CREATE OR REPLACE FUNCTION find_super_admin_by_email(p_email TEXT)
RETURNS TABLE (
    id            UUID,
    full_name     VARCHAR(150),
    email         VARCHAR(150),
    password_hash TEXT,
    is_active     BOOLEAN
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
BEGIN
    PERFORM set_config('app.super_admin_auth_scope', 'on', true);
    RETURN QUERY
    SELECT u.id, u.full_name, u.email, u.password_hash, u.is_active
    FROM users u
    WHERE u.role = 'SUPER_ADMIN'
      AND u.college_id IS NULL
      AND LOWER(u.email) = LOWER(p_email)
    LIMIT 1;
    PERFORM set_config('app.super_admin_auth_scope', '', true);
END;
$$;

CREATE OR REPLACE FUNCTION insert_super_admin_refresh_token(
    p_user_id     UUID,
    p_token_hash  VARCHAR(128),
    p_device_info TEXT,
    p_expires_at  TIMESTAMPTZ
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_id UUID;
BEGIN
    PERFORM set_config('app.super_admin_auth_scope', 'on', true);
    INSERT INTO refresh_tokens (college_id, user_id, token_hash, device_info, expires_at)
    VALUES (NULL, p_user_id, p_token_hash, p_device_info, p_expires_at)
    RETURNING refresh_tokens.id INTO v_id;
    PERFORM set_config('app.super_admin_auth_scope', '', true);
    RETURN v_id;
END;
$$;

CREATE OR REPLACE FUNCTION find_super_admin_refresh_token(p_token_hash VARCHAR(128))
RETURNS TABLE (
    id         UUID,
    user_id    UUID,
    email      VARCHAR(150),
    full_name  VARCHAR(150),
    is_active  BOOLEAN,
    expires_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
BEGIN
    PERFORM set_config('app.super_admin_auth_scope', 'on', true);
    RETURN QUERY
    SELECT rt.id, rt.user_id, u.email, u.full_name, u.is_active, rt.expires_at, rt.revoked_at
    FROM refresh_tokens rt
    JOIN users u ON u.id = rt.user_id
    WHERE rt.token_hash = p_token_hash
      AND rt.college_id IS NULL
      AND u.role = 'SUPER_ADMIN'
    LIMIT 1;
    PERFORM set_config('app.super_admin_auth_scope', '', true);
END;
$$;

CREATE OR REPLACE FUNCTION revoke_super_admin_refresh_token(p_token_hash VARCHAR(128))
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_updated INT;
BEGIN
    PERFORM set_config('app.super_admin_auth_scope', 'on', true);
    UPDATE refresh_tokens
    SET revoked_at = NOW()
    WHERE token_hash = p_token_hash
      AND college_id IS NULL
      AND revoked_at IS NULL;
    GET DIAGNOSTICS v_updated = ROW_COUNT;
    PERFORM set_config('app.super_admin_auth_scope', '', true);
    RETURN v_updated > 0;
END;
$$;

CREATE OR REPLACE FUNCTION revoke_all_super_admin_refresh_tokens(p_user_id UUID)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
BEGIN
    PERFORM set_config('app.super_admin_auth_scope', 'on', true);
    UPDATE refresh_tokens
    SET revoked_at = NOW()
    WHERE user_id = p_user_id
      AND college_id IS NULL
      AND revoked_at IS NULL;
    PERFORM set_config('app.super_admin_auth_scope', '', true);
END;
$$;

REVOKE ALL ON FUNCTION find_super_admin_by_email(TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION insert_super_admin_refresh_token(UUID, VARCHAR, TEXT, TIMESTAMPTZ) FROM PUBLIC;
REVOKE ALL ON FUNCTION find_super_admin_refresh_token(VARCHAR) FROM PUBLIC;
REVOKE ALL ON FUNCTION revoke_super_admin_refresh_token(VARCHAR) FROM PUBLIC;
REVOKE ALL ON FUNCTION revoke_all_super_admin_refresh_tokens(UUID) FROM PUBLIC;

GRANT EXECUTE ON FUNCTION find_super_admin_by_email(TEXT) TO erp_app;
GRANT EXECUTE ON FUNCTION insert_super_admin_refresh_token(UUID, VARCHAR, TEXT, TIMESTAMPTZ) TO erp_app;
GRANT EXECUTE ON FUNCTION find_super_admin_refresh_token(VARCHAR) TO erp_app;
GRANT EXECUTE ON FUNCTION revoke_super_admin_refresh_token(VARCHAR) TO erp_app;
GRANT EXECUTE ON FUNCTION revoke_all_super_admin_refresh_tokens(UUID) TO erp_app;
-- V2.2: College Branding Grants & Atomic SuperAdmin College Onboarding

GRANT UPDATE (name, logo_url, primary_color, updated_at) ON colleges TO erp_app;

CREATE OR REPLACE FUNCTION create_college_with_admin(
    p_code          VARCHAR(20),
    p_name          VARCHAR(255),
    p_primary_color VARCHAR(10),
    p_admin_name    VARCHAR(150),
    p_admin_email   VARCHAR(150),
    p_admin_pw_hash TEXT
)
RETURNS TABLE (
    college_id    UUID,
    college_code  VARCHAR(20),
    college_name  VARCHAR(255),
    primary_color VARCHAR(10),
    admin_user_id UUID
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_college_id UUID;
    v_admin_id   UUID;
    v_prev_ten   TEXT;
BEGIN
    v_prev_ten := current_setting('app.current_college_id', true);

    INSERT INTO colleges (code, name, primary_color)
    VALUES (UPPER(TRIM(p_code)), TRIM(p_name), COALESCE(NULLIF(TRIM(p_primary_color), ''), '#1E3A8A'))
    RETURNING id INTO v_college_id;

    -- Scope transaction temporarily to the newly created college so users RLS WITH CHECK passes
    PERFORM set_config('app.current_college_id', v_college_id::text, true);

    INSERT INTO users (college_id, role, full_name, email, password_hash)
    VALUES (v_college_id, 'COLLEGE_ADMIN', TRIM(p_admin_name), LOWER(TRIM(p_admin_email)), p_admin_pw_hash)
    RETURNING id INTO v_admin_id;

    PERFORM set_config('app.current_college_id', COALESCE(v_prev_ten, ''), true);

    RETURN QUERY
    SELECT c.id, c.code, c.name, c.primary_color, v_admin_id
    FROM colleges c
    WHERE c.id = v_college_id;
END;
$$;

REVOKE ALL ON FUNCTION create_college_with_admin(VARCHAR, VARCHAR, VARCHAR, VARCHAR, VARCHAR, TEXT) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION create_college_with_admin(VARCHAR, VARCHAR, VARCHAR, VARCHAR, VARCHAR, TEXT) TO erp_app;
-- V2.3: SuperAdmin College Deletion Function & Grants

CREATE OR REPLACE FUNCTION delete_college(p_college_id UUID)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
BEGIN
    DELETE FROM colleges WHERE id = p_college_id;
    RETURN FOUND;
END;
$$;

GRANT EXECUTE ON FUNCTION delete_college(UUID) TO erp_app;


ALTER TABLE users ADD COLUMN IF NOT EXISTS department_id UUID REFERENCES departments(id) ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS idx_users_college_dept ON users (college_id, department_id) WHERE department_id IS NOT NULL;
-- V8: Student Elective Allocations per Semester

CREATE TABLE IF NOT EXISTS student_electives (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id  UUID NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    student_id  UUID NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    course_id   UUID NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    semester_id UUID NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, student_id, course_id, semester_id)
);

CREATE INDEX IF NOT EXISTS idx_student_electives_lookup
    ON student_electives (college_id, semester_id, course_id);

GRANT SELECT, INSERT, UPDATE, DELETE ON student_electives TO erp_app;

ALTER TABLE student_electives ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON student_electives;
CREATE POLICY tenant_isolation_policy ON student_electives
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);
-- V9: Timetable Slots & Academic Calendar Events

CREATE TABLE IF NOT EXISTS timetable_slots (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID        NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    department_id   UUID        NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    batch_id        UUID        NOT NULL REFERENCES batches(id) ON DELETE CASCADE,
    semester_id     UUID        NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    section         VARCHAR(10) NOT NULL DEFAULT 'A',
    day_of_week     VARCHAR(10) NOT NULL CHECK (day_of_week IN ('MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT')),
    period_number   INT         NOT NULL CHECK (period_number BETWEEN 1 AND 8),
    course_id       UUID        NOT NULL REFERENCES courses(id) ON DELETE RESTRICT,
    faculty_user_id UUID        REFERENCES users(id) ON DELETE SET NULL,
    room_code       VARCHAR(30),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (college_id, department_id, batch_id, semester_id, section, day_of_week, period_number)
);

CREATE INDEX IF NOT EXISTS idx_timetable_faculty_slot
    ON timetable_slots (college_id, faculty_user_id, day_of_week, period_number)
    WHERE faculty_user_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS academic_calendar_events (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    event_type      VARCHAR(30)  NOT NULL CHECK (event_type IN ('HOLIDAY', 'CIA_EXAM', 'SYMPOSIUM', 'ACADEMIC', 'OTHER')),
    start_date      DATE         NOT NULL,
    end_date        DATE         NOT NULL,
    description     TEXT,
    attachment_key  TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CHECK (end_date >= start_date)
);

CREATE INDEX IF NOT EXISTS idx_calendar_college_dates
    ON academic_calendar_events (college_id, start_date, end_date);

GRANT SELECT, INSERT, UPDATE, DELETE ON timetable_slots, academic_calendar_events TO erp_app;

ALTER TABLE timetable_slots ENABLE ROW LEVEL SECURITY;
ALTER TABLE academic_calendar_events ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON timetable_slots;
CREATE POLICY tenant_isolation_policy ON timetable_slots
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON academic_calendar_events;
CREATE POLICY tenant_isolation_policy ON academic_calendar_events
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);
-- V10: Circulars & Faculty Course Assignments

CREATE TABLE IF NOT EXISTS circulars (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id           UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    title                VARCHAR(200) NOT NULL,
    content              TEXT         NOT NULL,
    category             VARCHAR(30)  NOT NULL DEFAULT 'GENERAL'
                         CHECK (category IN ('GENERAL', 'EXAM', 'PLACEMENT', 'EVENT', 'URGENT')),
    target_audience      VARCHAR(30)  NOT NULL DEFAULT 'ALL_CAMPUS'
                         CHECK (target_audience IN ('ALL_CAMPUS', 'DEPARTMENT', 'BATCH_SEM', 'PLACEMENT_CELL')),
    target_department_id UUID         REFERENCES departments(id) ON DELETE SET NULL,
    target_batch_id      UUID         REFERENCES batches(id) ON DELETE SET NULL,
    target_semester_id   UUID         REFERENCES semesters(id) ON DELETE SET NULL,
    attachment_key       TEXT,
    published_by_user_id UUID         REFERENCES users(id) ON DELETE SET NULL,
    is_pinned            BOOLEAN      NOT NULL DEFAULT FALSE,
    published_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_circulars_college_feed
    ON circulars (college_id, is_pinned DESC, published_at DESC);

CREATE TABLE IF NOT EXISTS course_assignments (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    college_id      UUID         NOT NULL REFERENCES colleges(id) ON DELETE CASCADE,
    course_id       UUID         NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    semester_id     UUID         NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    faculty_user_id UUID         REFERENCES users(id) ON DELETE SET NULL,
    title           VARCHAR(200) NOT NULL,
    description     TEXT         NOT NULL,
    due_date        DATE,
    max_marks       INT          CHECK (max_marks IS NULL OR max_marks >= 0),
    attachment_key  TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_assignments_course_sem
    ON course_assignments (college_id, course_id, semester_id, created_at DESC);

GRANT SELECT, INSERT, UPDATE, DELETE ON circulars, course_assignments TO erp_app;

ALTER TABLE circulars ENABLE ROW LEVEL SECURITY;
ALTER TABLE course_assignments ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_policy ON circulars;
CREATE POLICY tenant_isolation_policy ON circulars
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);

DROP POLICY IF EXISTS tenant_isolation_policy ON course_assignments;
CREATE POLICY tenant_isolation_policy ON course_assignments
    USING (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid)
    WITH CHECK (college_id = NULLIF(current_setting('app.current_college_id', true), '')::uuid);
    
