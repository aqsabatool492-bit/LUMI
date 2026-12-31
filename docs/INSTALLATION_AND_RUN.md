# LUMI — Installation and Run

## Prerequisites

| Tool | Version |
|---|---|
| JDK | 17 |
| Maven | 3.8+ |
| Node.js | 20+ |
| Oracle Database | 19c (for production; H2 is used for local verification) |
| Python 3.10+ | only for the Playwright browser checks |

## 1. Database

Follow `DATABASE_SETUP.md` to create the Oracle schema and run the scripts in
`database/`.

## 2. Backend

```bash
cd backend
cp .env.example .env      # edit values; never commit .env
mvn -o clean package
java -jar target/lumi-assistant-backend-1.0.0.jar
```

Health check: `GET http://localhost:8080/api/health`

### Run against H2 (Oracle mode) for local verification

```bash
java -jar target/lumi-assistant-backend-1.0.0.jar \
  --spring.profiles.active=dev \
  --spring.datasource.url='jdbc:h2:mem:lumi;MODE=Oracle;DB_CLOSE_DELAY=-1' \
  --spring.datasource.driver-class-name=org.h2.Driver \
  --spring.datasource.username=sa \
  --spring.datasource.password= \
  --spring.jpa.hibernate.ddl-auto=create-drop \
  --spring.jpa.defer-datasource-initialization=true \
  --spring.sql.init.mode=always \
  --spring.sql.init.data-locations=file:../e2e/seed-h2.sql \
  --lumi.jwt.secret=<base64-secret> \
  --lumi.rate-limit.enabled=false
```

> H2 in Oracle mode is a test database, not real Oracle.

## 3. Frontend

```bash
cd frontend
npm install
cp .env.example .env.local
npm run dev        # http://localhost:5173
npm run build      # production build in dist/
npm test           # Vitest
```

## 4. Tests

```bash
# Backend
cd backend && mvn -o clean test -DargLine="-Xmx512m"

# Frontend
cd frontend && npx vitest run

# Browser checks (needs running backend + frontend)
cd e2e && python3 screenshots.py && python3 user_flows.py && python3 admin_flows.py && python3 mobile.py
```

## 5. Demo accounts

Seeded by `database/02_seed.sql` (and `e2e/seed-h2.sql`):

| Role | Email | Password |
|---|---|---|
| Admin | `admin@lumi.local` | `Lumi@12345` |
| User | `demo@lumi.local` | `Lumi@12345` |

Never use demo credentials in production.

## 6. Manual configuration still required

- Oracle 19c connection and running the SQL scripts.
- `LUMI_JWT_SECRET`, `LUMI_CORS_ORIGINS`, `LUMI_PASSWORD_RESET_LINK_BASE_URL` for prod.
- Dialogflow ES credentials and webhook secret.
- SMTP settings for password-reset email.
