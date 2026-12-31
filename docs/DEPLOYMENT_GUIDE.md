# LUMI — Deployment Guide (preparation only)

> **Nothing has been published or deployed.** This document describes options and
> requirements for a future deployment, which requires explicit approval.

## 1. Components

| Component | Artifact | Notes |
|---|---|---|
| Frontend | `frontend/dist/` static build | Serve over HTTPS from a static host/CDN |
| Backend | `backend/target/lumi-assistant-backend-1.0.0.jar` | Java 17 runtime |
| Database | Oracle 19c | Run `database/` scripts first |
| Dialogflow | Google Dialogflow ES agent | Server-side credentials only |

## 2. Required production environment

Set `SPRING_PROFILES_ACTIVE=prod` and provide every variable listed as required in
`ENVIRONMENT_VARIABLES.md`. `ProductionConfigValidator` refuses to start if:

- `LUMI_DB_URL` points at localhost / `:1521/xepdb1`
- `LUMI_JWT_SECRET` is missing, not Base64, or shorter than 32 bytes
- `LUMI_CORS_ORIGINS` is empty, contains `*`, localhost, or a non-HTTPS origin
- `LUMI_PASSWORD_RESET_LINK_BASE_URL` is not HTTPS or points at localhost

## 3. Frontend build

```bash
cd frontend
VITE_API_BASE_URL=https://<api-host>/api npm run build
```

Deploy the contents of `dist/`. Configure the host to serve `index.html` for
client-side routes (SPA fallback).

## 4. Backend

```bash
java -jar lumi-assistant-backend-1.0.0.jar
```

- Terminate TLS at a reverse proxy.
- Set `LUMI_CORS_ORIGINS` to the exact frontend origin(s).
- Keep the service-account JSON and all secrets outside the repository.

## 5. Rate limiting

The in-app `RateLimitFilter` is in-memory and instance-local. In production, also
apply rate limiting at the reverse proxy / edge (e.g. per-IP limits on
`/api/auth/**` and `/api/dialogflow/webhook`).

## 6. Database

Run `database/01_schema.sql` → `05_phase3d_oracle.sql` as the schema owner. Hibernate
runs with `ddl-auto=validate` and will not modify the schema.

## 7. Pre-deployment checklist

- [ ] Oracle 19c schema created and verified (`03_verify.sql`)
- [ ] `05_phase3d_oracle.sql` executed and indexes valid
- [ ] All required production env vars set
- [ ] HTTPS + CORS origins configured
- [ ] Dialogflow credentials configured (or fallback accepted)
- [ ] SMTP configured for password reset (or mail disabled)
- [ ] Demo credentials removed/changed
- [ ] Backend and frontend smoke-tested against the deployed URLs

## 8. Not done

No hosting account, domain, TLS certificate or deployment pipeline has been created.
