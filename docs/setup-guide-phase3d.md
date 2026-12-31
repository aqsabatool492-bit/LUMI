# Phase 3D — Deployment & Configuration Addendum

This addendum covers the Phase 3D security-hardening and Oracle 19c settings.
It supplements `docs/setup-guide.md` (Phase 1) and `docs/PHASE3D.md`.

## 1. Environment variables

| Variable | Default | Purpose |
|---|---|---|
| `LUMI_JWT_ISSUER` | *(blank)* | Optional JWT `iss` claim. Blank = backward compatible (no issuer claim, no issuer check). Set = new tokens carry `iss` and parsing requires it. |
| `LUMI_RATE_LIMIT_ENABLED` | `true` | Enables the in-app rate limiter. Set `false` in dev/tests. |
| `LUMI_RATE_LIMIT_AUTH` | `20` | Requests per window per client IP for `/api/auth/**`. |
| `LUMI_RATE_LIMIT_WEBHOOK` | `120` | Requests per window per client IP for `/api/dialogflow/webhook`. |
| `LUMI_RATE_LIMIT_WINDOW_SECONDS` | `60` | Fixed window length. |
| `DIALOGFLOW_WEBHOOK_SECRET` | *(blank)* | Shared secret for the webhook. Blank = webhook returns 503. |

## 2. JWT issuer migration

- **Default (blank):** tokens issued before Phase 3D keep working; no change.
- **If you set `LUMI_JWT_ISSUER`:** tokens issued before the value was set have no
  `iss` claim and will be rejected. Users must log in again. Plan the rollout
  accordingly (set the value during a maintenance window, or accept one forced
  re-login).

## 3. Rate limiting

The in-app limiter is **in-memory and instance-local**. It does not coordinate
across multiple application instances. For production:

- Keep the in-app limiter as a first line of defence.
- Also configure rate limiting at the edge/reverse proxy (nginx `limit_req`,
  cloud WAF, API gateway) for `/api/auth/**` and `/api/dialogflow/webhook`.
- If you run several instances behind a load balancer, the effective limit is
  per-instance; size the edge limit accordingly.

## 4. Webhook replay protection

- `X-Dialogflow-Webhook-Timestamp` is **optional**. If present it must be within
  ±300 s; if absent the request is accepted after the shared-secret check.
- `WebhookReplayGuard` rejects a repeated `responseId` within 300 s. It is
  thread-safe, bounded to 10,000 entries, and purges expired entries on insert.
- Both are instance-local. Replay protection is **not guaranteed** for requests
  without a timestamp, and a replay could reach a different instance.
- Use HTTPS in deployment (TLS termination at the proxy) and rotate
  `DIALOGFLOW_WEBHOOK_SECRET` periodically.

## 5. Oracle 19c script

Run `database/05_phase3d_oracle.sql` as the schema owner (needs `CREATE INDEX`).
It is idempotent and includes pre-flight duplicate checks and verification
queries. **It has not been executed against Oracle 19c in this environment.**

## 6. Test commands

```bash
cd backend
mvn -o clean test -DargLine="-Xmx512m"
mvn -o clean package -DargLine="-Xmx512m"
```

`-DargLine="-Xmx512m"` is needed on a 2 GB sandbox; on a normal machine the
default heap is fine.
