-- Parallel Day-1 Verification Suite: Schema, Role Privileges, RLS Isolation & Constraints
-- Runs inside a rolled-back transaction so the database remains clean after verification.

BEGIN;

-- Test 1: Schema & RLS flags verification
DO $$
DECLARE
    missing_tables INT;
    rls_disabled   INT;
BEGIN
    SELECT COUNT(*) INTO missing_tables
    FROM (VALUES
        ('colleges'), ('programs'), ('departments'), ('batches'), ('semesters'),
        ('courses'), ('users'), ('parents'), ('students'), ('student_parent_map'), ('refresh_tokens')
    ) AS expected(name)
    WHERE NOT EXISTS (
        SELECT 1 FROM pg_tables WHERE schemaname = 'public' AND tablename = expected.name
    );

    IF missing_tables <> 0 THEN
        RAISE EXCEPTION 'TEST 1 FAILED: % expected V1 tables are missing', missing_tables;
    END IF;

    SELECT COUNT(*) INTO rls_disabled
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public'
      AND c.relname IN (
          'programs', 'departments', 'batches', 'semesters', 'courses',
          'users', 'parents', 'students', 'student_parent_map', 'refresh_tokens'
      )
      AND (NOT c.relrowsecurity OR NOT c.relforcerowsecurity);

    IF rls_disabled <> 0 THEN
        RAISE EXCEPTION 'TEST 1 FAILED: % tenant tables lack ENABLE + FORCE RLS', rls_disabled;
    END IF;

    RAISE NOTICE 'TEST 1 PASSED: All 11 V1 tables exist and all 10 tenant tables have FORCE RLS enabled.';
END $$;

-- Test 2: Privilege boundary verification for erp_app
DO $$
DECLARE
    is_super      BOOLEAN;
    can_bypass    BOOLEAN;
BEGIN
    SELECT rolsuper, rolbypassrls INTO is_super, can_bypass
    FROM pg_roles
    WHERE rolname = 'erp_app';

    IF is_super IS NULL THEN
        RAISE EXCEPTION 'TEST 2 FAILED: Role erp_app does not exist';
    END IF;

    IF is_super OR can_bypass THEN
        RAISE EXCEPTION 'TEST 2 FAILED: erp_app has elevated privileges (rolsuper=%, rolbypassrls=%)', is_super, can_bypass;
    END IF;

    RAISE NOTICE 'TEST 2 PASSED: Role erp_app is NOSUPERUSER and NOBYPASSRLS.';
END $$;

-- Seed two isolated colleges + a SUPER_ADMIN user as erp_admin (superuser bypasses RLS for seeding)
DO $$
DECLARE
    col_a UUID := '11111111-1111-1111-1111-111111111111';
    col_b UUID := '22222222-2222-2222-2222-222222222222';
    prog_a UUID := '11111111-aaaa-1111-1111-111111111111';
    prog_b UUID := '22222222-bbbb-2222-2222-222222222222';
    dept_a UUID := '11111111-aaaa-2222-1111-111111111111';
    dept_b UUID := '22222222-bbbb-3333-2222-222222222222';
    batch_a UUID := '11111111-aaaa-3333-1111-111111111111';
    batch_b UUID := '22222222-bbbb-4444-2222-222222222222';
    sem_a UUID := '11111111-aaaa-4444-1111-111111111111';
    sem_b UUID := '22222222-bbbb-5555-2222-222222222222';
BEGIN
    INSERT INTO colleges (id, code, name) VALUES
        (col_a, 'COL_A', 'Alpha Engineering College'),
        (col_b, 'COL_B', 'Beta Arts & Science College');

    INSERT INTO programs (id, college_id, code, name, duration_years, total_semesters) VALUES
        (prog_a, col_a, 'BE', 'Bachelor of Engineering', 4, 8),
        (prog_b, col_b, 'BSC', 'Bachelor of Science', 3, 6);

    INSERT INTO departments (id, college_id, program_id, code, name) VALUES
        (dept_a, col_a, prog_a, 'CSE', 'Computer Science'),
        (dept_b, col_b, prog_b, 'CS', 'Computer Science');

    INSERT INTO batches (id, college_id, program_id, name, start_year, end_year, current_semester) VALUES
        (batch_a, col_a, prog_a, '2024-2028', 2024, 2028, 3),
        (batch_b, col_b, prog_b, '2024-2027', 2024, 2027, 3);

    INSERT INTO semesters (id, college_id, batch_id, semester_number, label, is_current) VALUES
        (sem_a, col_a, batch_a, 3, 'Semester 3', TRUE),
        (sem_b, col_b, batch_b, 3, 'Semester 3', TRUE);

    -- SUPER_ADMIN (college_id IS NULL) + tenant users
    INSERT INTO users (id, college_id, role, full_name, email) VALUES
        ('99999999-9999-9999-9999-999999999999', NULL, 'SUPER_ADMIN', 'SaaS Owner', 'owner@erp.local'),
        ('11111111-1111-0000-0000-000000000001', col_a, 'PARENT', 'Parent A', NULL),
        ('22222222-2222-0000-0000-000000000002', col_b, 'PARENT', 'Parent B', NULL);

    -- Test 6a: Same reg_no allowed across different colleges
    INSERT INTO students (college_id, reg_no, full_name, department_id, batch_id, current_semester_id, section) VALUES
        (col_a, '24CS001', 'Karthik A', dept_a, batch_a, sem_a, 'A'),
        (col_b, '24CS001', 'Priya B', dept_b, batch_b, sem_b, 'A');
END $$;

-- Test 6b: Unique & CHECK constraints (duplicate reg_no in same college & SUPER_ADMIN check)
DO $$
DECLARE
    col_a   UUID := '11111111-1111-1111-1111-111111111111';
    dept_a  UUID := '11111111-aaaa-2222-1111-111111111111';
    batch_a UUID := '11111111-aaaa-3333-1111-111111111111';
    sem_a   UUID := '11111111-aaaa-4444-1111-111111111111';
BEGIN
    BEGIN
        INSERT INTO students (college_id, reg_no, full_name, department_id, batch_id, current_semester_id, section)
        VALUES (col_a, '24CS001', 'Duplicate Student', dept_a, batch_a, sem_a, 'A');
        RAISE EXCEPTION 'TEST 6 FAILED: Duplicate (college_id, reg_no) should have been rejected';
    EXCEPTION WHEN unique_violation THEN
        NULL;
    END;

    BEGIN
        INSERT INTO users (college_id, role, full_name, email)
        VALUES (NULL, 'COLLEGE_ADMIN', 'Invalid Null College Admin', 'bad@erp.local');
        RAISE EXCEPTION 'TEST 6 FAILED: Non-SUPER_ADMIN with NULL college_id should have been rejected';
    EXCEPTION WHEN check_violation THEN
        NULL;
    END;

    BEGIN
        INSERT INTO users (college_id, role, full_name, email)
        VALUES (col_a, 'SUPER_ADMIN', 'Invalid Scoped SuperAdmin', 'badsuper@erp.local');
        RAISE EXCEPTION 'TEST 6 FAILED: SUPER_ADMIN with non-NULL college_id should have been rejected';
    EXCEPTION WHEN check_violation THEN
        NULL;
    END;

    RAISE NOTICE 'TEST 6 PASSED: Unique (college_id, reg_no) and SUPER_ADMIN college_id CHECK constraints enforced.';
END $$;

-- Switch to runtime non-superuser role erp_app for RLS tests 3, 4, 5
SET LOCAL ROLE erp_app;

-- Test 3: Cross-tenant read isolation (including SUPER_ADMIN invisibility)
DO $$
DECLARE
    col_a        UUID := '11111111-1111-1111-1111-111111111111';
    student_cnt  INT;
    other_cnt    INT;
    user_cnt     INT;
    super_cnt    INT;
BEGIN
    PERFORM set_config('app.current_college_id', col_a::text, true);

    SELECT COUNT(*) INTO student_cnt FROM students;
    SELECT COUNT(*) INTO other_cnt FROM students WHERE college_id <> col_a;
    SELECT COUNT(*) INTO user_cnt FROM users;
    SELECT COUNT(*) INTO super_cnt FROM users WHERE role = 'SUPER_ADMIN';

    IF student_cnt <> 1 OR other_cnt <> 0 THEN
        RAISE EXCEPTION 'TEST 3 FAILED: Expected 1 College A student and 0 others, got %, %', student_cnt, other_cnt;
    END IF;

    IF user_cnt <> 1 OR super_cnt <> 0 THEN
        RAISE EXCEPTION 'TEST 3 FAILED: Expected 1 College A user and 0 SUPER_ADMIN rows, got %, %', user_cnt, super_cnt;
    END IF;

    RAISE NOTICE 'TEST 3 PASSED: College A sees only its own rows; College B and SUPER_ADMIN rows are invisible.';
END $$;

-- Test 4: Cross-tenant write protection (RLS WITH CHECK blocks College B insert under College A context)
DO $$
DECLARE
    col_a   UUID := '11111111-1111-1111-1111-111111111111';
    col_b   UUID := '22222222-2222-2222-2222-222222222222';
    dept_b  UUID := '22222222-bbbb-3333-2222-222222222222';
    batch_b UUID := '22222222-bbbb-4444-2222-222222222222';
    sem_b   UUID := '22222222-bbbb-5555-2222-222222222222';
BEGIN
    PERFORM set_config('app.current_college_id', col_a::text, true);

    BEGIN
        INSERT INTO students (college_id, reg_no, full_name, department_id, batch_id, current_semester_id, section)
        VALUES (col_b, '24CS999', 'Cross Tenant Attempt', dept_b, batch_b, sem_b, 'A');
        RAISE EXCEPTION 'TEST 4 FAILED: Cross-tenant INSERT should have been blocked by RLS';
    EXCEPTION WHEN insufficient_privilege THEN
        NULL;
    END;

    RAISE NOTICE 'TEST 4 PASSED: Cross-tenant INSERT blocked by RLS WITH CHECK (SQLSTATE 42501).';
END $$;

-- Test 5: Unset / empty tenant context fail-closed test
DO $$
DECLARE
    student_cnt INT;
    user_cnt    INT;
BEGIN
    PERFORM set_config('app.current_college_id', '', true);

    SELECT COUNT(*) INTO student_cnt FROM students;
    SELECT COUNT(*) INTO user_cnt FROM users;

    IF student_cnt <> 0 OR user_cnt <> 0 THEN
        RAISE EXCEPTION 'TEST 5 FAILED: Unset tenant context leaked rows (students=%, users=%)', student_cnt, user_cnt;
    END IF;

    RAISE NOTICE 'TEST 5 PASSED: Empty/unset app.current_college_id fails closed (0 rows returned).';
END $$;

ROLLBACK;
