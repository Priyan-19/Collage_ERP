-- ============================================================================
-- ISOLATED QA TEST SEED DATA (College Code: TEST99)
-- Safe to run alongside existing data; uses dedicated 99990000-... UUIDs.
-- Password for all seeded staff accounts: SuperAdmin@123
-- Run as: docker exec -i erp_postgres psql -U erp_admin -d college_erp -f /tmp/seed_test_data.sql
-- ============================================================================

BEGIN;

-- Fixed isolated Tenant ID for QA Testing
-- College: TEST99 (QA Test Institute of Technology)
INSERT INTO colleges (id, code, name, primary_color, status)
VALUES (
    '99990000-0000-4000-8000-000000000001',
    'TEST99',
    'QA Test Institute of Technology',
    '#0f766e',
    'ACTIVE'
)
ON CONFLICT (id) DO NOTHING;

-- Set RLS tenant context for inserts
SELECT set_config('app.current_college_id', '99990000-0000-4000-8000-000000000001', true);

-- 1. Degree Program
INSERT INTO programs (id, college_id, code, name, duration_years, total_semesters)
VALUES (
    '99990000-0000-4000-8000-000000000010',
    '99990000-0000-4000-8000-000000000001',
    'B.E',
    'Bachelor of Engineering',
    4,
    8
)
ON CONFLICT (id) DO NOTHING;

-- 2. Departments (CSE & ECE)
INSERT INTO departments (id, college_id, program_id, code, name)
VALUES
    ('99990000-0000-4000-8000-000000000020', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000010', 'CSE', 'Computer Science and Engineering'),
    ('99990000-0000-4000-8000-000000000021', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000010', 'ECE', 'Electronics and Communication Engineering')
ON CONFLICT (id) DO NOTHING;

-- 3. Batch & Current Semester
INSERT INTO batches (id, college_id, program_id, name, start_year, end_year, current_semester, is_active)
VALUES (
    '99990000-0000-4000-8000-000000000030',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000010',
    '2026-2030',
    2026,
    2030,
    1,
    TRUE
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO semesters (id, college_id, batch_id, semester_number, label, start_date, end_date, is_current)
VALUES (
    '99990000-0000-4000-8000-000000000040',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000030',
    1,
    'Semester 1',
    CURRENT_DATE - INTERVAL '30 days',
    CURRENT_DATE + INTERVAL '90 days',
    TRUE
)
ON CONFLICT (id) DO NOTHING;

-- 4. Users across all Tenant Roles (Password for staff: SuperAdmin@123)
INSERT INTO users (id, college_id, role, full_name, phone, email, password_hash, department_id, is_active)
VALUES
    ('99990000-0000-4000-8000-000000000101', '99990000-0000-4000-8000-000000000001', 'COLLEGE_ADMIN', 'QA College Admin', '9000000001', 'admin@test99.edu.in',    '$2a$10$sgWiON032bjW9EyGrs66leXKNv8A/B9ZUdT6GZ.HEcI/xBU2vm47u', NULL, TRUE),
    ('99990000-0000-4000-8000-000000000102', '99990000-0000-4000-8000-000000000001', 'HOD',           'Dr. QA CSE HOD',   '9000000002', 'hod.cse@test99.edu.in',  '$2a$10$sgWiON032bjW9EyGrs66leXKNv8A/B9ZUdT6GZ.HEcI/xBU2vm47u', '99990000-0000-4000-8000-000000000020', TRUE),
    ('99990000-0000-4000-8000-000000000103', '99990000-0000-4000-8000-000000000001', 'FACULTY',       'Prof. QA Faculty', '9000000003', 'faculty@test99.edu.in',  '$2a$10$sgWiON032bjW9EyGrs66leXKNv8A/B9ZUdT6GZ.HEcI/xBU2vm47u', '99990000-0000-4000-8000-000000000020', TRUE),
    ('99990000-0000-4000-8000-000000000104', '99990000-0000-4000-8000-000000000001', 'COE',           'Dr. QA COE',       '9000000004', 'coe@test99.edu.in',      '$2a$10$sgWiON032bjW9EyGrs66leXKNv8A/B9ZUdT6GZ.HEcI/xBU2vm47u', NULL, TRUE),
    ('99990000-0000-4000-8000-000000000105', '99990000-0000-4000-8000-000000000001', 'ACCOUNTS',      'QA Accounts',      '9000000005', 'accounts@test99.edu.in', '$2a$10$sgWiON032bjW9EyGrs66leXKNv8A/B9ZUdT6GZ.HEcI/xBU2vm47u', NULL, TRUE),
    ('99990000-0000-4000-8000-000000000106', '99990000-0000-4000-8000-000000000001', 'PARENT',        'QA Parent One',    '9999000101', 'parent1@test99.edu.in',  NULL, NULL, TRUE)
ON CONFLICT (id) DO NOTHING;

-- Link HOD to CSE Department
UPDATE departments
SET hod_user_id = '99990000-0000-4000-8000-000000000102'
WHERE id = '99990000-0000-4000-8000-000000000020';

INSERT INTO parents (user_id, college_id, primary_phone, occupation, address)
VALUES (
    '99990000-0000-4000-8000-000000000106',
    '99990000-0000-4000-8000-000000000001',
    '9999000101',
    'Engineer',
    'QA Test Campus Road'
)
ON CONFLICT (user_id) DO NOTHING;

-- 5. Courses (CORE, LAB, ELECTIVE)
INSERT INTO courses (id, college_id, department_id, semester_number, course_code, course_name, credits, course_type)
VALUES
    ('99990000-0000-4000-8000-000000000201', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000020', 1, 'CS101',  'Programming in C',           4.0, 'CORE'),
    ('99990000-0000-4000-8000-000000000202', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000020', 1, 'CS102L', 'C Programming Laboratory',   2.0, 'LAB'),
    ('99990000-0000-4000-8000-000000000203', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000020', 1, 'CS103E', 'IoT Fundamentals',           3.0, 'ELECTIVE')
ON CONFLICT (id) DO NOTHING;

-- 6. Students & Parent Linkages (2 siblings linked to 9999000101 to test Ward Switcher)
INSERT INTO students (id, college_id, reg_no, roll_no, full_name, department_id, batch_id, current_semester_id, section, mentor_user_id, access_status)
VALUES
    ('99990000-0000-4000-8000-000000000301', '99990000-0000-4000-8000-000000000001', 'TEST26CS001', '26CS001', 'Test Student One',   '99990000-0000-4000-8000-000000000020', '99990000-0000-4000-8000-000000000030', '99990000-0000-4000-8000-000000000040', 'A', '99990000-0000-4000-8000-000000000103', 'ACTIVE'),
    ('99990000-0000-4000-8000-000000000302', '99990000-0000-4000-8000-000000000001', 'TEST26CS002', '26CS002', 'Test Student Two',   '99990000-0000-4000-8000-000000000020', '99990000-0000-4000-8000-000000000030', '99990000-0000-4000-8000-000000000040', 'A', '99990000-0000-4000-8000-000000000103', 'ACTIVE'),
    ('99990000-0000-4000-8000-000000000303', '99990000-0000-4000-8000-000000000001', 'TEST26CS003', '26CS003', 'Test Student Three', '99990000-0000-4000-8000-000000000020', '99990000-0000-4000-8000-000000000030', '99990000-0000-4000-8000-000000000040', 'A', '99990000-0000-4000-8000-000000000103', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO student_parent_map (college_id, parent_user_id, student_id, relationship, is_primary)
VALUES
    ('99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000106', '99990000-0000-4000-8000-000000000301', 'FATHER', TRUE),
    ('99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000106', '99990000-0000-4000-8000-000000000302', 'FATHER', FALSE)
ON CONFLICT DO NOTHING;

INSERT INTO student_electives (id, college_id, student_id, course_id, semester_id)
VALUES (
    '99990000-0000-4000-8000-000000000350',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000301',
    '99990000-0000-4000-8000-000000000203',
    '99990000-0000-4000-8000-000000000040'
)
ON CONFLICT (id) DO NOTHING;

-- 7. Timetable, Calendar, Circulars & Assignments
INSERT INTO timetable_slots (id, college_id, department_id, batch_id, semester_id, section, day_of_week, period_number, course_id, faculty_user_id, room_code)
VALUES
    ('99990000-0000-4000-8000-000000000401', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000020', '99990000-0000-4000-8000-000000000030', '99990000-0000-4000-8000-000000000040', 'A', 'MON', 1, '99990000-0000-4000-8000-000000000201', '99990000-0000-4000-8000-000000000103', 'LH-101'),
    ('99990000-0000-4000-8000-000000000402', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000020', '99990000-0000-4000-8000-000000000030', '99990000-0000-4000-8000-000000000040', 'A', 'TUE', 2, '99990000-0000-4000-8000-000000000202', '99990000-0000-4000-8000-000000000103', 'LAB-1')
ON CONFLICT (id) DO NOTHING;

INSERT INTO academic_calendar_events (id, college_id, title, event_type, start_date, end_date, description)
VALUES (
    '99990000-0000-4000-8000-000000000410',
    '99990000-0000-4000-8000-000000000001',
    'QA Semester 1 CIA-1 Exam',
    'CIA_EXAM',
    CURRENT_DATE + INTERVAL '10 days',
    CURRENT_DATE + INTERVAL '14 days',
    'Internal assessment window for QA testing.'
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO circulars (id, college_id, title, content, category, target_audience, published_by_user_id, is_pinned)
VALUES (
    '99990000-0000-4000-8000-000000000420',
    '99990000-0000-4000-8000-000000000001',
    'QA Semester 1 Assessment Schedule',
    'All students are advised to check the CIA-1 timetable.',
    'EXAM',
    'ALL_CAMPUS',
    '99990000-0000-4000-8000-000000000101',
    TRUE
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO course_assignments (id, college_id, course_id, semester_id, faculty_user_id, title, description, due_date, max_marks)
VALUES (
    '99990000-0000-4000-8000-000000000430',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000201',
    '99990000-0000-4000-8000-000000000040',
    '99990000-0000-4000-8000-000000000103',
    'Assignment 1: Control Flow & Loops',
    'Submit C programs covering loops and functions.',
    CURRENT_DATE + INTERVAL '7 days',
    20.00
)
ON CONFLICT (id) DO NOTHING;

-- 8. Attendance Sessions & Records (Student 1 = 50% to test <75% Shortage Monitor)
INSERT INTO attendance_sessions (id, college_id, department_id, batch_id, semester_id, section, course_id, session_date, period_number, faculty_user_id, topic_covered)
VALUES
    ('99990000-0000-4000-8000-000000000501', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000020', '99990000-0000-4000-8000-000000000030', '99990000-0000-4000-8000-000000000040', 'A', '99990000-0000-4000-8000-000000000201', CURRENT_DATE, 1, '99990000-0000-4000-8000-000000000103', 'Introduction to C'),
    ('99990000-0000-4000-8000-000000000502', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000020', '99990000-0000-4000-8000-000000000030', '99990000-0000-4000-8000-000000000040', 'A', '99990000-0000-4000-8000-000000000201', CURRENT_DATE, 2, '99990000-0000-4000-8000-000000000103', 'Variables & Data Types')
ON CONFLICT (id) DO NOTHING;

INSERT INTO attendance_records (id, college_id, session_id, student_id, status)
VALUES
    ('99990000-0000-4000-8000-000000000511', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000501', '99990000-0000-4000-8000-000000000301', 'PRESENT'),
    ('99990000-0000-4000-8000-000000000512', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000502', '99990000-0000-4000-8000-000000000301', 'ABSENT'),
    ('99990000-0000-4000-8000-000000000513', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000501', '99990000-0000-4000-8000-000000000302', 'PRESENT'),
    ('99990000-0000-4000-8000-000000000514', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000502', '99990000-0000-4000-8000-000000000302', 'PRESENT')
ON CONFLICT (id) DO NOTHING;

-- 9. Leave / OD Request
INSERT INTO leave_od_requests (id, college_id, student_id, requested_by_user_id, request_type, from_date, to_date, reason, approval_stage)
VALUES (
    '99990000-0000-4000-8000-000000000601',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000301',
    '99990000-0000-4000-8000-000000000106',
    'ON_DUTY',
    CURRENT_DATE + INTERVAL '2 days',
    CURRENT_DATE + INTERVAL '2 days',
    'Attending Inter-College Technical Symposium',
    'PENDING_MENTOR'
)
ON CONFLICT (id) DO NOTHING;

-- 10. Fee Structure, Scholarship & Invoices
INSERT INTO fee_structures (id, college_id, program_id, batch_id, semester_id, fee_head, title, amount, due_date)
VALUES (
    '99990000-0000-4000-8000-000000000701',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000010',
    '99990000-0000-4000-8000-000000000030',
    '99990000-0000-4000-8000-000000000040',
    'TUITION',
    'Semester 1 Tuition Fee',
    50000.00,
    CURRENT_DATE + INTERVAL '30 days'
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO scholarships (id, college_id, student_id, semester_id, scholarship_type, title, discount_type, discount_value)
VALUES (
    '99990000-0000-4000-8000-000000000710',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000301',
    '99990000-0000-4000-8000-000000000040',
    'FIRST_GRADUATE',
    'First Graduate Concession',
    'FIXED',
    10000.00
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO student_fee_invoices (id, college_id, invoice_number, student_id, semester_id, gross_amount, scholarship_discount, net_amount, paid_amount, status, due_date)
VALUES
    ('99990000-0000-4000-8000-000000000720', '99990000-0000-4000-8000-000000000001', 'INV-TEST99-001', '99990000-0000-4000-8000-000000000301', '99990000-0000-4000-8000-000000000040', 50000.00, 10000.00, 40000.00, 0.00, 'UNPAID', CURRENT_DATE + INTERVAL '30 days'),
    ('99990000-0000-4000-8000-000000000721', '99990000-0000-4000-8000-000000000001', 'INV-TEST99-002', '99990000-0000-4000-8000-000000000302', '99990000-0000-4000-8000-000000000040', 50000.00,     0.00, 50000.00, 0.00, 'UNPAID', CURRENT_DATE + INTERVAL '30 days')
ON CONFLICT (id) DO NOTHING;

-- 11. Published Exam Session, Marks & CGPA Summary
INSERT INTO exam_sessions (id, college_id, semester_id, course_id, exam_type, title, max_marks, pass_marks, status, published_by, published_at)
VALUES (
    '99990000-0000-4000-8000-000000000801',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000040',
    '99990000-0000-4000-8000-000000000201',
    'END_SEM',
    'Semester 1 End-Sem Examination',
    100.00,
    50.00,
    'PUBLISHED',
    '99990000-0000-4000-8000-000000000104',
    NOW()
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO exam_marks (id, college_id, exam_session_id, student_id, marks_obtained, is_absent, grade_letter, grade_point, is_arrear)
VALUES
    ('99990000-0000-4000-8000-000000000810', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000801', '99990000-0000-4000-8000-000000000301', 88.00, FALSE, 'A+', 9.00, FALSE),
    ('99990000-0000-4000-8000-000000000811', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000801', '99990000-0000-4000-8000-000000000302', 94.00, FALSE, 'O', 10.00, FALSE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO student_cgpa_summary (id, college_id, student_id, semester_id, total_credits, earned_credits, sgpa, cgpa, active_arrears)
VALUES
    ('99990000-0000-4000-8000-000000000820', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000301', '99990000-0000-4000-8000-000000000040', 4.0, 4.0, 9.00, 9.00, 0),
    ('99990000-0000-4000-8000-000000000821', '99990000-0000-4000-8000-000000000001', '99990000-0000-4000-8000-000000000302', '99990000-0000-4000-8000-000000000040', 4.0, 4.0, 10.00, 10.00, 0)
ON CONFLICT (id) DO NOTHING;

-- 12. Library Loan & Grievance Ticket
INSERT INTO library_loans (id, college_id, student_id, book_title, book_isbn, due_date, fine_amount, status)
VALUES (
    '99990000-0000-4000-8000-000000000901',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000301',
    'The C Programming Language (K&R)',
    '978-0131103627',
    CURRENT_DATE + INTERVAL '14 days',
    0.00,
    'ISSUED'
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO grievance_tickets (id, college_id, student_id, raised_by_user_id, category, subject, description, status)
VALUES (
    '99990000-0000-4000-8000-000000000910',
    '99990000-0000-4000-8000-000000000001',
    '99990000-0000-4000-8000-000000000301',
    '99990000-0000-4000-8000-000000000106',
    'ACADEMIC',
    'Lab Manual Access Query',
    'Requesting soft copy of CS102L Lab Manual.',
    'OPEN'
)
ON CONFLICT (id) DO NOTHING;

COMMIT;
