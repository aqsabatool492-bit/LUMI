# LUMI — Security Review (Phase 7)

Review of the security settings as implemented in the backend. No security control
was weakened during Phase 7.

## 1. Authentication and JWT

| Setting | Implementation |
|---|---|
| Token type | Stateless HMAC-SHA JWT (HS256/384/512 by key size) |
| Claims | `sub` (user id), `email`, `roles`, `iat`, `exp`, optional `iss` |
| Secret | `LUMI_JWT_SECRET`, Base64, ≥ 32 bytes; validated at startup |
| Access expiry | `LUMI_JWT_EXPIRY_MINUTES`, default 60, max 1440 |
| Issuer | `LUMI_JWT_ISSUER`; blank = no `iss` claim/check (backward compatible) |
| Session | `SessionCreationPolicy.STATELESS`; CSRF disabled (no cookies) |
| Password hashing | BCrypt (strength 10) |

**Issuer behaviour:** when `LUMI_JWT_ISSUER` is blank, tokens carry no `iss` and
parsing does not require one — existing development/demo logins keep working. When
set, new tokens carry `iss` and parsing requires it; tokens issued before the value
was set are rejected and users must log in again.

## 2. Authorization

- `/api/admin/**` → `hasRole("ADMIN")`.
- `/api/health`, `/api/auth/**`, `POST /api/dialogflow/webhook`, OpenAPI docs → public.
- Everything else → authenticated.
- Ownership is enforced in services from the authenticated principal
  (`CurrentUser.id()`), never from a request parameter. Cross-user access returns 404.
- Admin user management protects the last administrator and prevents privilege
  escalation.

## 3. CORS

- No wildcard, no localhost default in production.
- `ProductionConfigValidator` requires explicit HTTPS origins.
- Allowed methods: GET, POST, PUT, PATCH, DELETE, OPTIONS.
- Allowed headers: Authorization, Content-Type, Accept, X-Requested-With.

## 4. Webhook security

- Shared-secret header compared in constant time.
- 503 when the webhook secret is not configured; 401 on wrong secret.
- Optional timestamp header checked within ±300 s.
- `WebhookReplayGuard`: thread-safe (`ConcurrentHashMap` + `synchronized`), TTL 300 s,
  capped at 10,000 entries, expired entries purged on insert, oldest evicted at cap.
- Duplicate `responseId` within TTL → 401.
- Timestamp header absent → accepted after secret check; replay protection is then
  not guaranteed.

## 5. Rate limiting

- `RateLimitFilter` on `/api/auth/**` and `/api/dialogflow/webhook`.
- Fixed-window, per client IP, in-memory, instance-local.
- Disabled with `LUMI_RATE_LIMIT_ENABLED=false` (used in dev/tests).
- **Production requirement:** also rate limit at the reverse proxy / edge, because
  the in-app limiter does not coordinate across instances.

## 6. Error handling

- `GlobalExceptionHandler` returns the `ApiResponse` envelope with generic messages.
- Duplicate constraints → 409; validation/check constraints → 400.
- No SQL, constraint names, stack traces or database internals in responses.
- `server.error.include-message/stacktrace/binding-errors = never`.

## 7. Audit logging

- Append-only audit log written in a `REQUIRES_NEW` transaction.
- Failed-login auditing records normalized email, timestamp and outcome only.
- No passwords, password hashes, JWTs, reset tokens or credentials are written.

## 8. Secrets

- No secrets in the repository; `.env` files are git-ignored.
- Frontend never receives database, JWT, SMTP or Dialogflow secrets.
- Dialogflow service-account JSON stays on the backend host.

## 9. Remaining items

- No refresh-token endpoint (access token only).
- In-app rate limiter is not distributed.
- Oracle 19c and live Dialogflow not verified.
- Production SMTP not verified.
