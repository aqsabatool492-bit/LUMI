# LUMI — Browser verification (Playwright)

These scripts are the browser checks used during Phase 6/7 verification. They drive a
**real Chromium** against a **running LUMI stack** (Spring Boot backend + Vite frontend)
and capture screenshots of every module.

They are **not** part of the Vitest unit suite: they need a live backend and a live
frontend, so they are run manually.

---

## 1. Prerequisites

| Requirement | Notes |
|---|---|
| Python 3.10+ | scripts use `playwright.sync_api` |
| Playwright + Chromium | `pip install playwright && playwright install chromium` |
| Backend running | `http://localhost:8080` (or `LUMI_API_URL`) |
| Frontend running | `http://localhost:5173` (or `LUMI_WEB_URL`) |
| Seeded demo accounts | `demo@lumi.local` / `admin@lumi.local`, password `Lumi@12345` |

> The demo accounts come from `database/02_seed.sql` (or the H2 seed used for local
> verification). Never use demo credentials in production.

---

## 2. Start the stack

### Backend (H2 in Oracle compatibility mode — no Oracle needed)

```bash
cd backend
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

> `e2e/seed-h2.sql` is the H2-compatible seed (same rows as `database/02_seed.sql`,
> written without Oracle-only syntax). It is a **test fixture**, not production data.

### Frontend

```bash
cd frontend
npm install
VITE_API_BASE_URL=http://localhost:8080/api npm run dev
```

---

## 3. Run the checks

```bash
cd e2e
export LUMI_WEB_URL=http://localhost:5173
export LUMI_SHOT_DIR=../docs/phase7-screenshots

python3 screenshots.py     # all 12 modules, desktop 1440x900
python3 user_flows.py      # live user flows: chat, ticket, feedback, search
python3 admin_flows.py     # live admin flows: tables, content, dialogflow, reports
python3 mobile.py          # responsive check at 390x844
```

Each script prints `PASS`/`FAIL` lines and writes PNGs into `LUMI_SHOT_DIR`.

### Environment variables

| Variable | Default | Purpose |
|---|---|---|
| `LUMI_WEB_URL` | `http://localhost:5173` | frontend origin |
| `LUMI_SHOT_DIR` | `../docs/phase7-screenshots` | where screenshots are written |
| `LUMI_USER_EMAIL` | `demo@lumi.local` | standard user account |
| `LUMI_ADMIN_EMAIL` | `admin@lumi.local` | administrator account |
| `LUMI_PASSWORD` | `Lumi@12345` | password for both demo accounts |

---

## 4. What is verified vs. not verified

- **Verified by these scripts:** real login/registration, JWT session, role-based
  routing, all 12 module screens rendering real API data, conversation creation and
  messaging (Dialogflow fallback path), ticket creation/reply, feedback submission,
  catalogue search, admin tables, responsive layout, console-error count.
- **Not verified here:** Oracle 19c (the stack above uses H2 in Oracle mode) and live
  Google Dialogflow (no credentials — the fallback path is exercised instead).
