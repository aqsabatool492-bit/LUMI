# LUMI — End-to-End Browser Verification (Playwright)

This directory contains the browser-based end-to-end testing resources used to verify LUMI — Your Intelligent Multi-Service Assistant.

The Playwright scripts automate a real Chromium browser against a running LUMI frontend and backend. They cover user and administrator interfaces, application workflows, and responsive layouts.

**LUMI's required target database is Oracle Database 19c.** H2 is supported only as an optional in-memory database for isolated local testing. It does not replace Oracle 19c.

---

## 1. Testing Environment

LUMI uses the following technologies:

| Requirement | Technology |
|---|---|
| Frontend | React 18 + Vite 5 |
| Backend | Java 17 + Spring Boot 3.2.5 |
| Target Database | Oracle Database 19c |
| ORM and Persistence | Hibernate 6 + Spring Data JPA |
| Authentication | Spring Security + JWT |
| Browser Testing | Playwright + Chromium |
| Frontend Unit Testing | Vitest |
| Backend Testing | JUnit + Spring Boot Test |

### Prerequisites

- Java Development Kit 17
- Maven 3.8+
- Node.js 20+
- npm
- Python 3.10+
- Playwright and Chromium
- Oracle Database 19c for Oracle-based application verification

Install Playwright:

```cmd
py -m pip install playwright
py -m playwright install chromium
```

---

## 2. Database Environments

LUMI distinguishes between its required database environment and its optional testing environment.

### A. Oracle Database 19c — Required Target Database

Oracle Database 19c is the intended database for the actual LUMI application and university project requirements.

The repository includes Oracle database scripts:

| File | Purpose |
|---|---|
| `database/01_schema.sql` | Creates the 18-table Oracle schema |
| `database/02_seed.sql` | Inserts initial application and demonstration data |
| `database/03_verify.sql` | Verifies database tables, records, and constraints |

Execute the scripts in the following order using Oracle SQL Developer or SQL*Plus:

```sql
@database/01_schema.sql
@database/02_seed.sql
@database/03_verify.sql
```

Configure the backend's Oracle connection settings using the environment variables and configuration documented in the main project documentation.

The default development connection is configured for:

```text
jdbc:oracle:thin:@//localhost:1521/XEPDB1
```

Use the actual database service name, username, and password configured in your Oracle installation.

**Important:** Oracle connectivity must be verified against a running Oracle Database 19c instance. A successful application build or H2 test does not establish a successful Oracle connection.

### B. H2 — Optional Local Testing Database

H2 is an optional in-memory database used for automated tests and local verification without requiring a running Oracle instance.

When enabled, H2 can run in Oracle compatibility mode:

```text
jdbc:h2:mem:lumi_e2e;MODE=Oracle;DB_CLOSE_DELAY=-1
```

The E2E test seed is:

```text
e2e/seed-h2.sql
```

This seed contains H2-compatible test data. It is not the Oracle production database seed.

H2 is intended for testing only and must not be described as a replacement for Oracle Database 19c.

---

## 3. Starting the Application

The frontend and backend must be running before the Playwright scripts can interact with LUMI.

### A. Start the Backend

Open Command Prompt in the project directory:

```cmd
cd backend
```

Build the backend:

```cmd
mvn clean package -DskipTests
```

For the Oracle 19c environment, configure the Oracle database connection and required environment variables before starting the backend.

Run:

```cmd
java -jar target\lumi-assistant-backend-1.0.0.jar
```

The backend uses port `8080` by default.

Health endpoint:

```text
http://localhost:8080/api/health
```

For optional H2-based local testing, use the dedicated test configuration instead of the Oracle configuration. Keep the two database environments separate.

### B. Start the Frontend

Open a second Command Prompt:

```cmd
cd frontend
npm ci
```

Configure the backend API URL:

```cmd
set "VITE_API_BASE_URL=http://localhost:8080/api"
```

Start the development server:

```cmd
npm run dev
```

Frontend URL:

```text
http://localhost:5173
```

Keep both application terminals running.

---

## 4. Running Playwright Browser Checks

Open a third Command Prompt:

```cmd
cd e2e
```

Set the testing environment:

```cmd
set "LUMI_WEB_URL=http://localhost:5173"
set "LUMI_API_URL=http://localhost:8080"
set "LUMI_SHOT_DIR=..\docs\phase7-screenshots"
```

Configure the local test accounts:

```cmd
set "LUMI_USER_EMAIL=demo@lumi.local"
set "LUMI_ADMIN_EMAIL=admin@lumi.local"
set "LUMI_PASSWORD=YOUR_LOCAL_TEST_PASSWORD"
```

Replace the password placeholder with the appropriate local test-account password. Do not publish real credentials.

### Available Browser Scripts

Run the scripts individually:

**Capture all module screenshots**

```cmd
py screenshots.py
```

**Test user workflows**

```cmd
py user_flows.py
```

**Test administrator workflows**

```cmd
py admin_flows.py
```

**Test responsive mobile layout**

```cmd
py mobile.py
```

The scripts interact with the running application and report PASS/FAIL results. Screenshots are saved to the configured output directory.

---

## 5. Phase 7 Verification Results

The approved Phase 7 handover records these verification results:

| Verification | Result |
|---|---|
| Backend automated tests | 384 passed, 0 failures |
| Frontend automated tests | 20 passed |
| Frontend production build | Successful |
| Playwright browser screenshots | 25 |
| Browser console errors | 0 reported |

These results represent the recorded Phase 7 verification baseline.

The automated test results should be distinguished from separate live-environment verification.

---

## 6. Verified and Unverified Areas

### Recorded Development Verification

- User authentication and application navigation.
- Administrator authentication and role-based navigation.
- User and administrator module interfaces.
- Assistant interaction through the configured fallback path.
- Ticket creation and replies.
- Feedback submission.
- Service catalogue search.
- Administrative workflows.
- Responsive interface checks.
- Browser console-error monitoring.

### External Environment Verification Still Required

| Integration | Status |
|---|---|
| Oracle Database 19c live connectivity | Pending verification |
| Google Dialogflow ES live communication | Pending verification |
| SMTP email delivery | Pending verification |
| Production deployment | Pending |

**Important:** H2-based testing verifies application behavior in a test environment. It does not prove Oracle Database 19c compatibility or successful connectivity to a live Oracle instance.

Similarly, testing the assistant fallback path does not prove that live Dialogflow ES communication is working.

---

## 7. Security and Test Data

- Use local test accounts only for browser verification.
- Never commit actual passwords, JWT secrets, Oracle credentials, or Google service-account JSON files.
- Keep production and testing database configurations separate.
- Do not expose private credentials in screenshots, documentation, or GitHub commits.
- Never use test-only JWT secrets or H2 configuration in production.

---

## 8. Project Information

**Project:** LUMI — Your Intelligent Multi-Service Assistant  
**Development Status:** Phase 7 Approved Baseline  
**Frontend:** React 18 + Vite 5  
**Backend:** Spring Boot 3.2.5 + Java 17  
**Required Target Database:** Oracle Database 19c  
**Optional Testing Database:** H2  
**Browser Testing:** Playwright + Chromium

**Repository:** https://github.com/aqsabatool492-bit/LUMI

---

*LUMI uses Oracle Database 19c as its target database, with H2 reserved for optional automated testing and local development.*
