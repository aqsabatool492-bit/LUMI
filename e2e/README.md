# LUMI — Browser Verification (Playwright)

This directory contains the browser-based end-to-end verification scripts used during LUMI Phase 6 and Phase 7.

The scripts use **Playwright with Chromium** to interact with a running LUMI application. They cover the user and administrator interfaces, important application workflows, and responsive layouts.

These checks are separate from the Vitest frontend unit tests and backend automated tests. They require a running backend and frontend.

## 1. Prerequisites

| Requirement | Purpose |
|---|---|
| Python 3.10+ | Runs the Playwright verification scripts |
| Playwright | Browser automation |
| Chromium | Browser used by the scripts |
| Java 17+ | Runs the Spring Boot backend |
| Maven 3.8+ | Builds the backend |
| Node.js 20+ | Runs the React frontend |
| npm | Installs frontend dependencies |

Install Playwright:

```cmd
py -m pip install playwright
py -m playwright install chromium
```

The application requires a running backend and frontend:

- Backend: `http://localhost:8080`
- Frontend: `http://localhost:5173`

## 2. Start the application

The browser verification setup uses **H2 in Oracle compatibility mode**. It is intended for local testing and does not require an Oracle 19c database.

### A. Start the backend

Open Command Prompt in the LUMI project directory:

```cmd
cd backend
mvn clean package -DskipTests
```

After the build succeeds, start the application:

```cmd
java -jar target\lumi-assistant-backend-1.0.0.jar --spring.profiles.active=dev --spring.datasource.url="jdbc:h2:mem:lumi_e2e;MODE=Oracle;DB_CLOSE_DELAY=-1" --spring.datasource.driver-class-name=org.h2.Driver --spring.datasource.username=sa --spring.datasource.password= --spring.jpa.hibernate.ddl-auto=create-drop --spring.jpa.defer-datasource-initialization=true --spring.sql.init.mode=always --spring.sql.init.data-locations=file:../e2e/seed-h2.sql --lumi.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA --lumi.rate-limit.enabled=false
```

The configuration uses:

- An in-memory H2 database.
- Oracle compatibility mode.
- The H2-specific test seed at `e2e/seed-h2.sql`.
- A test-only JWT secret.
- Disabled rate limiting for the local browser test environment.

**Important:** These settings are for local testing only. They must not be used as production security or database configuration.

Keep the backend terminal running.

### B. Start the frontend

Open a second Command Prompt:

```cmd
cd C:\Lumi\lumi-assistant\frontend
npm ci
```

Configure the backend API URL and start Vite:

```cmd
set "VITE_API_BASE_URL=http://localhost:8080/api"
npm run dev
```

Keep the frontend terminal running.

The frontend should be available at:

`http://localhost:5173`

## 3. Run browser verification scripts

Open a third Command Prompt:

```cmd
cd C:\Lumi\lumi-assistant\e2e
```

Set the browser-test configuration:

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

Replace `YOUR_LOCAL_TEST_PASSWORD` with the appropriate local test-account password. Do not commit actual passwords or secrets to GitHub.

### Available scripts

Run the scripts individually:

```cmd
py screenshots.py
```

Captures screenshots of the application modules at desktop resolution (1440 × 900).

```cmd
py user_flows.py
```

Exercises user workflows such as assistant interaction, ticket management, feedback, and catalogue search.

```cmd
py admin_flows.py
```

Exercises administrator workflows such as administrative tables, content management, Dialogflow management, and reports.

```cmd
py mobile.py
```

Checks the responsive interface at a mobile viewport of 390 × 844.

The scripts report PASS/FAIL results and save screenshots in the configured screenshot directory.

## 4. Phase 7 Verification Results

The Phase 7 handover records the following browser-verification results:

| Verification | Recorded Result |
|---|---|
| Playwright browser screenshots | 25 |
| Browser console errors | 0 reported |
| Desktop and responsive interface checks | Included |

These browser checks complement the project's separate automated test suites:

- Backend: 384 tests passed, 0 failures.
- Frontend: 20 tests passed.
- Frontend production build: Successful.

These results describe the recorded Phase 7 verification, not a guarantee that every external service is currently connected.

## 5. Verified and Unverified Integrations

### Covered by the local browser verification

- User and administrator login flows.
- Role-based navigation.
- User and administrator module rendering.
- Assistant interaction through the configured fallback path.
- Ticket creation and replies.
- Feedback submission.
- Service catalogue search.
- Administrative workflows.
- Responsive interface checks.
- Browser-console error monitoring.

### Not verified by this H2-based setup

- Live Oracle Database 19c connectivity.
- Live Google Dialogflow ES API communication.
- SMTP email delivery.
- Production deployment.

The H2 database is a local testing substitute. Running these scripts does not establish that the application has successfully connected to Oracle Database 19c.

Similarly, exercising the assistant's fallback path does not establish successful communication with a live Dialogflow ES agent.

## 6. Test Data and Security

The file `seed-h2.sql` contains test data for the local H2 environment.

- Test seed data is intended for development and verification only.
- Demo account passwords are not published in this documentation.
- The JWT secret used in the local test command is not a production secret.
- Never commit private credentials, service-account keys, or production environment files.
- Do not use test accounts or test configuration in a production deployment.

---

**Project:** LUMI — Your Intelligent Multi-Service Assistant  
**Component:** End-to-End Browser Verification  
**Tool:** Playwright with Chromium  
**Development Status:** Phase 7 Approved Baseline  
**External Environment Verification:** Separate from local browser testing
