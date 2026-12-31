# LUMI — Final Handover

**LUMI — Your Intelligent Multi-Service Assistant**
Frozen baseline: Phase 7 approved. This document is read-only guidance; no code was changed.

---

## 1. Project folder structure

```
lumi-assistant/
├── README.md
├── .gitignore
├── backend/                          # Spring Boot 3 / Java 17 REST API
│   ├── pom.xml
│   ├── .env.example
│   └── src/
│       ├── main/java/com/lumi/assistant/
│       │   ├── LumiApplication.java
│       │   ├── common/               # ApiResponse, exception handling
│       │   ├── config/               # Security, CORS, OpenAPI, JPA
│       │   ├── dialogflow/           # Dialogflow ES client + fallback
│       │   ├── dto/
│       │   ├── entity/               # 18 JPA entities
│       │   ├── repository/
│       │   ├── security/             # JWT filter, JwtService, UserDetails
│       │   ├── service/
│       │   └── web/                  # Auth, User, Catalogue, Conversation,
│       │       │                     # Ticket, Feedback, Notification,
│       │       │                     # Announcement, Health, DialogflowWebhook
│       │       └── admin/            # AdminAnalytics, AdminUser, AdminCatalogue,
│       │                             # AdminAnnouncement, AdminDialogflow,
│       │                             # AdminTicket, AdminFeedback
│       ├── main/resources/           # application.yml, application-dev.yml
│       └── test/java/...             # 384 tests
├── frontend/                         # React 18 + Vite 5 + JavaScript
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   ├── .env.example
│   ├── README.md
│   └── src/
│       ├── main.jsx, App.jsx
│       ├── components/ui/            # Button, Card, Alert, Badge, Spinner,
│       │                             # EmptyState, ErrorState, PageHeader,
│       │                             # Field, Pagination
│       ├── contexts/AuthContext.jsx
│       ├── layouts/                  # UserLayout, AdminLayout
│       ├── pages/auth/               # Login, Register, ForgotPassword, ResetPassword
│       ├── pages/user/               # Dashboard, Assistant, Services, Tickets,
│       │                             # History, Feedback, Profile
│       ├── pages/admin/              # Analytics, Users, Content, Dialogflow,
│       │                             # Tickets, Reports
│       ├── router/                   # AppRoutes, ProtectedRoute, AdminRoute,
│       │                             # PublicOnlyRoute
│       ├── services/                 # api, authApi, catalogueApi,
│       │                             # conversationApi, ticketApi, feedbackApi,
│       │                             # adminApi
│       ├── styles/                   # tokens.css, global.css
│       ├── test/                     # Vitest suites (4 files, 20 tests)
│       └── utils/format.js
├── database/                         # Oracle 19c SQL
│   ├── 01_schema.sql                 # 18 tables
│   ├── 02_seed.sql                   # roles, demo users, categories, services, FAQs
│   ├── 03_verify.sql
│   ├── 04_phase3a_fixes.sql
│   ├── 05_phase3d_oracle.sql
│   └── README.md
├── dialogflow-agent/                 # Dialogflow ES agent assets
│   └── README.md
├── e2e/                              # Playwright browser checks (manual)
│   ├── README.md
│   ├── seed-h2.sql
│   ├── screenshots.py
│   ├── user_flows.py
│   ├── admin_flows.py
│   └── mobile.py
└── docs/                             # All reports, guides, screenshots
    ├── ARCHITECTURE.md, TECH_STACK.md, DATABASE_SETUP.md
    ├── DIALOGFLOW_SETUP.md, ENVIRONMENT_VARIABLES.md
    ├── INSTALLATION_AND_RUN.md, DEPLOYMENT_GUIDE.md
    ├── SECURITY_REVIEW.md, DEMO_WORKFLOW.md
    ├── PHASE5_REPORT.md, PHASE6_REPORT.md, PHASE7_FINAL_REPORT.md
    ├── phase7-test-results.txt
    ├── phase6-screenshots/           # 10 PNGs (subset of the 25 Phase 6 shots)
    └── phase7-screenshots/           # empty; output dir for re-running e2e scripts
```

---

## 2. Prerequisites

| Tool | Version |
|---|---|
| Java JDK | 17 |
| Maven | 3.8+ |
| Node.js | 20+ |
| Oracle Database | 19c (XE or full) — optional for local demo (H2 Oracle-mode works) |
| Python 3.10+ | only for the Playwright scripts |

---

## 3. Local setup and run

### 3.1 Database (Oracle 19c)

```sql
-- as a DBA / user with CREATE USER privilege
@database/01_schema.sql
@database/02_seed.sql
@database/03_verify.sql
@database/04_phase3a_fixes.sql
@database/05_phase3d_oracle.sql
```

`03_verify.sql` should report 18 tables and 12 services.

### 3.2 Backend

**Important:** Spring Boot does **not** read a `.env` file by itself. `.env.example` is a
reference template only — creating `.env` has no effect unless you load it into the
process environment yourself. Supply the variables as real environment variables
(see the Windows and Linux/macOS examples below), or pass them as `--key=value`
arguments on the command line.

```bash
cd lumi-assistant/backend
mvn -o clean package -DskipTests
mvn spring-boot:run
```

Health check: `GET http://localhost:8080/api/health`

Required env vars (see `docs/ENVIRONMENT_VARIABLES.md`):
`LUMI_DB_URL`, `LUMI_DB_USERNAME`, `LUMI_DB_PASSWORD`, `LUMI_JWT_SECRET`
(generate with `openssl rand -base64 48`), `LUMI_CORS_ORIGINS=http://localhost:5173`.

**Windows (PowerShell) — set them for the current session, then run:**

```powershell
cd lumi-assistant\backend
$env:LUMI_DB_URL      = "jdbc:oracle:thin:@//localhost:1521/XEPDB1"
$env:LUMI_DB_USERNAME = "lumi_user"
$env:LUMI_DB_PASSWORD = "<your-password>"
$env:LUMI_JWT_SECRET  = "<base64 secret, >= 32 bytes>"
$env:LUMI_CORS_ORIGINS = "http://localhost:5173"
mvn -o clean package -DskipTests
mvn spring-boot:run
```

**Windows (cmd.exe):**

```bat
cd lumi-assistant\backend
set LUMI_DB_URL=jdbc:oracle:thin:@//localhost:1521/XEPDB1
set LUMI_DB_USERNAME=lumi_user
set LUMI_DB_PASSWORD=<your-password>
set LUMI_JWT_SECRET=<base64 secret, >= 32 bytes>
set LUMI_CORS_ORIGINS=http://localhost:5173
mvn -o clean package -DskipTests
mvn spring-boot:run
```

**Linux / macOS — export them in the shell (or use a loader such as `dotenv-cli`):**

```bash
cd lumi-assistant/backend
export LUMI_DB_URL='jdbc:oracle:thin:@//localhost:1521/XEPDB1'
export LUMI_DB_USERNAME='lumi_user'
export LUMI_DB_PASSWORD='<your-password>'
export LUMI_JWT_SECRET="$(openssl rand -base64 48)"
export LUMI_CORS_ORIGINS='http://localhost:5173'
mvn -o clean package -DskipTests
mvn spring-boot:run
```

Alternatively pass each value directly as a Spring argument, e.g.
`mvn spring-boot:run -Dspring-boot.run.arguments="--lumi.jwt.secret=... --lumi.cors.allowed-origins=..."`.

> The frontend is different: Vite **does** load `.env.local` automatically, so
> `cp .env.example .env.local` in `frontend/` is sufficient there.

### 3.3 Frontend

```bash
cd lumi-assistant/frontend
npm install
cp .env.example .env.local
npm run dev                   # http://localhost:5173
```

`VITE_API_BASE_URL=http://localhost:8080/api`
`VITE_DEV_PROXY_TARGET=http://localhost:8080`

### 3.4 Backend without Oracle (H2 in Oracle compatibility mode)

Useful for a quick demo when Oracle is not installed — **this is not Oracle verification**.

**Working directory matters:** run the `java -jar` command from `lumi-assistant/backend`,
because the seed path `file:../e2e/seed-h2.sql` is relative to that directory. Build first,
then start the jar in a second terminal (the jar stays in the foreground — leave it running
while you start the frontend in another terminal).

```bash
# terminal 1 — from lumi-assistant/backend
cd lumi-assistant/backend
mvn -o clean package -DskipTests
java -jar target/lumi-assistant-backend-1.0.0.jar \
  --spring.profiles.active=dev \
  --spring.datasource.url='jdbc:h2:mem:lumi_e2e;MODE=Oracle;DB_CLOSE_DELAY=-1' \
  --spring.datasource.driver-class-name=org.h2.Driver \
  --spring.datasource.username=sa \
  --spring.datasource.password= \
  --spring.jpa.hibernate.ddl-auto=create-drop \
  --spring.jpa.defer-datasource-initialization=true \
  --spring.sql.init.mode=always \
  --spring.sql.init.data-locations=file:../e2e/seed-h2.sql \
  --lumi.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA \
  --lumi.rate-limit.enabled=false
```

Wait for `Started LumiApplication` in the log, then confirm `GET http://localhost:8080/api/health`
returns 200. The H2 database is in-memory: **all data is lost when the process stops**.

```bash
# terminal 2 — frontend
cd lumi-assistant/frontend
npm install
VITE_API_BASE_URL=http://localhost:8080/api npm run dev
```

---

## 4. Demo credentials (DEMO ONLY)

| Role | Email | Password |
|---|---|---|
| Administrator | `admin@lumi.local` | `Lumi@12345` |
| Standard user | `demo@lumi.local` | `Lumi@12345` |

These come from `database/02_seed.sql` (BCrypt hash, cost 10). **Demo-only — change or
remove them before any real deployment.**

---

## 5. Running the tests

### Backend

```bash
cd lumi-assistant/backend
mvn -o clean test -DargLine="-Xmx512m"     # 384 tests
mvn -o clean package -DskipTests           # jar
```

### Frontend

```bash
cd lumi-assistant/frontend
npx vitest run                             # 4 files, 20 tests
npm run build                              # production build
```

### Browser checks (Playwright, manual — needs a running stack)

**Install the Python dependencies once:**

```bash
python3 -m pip install --upgrade pip
python3 -m pip install playwright
python3 -m playwright install chromium
# on a minimal Linux box also install the OS libraries:
# python3 -m playwright install-deps chromium
```

On Windows use `py -m pip install playwright` and `py -m playwright install chromium`.

**Then, with the backend and frontend already running:**

```bash
cd lumi-assistant/e2e
export LUMI_WEB_URL=http://localhost:5173
export LUMI_SHOT_DIR=../docs/phase7-screenshots
python3 screenshots.py
python3 user_flows.py
python3 admin_flows.py
python3 mobile.py
```

On Windows (PowerShell) set the variables with `$env:LUMI_WEB_URL = "http://localhost:5173"`
and `$env:LUMI_SHOT_DIR = "..\docs\phase7-screenshots"` before running the scripts.

See `e2e/README.md` for details.

---

## 6. Screenshots and documentation

**Verified on disk (counts reconciled):**

| Set | Where | Count |
|---|---|---|
| Phase 6 screenshots | `documents/` (project documents folder, non-`_v2` dirs) | **25 PNGs** |
| Phase 6 screenshots copied into the repo | `docs/phase6-screenshots/` | **10 PNGs** (a subset) |
| Phase 7 screenshots | `documents/*_v2/` (project documents folder) | **15 PNGs** |
| Phase 7 output dir | `docs/phase7-screenshots/` | **0 files** — empty; scripts write here when re-run |

- The Phase 6 report's "25 screenshots" refers to the 25 PNGs in the project `documents/`
  folder; only 10 of them were copied into `docs/phase6-screenshots/`.
- The Phase 7 report's "25 PNGs in `docs/phase7-screenshots/`" is inaccurate: that folder
  is empty, and the 15 Phase 7 screenshots live in the project `documents/*_v2/` folders
  (login, register, user dashboard, assistant, services, tickets, history, feedback,
  admin analytics/users/content/dialogflow/tickets/reports, assistant chat, mobile).
- **Documentation:** `docs/` — start with `ARCHITECTURE.md`, `INSTALLATION_AND_RUN.md`,
  `DEMO_WORKFLOW.md`, `PHASE7_FINAL_REPORT.md`.
- **Test evidence:** `docs/phase7-test-results.txt`.

---

## 7. Manual configuration before the university demonstration

1. **Oracle 19c** — create the schema and run the `database/` scripts; set
   `LUMI_DB_URL`, `LUMI_DB_USERNAME`, `LUMI_DB_PASSWORD`.
2. **JWT secret** — set a real `LUMI_JWT_SECRET` (≥32 bytes, base64).
3. **CORS** — set `LUMI_CORS_ORIGINS` to the frontend origin.
4. **Dialogflow ES** — set `DIALOGFLOW_PROJECT_ID`, `GOOGLE_APPLICATION_CREDENTIALS`,
   `DIALOGFLOW_WEBHOOK_SECRET`; import the agent from `dialogflow-agent/`.
5. **SMTP** — set `LUMI_MAIL_ENABLED=true` and the mail host/credentials for password reset.
6. **Demo credentials** — change or remove `admin@lumi.local` / `demo@lumi.local`.
7. **Password reset link** — set `LUMI_PASSWORD_RESET_LINK_BASE_URL` for production.

---

## 8. Known limitations (still open)

| Area | Status |
|---|---|
| **Oracle 19c** | Not verified against a real instance — H2 Oracle-mode only. `05_phase3d_oracle.sql` unexecuted. |
| **Live Google Dialogflow** | Not verified — no credentials. The explicit fallback response path is preserved and tested. |
| **SMTP / password reset email** | Not verified — no SMTP configured. |
| **Refresh tokens** | Not implemented — access token only. |
| **Production rate limiting** | In-memory only; edge/distributed limiting required in production. |
| **Deployment** | Not performed — nothing published. |

---

*Frozen baseline — Phase 7 approved. No further changes without explicit approval.*
