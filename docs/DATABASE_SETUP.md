# LUMI — Database Setup (Oracle 19c)

> **Status:** the SQL scripts in `database/` have **not** been executed against a real
> Oracle 19c instance in this project's verification. All automated tests run on H2 in
> `MODE=Oracle`. Treat the scripts as ready-to-run, not as verified on Oracle.

## 1. Scripts

| File | Purpose |
|---|---|
| `database/01_schema.sql` | 18 tables, sequences, constraints, indexes |
| `database/02_seed.sql` | Roles, demo admin/user, categories, services, FAQs, announcements |
| `database/03_verify.sql` | Verification queries (table/row counts) |
| `database/04_phase3a_fixes.sql` | Phase 3A schema fixes |
| `database/05_phase3d_oracle.sql` | Phase 3D hardening: pre-flight checks, case-insensitive unique indexes, verification queries |

## 2. Create the schema user

Run as SYSDBA in SQL*Plus:

```sql
ALTER SESSION SET CONTAINER = XEPDB1;
CREATE USER lumi_user IDENTIFIED BY "<strong-password>"
  DEFAULT TABLESPACE USERS QUOTA UNLIMITED ON USERS;
GRANT CONNECT, RESOURCE, CREATE VIEW, CREATE SEQUENCE TO lumi_user;
```

## 3. Run the scripts

```bash
cd database
sqlplus lumi_user/<password>@//localhost:1521/XEPDB1 @01_schema.sql
sqlplus lumi_user/<password>@//localhost:1521/XEPDB1 @02_seed.sql
sqlplus lumi_user/<password>@//localhost:1521/XEPDB1 @03_verify.sql
sqlplus lumi_user/<password>@//localhost:1521/XEPDB1 @04_phase3a_fixes.sql
sqlplus lumi_user/<password>@//localhost:1521/XEPDB1 @05_phase3d_oracle.sql
```

`03_verify.sql` should report 18 tables, 2 roles, 2 users, 7 categories, 12 services.

## 4. Phase 3D script notes

`05_phase3d_oracle.sql` contains:

- **Pre-flight checks** — confirm the schema user, existing tables and duplicate
  case-variant rows before creating unique indexes.
- **Index creation** — idempotent function-based unique indexes
  (`UPPER(email)`, `UPPER(slug)`, etc.) so concurrent case-variant duplicates are
  rejected at the database level.
- **Verification queries** — confirm the indexes exist and are valid.
- **Execution instructions** — run as the schema owner; re-runnable.

## 5. Hibernate settings

- `spring.jpa.hibernate.ddl-auto=validate` — Hibernate never alters the schema.
- `spring.jpa.open-in-view=false` — no lazy loading in the view layer.
- Dialect: `org.hibernate.dialect.OracleDialect`.
- Queries use portable JPQL (`LOCATE(LOWER(:q), LOWER(col)) > 0`), which Hibernate
  maps to `INSTR` on Oracle.

## 6. Test database

Automated tests use H2 in `MODE=Oracle` (in-memory, `create-drop`). This validates
JPA mappings and query portability but is **not** a substitute for Oracle 19c
verification.
