-- ============================================================================
-- ISOLATED QA TEST DATA CLEANUP
-- Deletes ONLY the isolated QA test college (code = 'TEST99') and its
-- cascaded records. Leaves all real/production colleges and SUPER_ADMIN intact.
-- Run as: docker exec -i erp_postgres psql -U erp_admin -d college_erp -f /tmp/cleanup_test_data.sql
-- ============================================================================

BEGIN;

DELETE FROM colleges
WHERE id = '99990000-0000-4000-8000-000000000001'
   OR code = 'TEST99';

COMMIT;
