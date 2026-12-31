-- ============================================================================
-- LUMI — Phase 3D Oracle Database 19c hardening script
--
-- STATUS: NOT executed against Oracle 19c. This script was authored and
-- reviewed statically only. Run it against a test/staging Oracle 19c instance
-- first, then production, and record the result.
--
-- WHAT IT DOES
--   1. Adds function-based unique indexes so service/category names and slugs
--      are unique case-insensitively at the database level (the application
--      already checks case-insensitively; this closes the concurrent-insert
--      race). Email uniqueness is already guarded by ck_users_email_lower +
--      uq_users_email.
--   2. Adds a supporting index for ticket-number lookups (already unique via
--      uq_tickets_number; no change needed).
--   3. Verification queries.
--
-- REQUIRED PRIVILEGES (run as the schema owner, e.g. LUMI_USER):
--   CREATE INDEX
--   (SELECT on the tables below; ALTER not required)
-- If a DBA runs it on your behalf, ask them to execute it as the LUMI schema
-- owner or grant CREATE ANY INDEX.
--
-- SAFE EXECUTION INSTRUCTIONS
--   * Run section 0 first and review the duplicate report. If duplicates exist
--     (case-variant names/slugs), resolve them before creating the indexes.
--   * Every statement is idempotent: it checks USER_INDEXES first and skips
--     creation when the index already exists.
--   * Run in a maintenance window; CREATE INDEX takes a lock on the table.
--   * Commit is implicit for DDL in Oracle.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 0. Pre-flight: report case-insensitive duplicates (must return 0 rows)
-- ----------------------------------------------------------------------------
SELECT LOWER(name) AS name_lower, COUNT(*) AS cnt
FROM service_categories
GROUP BY LOWER(name)
HAVING COUNT(*) > 1;

SELECT LOWER(slug) AS slug_lower, COUNT(*) AS cnt
FROM service_categories
GROUP BY LOWER(slug)
HAVING COUNT(*) > 1;

SELECT LOWER(name) AS name_lower, COUNT(*) AS cnt
FROM services
GROUP BY LOWER(name)
HAVING COUNT(*) > 1;

SELECT LOWER(slug) AS slug_lower, COUNT(*) AS cnt
FROM services
GROUP BY LOWER(slug)
HAVING COUNT(*) > 1;

-- ----------------------------------------------------------------------------
-- 1. Case-insensitive unique indexes (idempotent)
-- ----------------------------------------------------------------------------
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM user_indexes
  WHERE index_name = 'UX_CATEGORIES_NAME_LOWER';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE
      'CREATE UNIQUE INDEX ux_categories_name_lower ON service_categories (LOWER(name))';
  END IF;
END;
/

DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM user_indexes
  WHERE index_name = 'UX_CATEGORIES_SLUG_LOWER';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE
      'CREATE UNIQUE INDEX ux_categories_slug_lower ON service_categories (LOWER(slug))';
  END IF;
END;
/

DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM user_indexes
  WHERE index_name = 'UX_SERVICES_NAME_LOWER';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE
      'CREATE UNIQUE INDEX ux_services_name_lower ON services (LOWER(name))';
  END IF;
END;
/

DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt FROM user_indexes
  WHERE index_name = 'UX_SERVICES_SLUG_LOWER';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE
      'CREATE UNIQUE INDEX ux_services_slug_lower ON services (LOWER(slug))';
  END IF;
END;
/

-- ----------------------------------------------------------------------------
-- 2. Verification
-- ----------------------------------------------------------------------------
SELECT index_name, uniqueness, status
FROM user_indexes
WHERE index_name IN ('UX_CATEGORIES_NAME_LOWER', 'UX_CATEGORIES_SLUG_LOWER',
                     'UX_SERVICES_NAME_LOWER', 'UX_SERVICES_SLUG_LOWER')
ORDER BY index_name;

-- Expected: 4 rows, UNIQUENESS = UNIQUE, STATUS = VALID.

-- Confirm the ticket-number unique constraint is present (no change needed):
SELECT constraint_name, constraint_type
FROM user_constraints
WHERE table_name = 'TICKETS' AND constraint_name = 'UQ_TICKETS_NUMBER';

-- Confirm email uniqueness guard is present:
SELECT constraint_name, constraint_type
FROM user_constraints
WHERE table_name = 'USERS'
  AND constraint_name IN ('UQ_USERS_EMAIL', 'CK_USERS_EMAIL_LOWER');
