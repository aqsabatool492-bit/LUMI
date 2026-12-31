# LUMI — Database Scripts (Oracle Database 19c)

This directory contains the SQL scripts for creating, populating, and verifying the LUMI relational database.

Oracle Database 19c is the target database for the project. The application uses Spring Data JPA and Hibernate for persistence and database operations.

## Database Scripts

| File | Purpose |
|---|---|
| `01_schema.sql` | Creates the LUMI database schema, including 18 tables, constraints, and indexes. |
| `02_seed.sql` | Inserts initial roles, demo users, categories, services, FAQs, settings, and announcement data. |
| `03_verify.sql` | Runs verification queries for tables, records, foreign keys, and check constraints. |

## Execution Order

Execute the scripts in the following order using Oracle SQL Developer or SQL*Plus:

**1. Create the database schema**

```sql
@01_schema.sql
```

**2. Insert initial data**

```sql
@02_seed.sql
```

**3. Verify the database**

```sql
@03_verify.sql
```

Run the scripts using a database account with the necessary privileges.

## Initial Seed Data

The seed script provides initial application data for local development and demonstration, including:

- User and administrator roles.
- Demo user accounts.
- Service categories.
- Service catalogue entries.
- Frequently asked questions.
- Application settings.
- An announcement.

Demo account credentials are intentionally not published in this repository. Refer to the project's local development configuration or authorized demonstration instructions for account access.

Passwords must be stored as secure BCrypt hashes rather than plaintext values.

## Changing Demo Passwords

For local development, passwords should be changed through the application's supported password-management functionality or by updating the corresponding database password hash using an authorized administrative procedure.

Never publish actual account passwords, password hashes, database credentials, or other authentication secrets in GitHub documentation.

## Important Database Safety Notes

- **WARNING:** `01_schema.sql` drops and recreates existing LUMI tables. Running it again can permanently delete existing application data.
- Back up any database containing important data before executing the schema script.
- Do not run the schema creation script against a database containing production or unrelated application data.
- Execute the scripts in the documented order.
- Ensure the database user has the required table, index, and constraint privileges.
- All identifiers are unquoted; Oracle stores them in uppercase by default.
- `NUMBER(1)` columns are used for boolean-like values with appropriate `CHECK` constraints.
- `CLOB` columns are used for long text fields such as descriptions, messages, and answers.

## Database Verification Status

The SQL scripts define the intended Oracle database structure and initial data.

The project's Phase 7 development baseline has been completed and approved. However, a successful live Oracle Database 19c connection and full database verification on the target environment have not yet been confirmed.

## Project Information

**Project:** LUMI — Your Intelligent Multi-Service Assistant  
**Database:** Oracle Database 19c  
**ORM:** Hibernate 6  
**Persistence:** Spring Data JPA  
**Schema Tables:** 18

