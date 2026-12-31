# LUMI — Environment Variables

Names and purpose only. **No values are stored in the repository.** Set real values
in your deployment environment or a local `.env` file (git-ignored).

## Backend — required in production (`SPRING_PROFILES_ACTIVE=prod`)

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` or `prod` |
| `LUMI_DB_URL` | Oracle JDBC URL (must not be localhost in prod) |
| `LUMI_DB_USERNAME` | Oracle schema user |
| `LUMI_DB_PASSWORD` | Oracle schema password |
| `LUMI_JWT_SECRET` | Base64 secret, ≥ 32 bytes (e.g. `openssl rand -base64 48`) |
| `LUMI_CORS_ORIGINS` | Comma-separated HTTPS frontend origins (no wildcard, no localhost) |
| `LUMI_PASSWORD_RESET_LINK_BASE_URL` | HTTPS URL of the frontend reset page |

`ProductionConfigValidator` fails startup if any of these is missing or invalid.

## Backend — optional / tuning

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port |
| `LUMI_JWT_EXPIRY_MINUTES` | `60` | Access-token lifetime (1..1440) |
| `LUMI_JWT_REFRESH_DAYS` | `7` | Refresh-token lifetime (1..90) |
| `LUMI_JWT_ISSUER` | blank | Optional `iss` claim; blank = no issuer check |
| `LUMI_RATE_LIMIT_ENABLED` | `true` | Enable in-app rate limiter |
| `LUMI_RATE_LIMIT_AUTH` | `20` | Auth requests per window per IP |
| `LUMI_RATE_LIMIT_WEBHOOK` | `120` | Webhook requests per window per IP |
| `LUMI_RATE_LIMIT_WINDOW_SECONDS` | `60` | Rate-limit window |
| `LUMI_PASSWORD_RESET_EXPIRY_MINUTES` | `30` | Reset token lifetime (1..1440) |
| `LUMI_MAIL_ENABLED` | `false` | Enable password-reset email |
| `LUMI_MAIL_FROM` | `no-reply@lumi.local` | Sender address |
| `LUMI_MAIL_HOST` | blank | SMTP host (blank = mail disabled) |
| `LUMI_MAIL_PORT` | `587` | SMTP port |
| `LUMI_MAIL_USERNAME` | blank | SMTP username |
| `LUMI_MAIL_PASSWORD` | blank | SMTP password |
| `LUMI_MAIL_SMTP_AUTH` | `true` | SMTP auth |
| `LUMI_MAIL_SMTP_STARTTLS` | `true` | SMTP STARTTLS |
| `DIALOGFLOW_PROJECT_ID` | blank | Dialogflow ES project id |
| `GOOGLE_APPLICATION_CREDENTIALS` | blank | Path to service-account JSON (server-side) |
| `DIALOGFLOW_LANGUAGE_CODE` | `en` | Dialogflow language |
| `DIALOGFLOW_WEBHOOK_SECRET` | blank | Shared secret for the fulfillment webhook |

## Frontend

| Variable | Default | Purpose |
|---|---|---|
| `VITE_API_BASE_URL` | `/api` | Backend API base URL including `/api` |
| `VITE_DEV_PROXY_TARGET` | `http://localhost:8080` | Vite dev proxy target |

Never put database, JWT, SMTP or Dialogflow secrets in the frontend.

## E2E scripts (`e2e/`)

| Variable | Default | Purpose |
|---|---|---|
| `LUMI_WEB_URL` | `http://localhost:5173` | Frontend origin |
| `LUMI_SHOT_DIR` | `../docs/phase7-screenshots` | Screenshot output directory |
| `LUMI_USER_EMAIL` | `demo@lumi.local` | Demo user account |
| `LUMI_ADMIN_EMAIL` | `admin@lumi.local` | Demo admin account |
| `LUMI_PASSWORD` | `Lumi@12345` | Demo password |
