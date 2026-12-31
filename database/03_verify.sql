-- ============================================================================
-- LUMI — Schema Verification Queries
-- Run after 01_schema.sql and 02_seed.sql
-- ============================================================================

-- 1. Table count (expect 18)
SELECT COUNT(*) AS table_count
FROM user_tables
WHERE table_name IN (
  'ROLES','USERS','USER_ROLES','SERVICE_CATEGORIES','SERVICES','FAQS',
  'ANNOUNCEMENTS','CONVERSATIONS','MESSAGES','TICKETS','TICKET_REPLIES',
  'FEEDBACK','NOTIFICATIONS','DIALOGFLOW_INTENTS','DIALOGFLOW_ENTITIES',
  'DIALOGFLOW_SETTINGS','AUDIT_LOGS','PASSWORD_RESET_TOKENS'
);

-- 2. Row counts
SELECT 'ROLES' AS tbl, COUNT(*) AS cnt FROM roles
UNION ALL SELECT 'USERS', COUNT(*) FROM users
UNION ALL SELECT 'USER_ROLES', COUNT(*) FROM user_roles
UNION ALL SELECT 'SERVICE_CATEGORIES', COUNT(*) FROM service_categories
UNION ALL SELECT 'SERVICES', COUNT(*) FROM services
UNION ALL SELECT 'FAQS', COUNT(*) FROM faqs
UNION ALL SELECT 'ANNOUNCEMENTS', COUNT(*) FROM announcements
UNION ALL SELECT 'DIALOGFLOW_SETTINGS', COUNT(*) FROM dialogflow_settings;

-- 3. Demo admin has ADMIN role (expect 1)
SELECT COUNT(*) AS admin_role_links
FROM user_roles ur
JOIN users u ON u.user_id = ur.user_id
JOIN roles r ON r.role_id = ur.role_id
WHERE u.email = 'admin@lumi.local' AND r.role_name = 'ADMIN';

-- 4. Foreign key constraints (expect > 0)
SELECT COUNT(*) AS fk_count
FROM user_constraints
WHERE constraint_type = 'R';

-- 5. Services per category
SELECT c.name AS category, COUNT(s.service_id) AS services
FROM service_categories c
LEFT JOIN services s ON s.category_id = c.category_id
GROUP BY c.name
ORDER BY c.name;

-- 6. Check constraints present
SELECT COUNT(*) AS check_constraint_count
FROM user_constraints
WHERE constraint_type = 'C';

-- 7. Triggers present (expect 3: audit append-only, reset-token immutable, email normalize)
SELECT trigger_name, status
FROM user_triggers
WHERE trigger_name IN ('TRG_AUDIT_LOGS_APPEND_ONLY','TRG_RESET_TOKEN_IMMUTABLE','TRG_USERS_EMAIL_NORMALIZE')
ORDER BY trigger_name;

-- 8. dialogflow_settings must be exactly one row (expect 1)
SELECT COUNT(*) AS dialogflow_settings_rows FROM dialogflow_settings;

-- 9. Single-row guard constraint exists (expect 1)
SELECT COUNT(*) AS singleton_constraint
FROM user_constraints
WHERE constraint_name = 'UQ_DF_SETTINGS_SINGLETON';

-- 10. Audit log append-only smoke test (must FAIL with ORA-20001; run manually)
-- UPDATE audit_logs SET description = 'tampered' WHERE audit_id = 1;
-- DELETE FROM audit_logs WHERE audit_id = 1;
