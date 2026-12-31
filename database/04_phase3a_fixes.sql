-- ============================================================================
-- LUMI — Phase 3A review fixes (Oracle Database 19c)
-- Run once against an existing schema created by 01_schema.sql.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. Unique service names (uq_services_name)
--
-- Existing data: the constraint can only be added when no two SERVICES rows
-- share a name. The block below first reports duplicates, then renames the
-- later duplicates deterministically (keeping the lowest service_id unchanged)
-- so the constraint can be created without deleting any row.
-- ----------------------------------------------------------------------------

-- 1a. Report duplicates (run manually to review before applying the rename):
-- SELECT name, COUNT(*) AS cnt
-- FROM services
-- GROUP BY name
-- HAVING COUNT(*) > 1;

-- 1b. Rename duplicate names: keep the lowest service_id, suffix the rest with
--     " (2)", " (3)", ... and keep the slug untouched.
DECLARE
  v_seq NUMBER;
BEGIN
  FOR dup IN (
    SELECT name
    FROM services
    GROUP BY name
    HAVING COUNT(*) > 1
  ) LOOP
    v_seq := 1;
    FOR row_cur IN (
      SELECT service_id
      FROM services
      WHERE name = dup.name
      ORDER BY service_id
    ) LOOP
      IF v_seq > 1 THEN
        UPDATE services
        SET name = SUBSTR(dup.name, 1, 140) || ' (' || v_seq || ')'
        WHERE service_id = row_cur.service_id;
      END IF;
      v_seq := v_seq + 1;
    END LOOP;
  END LOOP;
  COMMIT;
END;
/

-- 1c. Add the unique constraint (idempotent: skip if it already exists).
DECLARE
  v_cnt NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_cnt
  FROM user_constraints
  WHERE table_name = 'SERVICES' AND constraint_name = 'UQ_SERVICES_NAME';
  IF v_cnt = 0 THEN
    EXECUTE IMMEDIATE 'ALTER TABLE services ADD CONSTRAINT uq_services_name UNIQUE (name)';
  END IF;
END;
/

-- The non-unique index idx_services_name is now redundant with uq_services_name.
-- It is left in place (harmless); drop it manually if desired:
-- DROP INDEX idx_services_name;

-- ----------------------------------------------------------------------------
-- 2. Atomic view counter
--
-- No schema change is required: the increment is a single
--   UPDATE services SET view_count = view_count + 1 WHERE service_id = ?
-- issued by ServiceRepository.incrementViewCount(). Oracle row-level locking
-- makes concurrent increments safe.
-- ----------------------------------------------------------------------------

-- ----------------------------------------------------------------------------
-- 3. Last-active-admin protection
--
-- No schema change is required: AdminUserService takes a pessimistic write lock
-- on the ADMIN row of ROLES (SELECT ... FOR UPDATE) before reading
-- countActiveAdmins(), serializing all admin-affecting mutations.
-- ----------------------------------------------------------------------------

-- ----------------------------------------------------------------------------
-- 4. Verification
-- ----------------------------------------------------------------------------
SELECT constraint_name, constraint_type
FROM user_constraints
WHERE table_name = 'SERVICES'
  AND constraint_name IN ('UQ_SERVICES_SLUG', 'UQ_SERVICES_NAME');

SELECT name, COUNT(*) AS cnt
FROM services
GROUP BY name
HAVING COUNT(*) > 1;
