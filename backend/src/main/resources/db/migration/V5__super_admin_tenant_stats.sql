-- V5: SECURITY DEFINER aggregate stats function for SUPER_ADMIN (zero PII)

CREATE OR REPLACE FUNCTION get_college_stats(p_college_id UUID)
RETURNS TABLE (
    college_admins          BIGINT,
    hods                    BIGINT,
    faculty                 BIGINT,
    coe                     BIGINT,
    accounts                BIGINT,
    parents                 BIGINT,
    total_students          BIGINT,
    active_students         BIGINT,
    restricted_students     BIGINT,
    programs_count          BIGINT,
    departments_count       BIGINT,
    batches_count           BIGINT,
    courses_count           BIGINT,
    total_billed_amount     DECIMAL(14, 2),
    total_collected_amount  DECIMAL(14, 2)
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    PERFORM set_config('app.current_college_id', p_college_id::text, true);
    RETURN QUERY
    SELECT
        (SELECT COUNT(*) FROM users WHERE college_id = p_college_id AND role = 'COLLEGE_ADMIN'),
        (SELECT COUNT(*) FROM users WHERE college_id = p_college_id AND role = 'HOD'),
        (SELECT COUNT(*) FROM users WHERE college_id = p_college_id AND role = 'FACULTY'),
        (SELECT COUNT(*) FROM users WHERE college_id = p_college_id AND role = 'COE'),
        (SELECT COUNT(*) FROM users WHERE college_id = p_college_id AND role = 'ACCOUNTS'),
        (SELECT COUNT(*) FROM users WHERE college_id = p_college_id AND role = 'PARENT'),
        (SELECT COUNT(*) FROM students WHERE college_id = p_college_id),
        (SELECT COUNT(*) FROM students WHERE college_id = p_college_id AND access_status = 'ACTIVE'),
        (SELECT COUNT(*) FROM students WHERE college_id = p_college_id AND access_status = 'RESTRICTED'),
        (SELECT COUNT(*) FROM programs WHERE college_id = p_college_id),
        (SELECT COUNT(*) FROM departments WHERE college_id = p_college_id),
        (SELECT COUNT(*) FROM batches WHERE college_id = p_college_id),
        (SELECT COUNT(*) FROM courses WHERE college_id = p_college_id),
        (SELECT COALESCE(SUM(net_amount), 0.00) FROM student_fee_invoices WHERE college_id = p_college_id),
        (SELECT COALESCE(SUM(paid_amount), 0.00) FROM student_fee_invoices WHERE college_id = p_college_id);
END;
$$;

GRANT EXECUTE ON FUNCTION get_college_stats(UUID) TO erp_app;