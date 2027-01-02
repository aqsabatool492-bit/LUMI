# LUMI — Database Scripts (Oracle 19c)

| File | Purpose |
|------|---------|
| `01_schema.sql` | Creates all 18 tables, constraints, indexes. Safe to re-run (drops LUMI tables first). |
| `02_seed.sql` | Inserts roles, demo users, 7 categories, 12 services, FAQs, settings, announcement. |
| `03_verify.sql` | Verification queries (table count, row counts, FK/check counts). |

## Run order
```sql
@01_schema.sql
@02_seed.sql
@03_verify.sql
```

## Demo credentials (LOCAL DEVELOPMENT ONLY)
| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@lumi.local` | `Lumi@12345` |
| User | `demo@lumi.local` | `Lumi@12345` |

The seed stores a **BCrypt hash** (cost 10) of `Lumi@12345`, not the plain password.

### How to change the demo password
1. Generate a new BCrypt hash (any BCrypt tool, cost 10).
2. Update the user:
   ```sql
   UPDATE users SET password_hash = '<new_hash>' WHERE email = 'admin@lumi.local';
   COMMIT;
   ```
3. Or, once Phase 2 is complete, use the in-app **Change Password** feature.

## Notes
- `01_schema.sql` drops and recreates LUMI tables. **Do not run it on a database with real data.**
- All identifiers are unquoted; Oracle stores them uppercase.
- `NUMBER(1)` columns are booleans with `CHECK (col IN (0,1))`.
- `CLOB` is used for long text (descriptions, messages, answers).
