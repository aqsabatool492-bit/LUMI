# Phase 3D — Security Hardening & Oracle 19c Compatibility

Status: implemented, awaiting review. **No live Oracle 19c verification was
performed.** All database tests ran on H2 in `MODE=Oracle` only.

## 1. Security hardening

### 1.1 Database constraint errors
- `DatabaseConstraintMapper` classifies `DataIntegrityViolationException`
  (unique → 409, check/not-null → 400, other → generic 409).
- `GlobalExceptionHandler` maps it to a safe status and a generic message.
  Raw SQL text, constraint names and driver messages are logged server-side
  only and never returned to clients.

### 1.2 Ticket-number collision retry
- `TicketNumberAllocator` inserts one ticket in a **new transaction**
  (`REQUIRES_NEW`).
- `TicketService.createTicket` retries **only** a confirmed ticket-number
  uniqueness collision, at most **3 attempts**. Each attempt uses a fresh
  transaction, so a rollback-only transaction is never reused. Unrelated
  database errors are not retried.

### 1.3 Webhook replay protection
- `WebhookReplayGuard` is thread-safe, bounded (default 10,000 entries) and
  purges expired entries on every insert. Keyed on Dialogflow `responseId`
  with a 300 s TTL.
- The optional `X-Dialogflow-Webhook-Timestamp` header is still validated when
  present. **Replay protection is not guaranteed for requests without a
  timestamp** (Dialogflow ES does not send one by default).
- The guard is instance-local; with multiple instances a replay could reach a
  different instance.

### 1.4 Rate limiting
- `RateLimitFilter` applies a fixed-window, per-client-IP limit to
  `/api/auth/**` and `/api/dialogflow/webhook`.
- Configurable via `lumi.rate-limit.*` (`enabled`, `auth-requests-per-window`,
  `webhook-requests-per-window`, `window-seconds`).
- **In-memory and instance-local — not distributed across multiple
  application instances.** For production, also apply rate limiting at the
  edge/proxy.

### 1.5 JWT issuer (optional)
- `lumi.jwt.issuer` (env `LUMI_JWT_ISSUER`) is optional and blank by default.
- Blank: no `iss` claim is added and none is required — **existing tokens keep
  working**.
- Set: new tokens carry `iss` and parsing requires it. **Migration impact:**
  tokens issued before the issuer was set are rejected; users must log in
  again. Set the issuer during a maintenance window or accept a one-time
  re-login.

### 1.6 Failed-login auditing
- Failed logins are audited with the **normalized email**, timestamp and
  outcome. Passwords, password hashes, JWTs and tokens are never logged.

## 2. Oracle 19c compatibility

### 2.1 Search queries
The four search queries (`ConversationRepository.searchForUser`,
`ServiceRepository.searchActive`, `TicketRepository.search`,
`UserRepository.search`) used 3-argument `CONCAT('%', :q, '%')`. They now use
portable nested `CONCAT('%', CONCAT(:q, '%'))`, which Hibernate translates to
Oracle `||` and which works on H2 too. Behaviour is unchanged.

### 2.2 Case-insensitive uniqueness
`database/05_phase3d_oracle.sql` adds function-based unique indexes
`UPPER`/`LOWER(name|slug)` for services and categories. **Not executed against
Oracle 19c.** See the script header for privileges and safe execution steps.

### 2.3 Other Oracle checks
- LOB columns are not used in `ORDER BY`/`GROUP BY`.
- `NUMBER(1)` boolean mapping and `VARCHAR2(n CHAR)` vs DTO `@Size` reviewed;
  no change required.
- `SELECT ... FOR UPDATE` (password reset) and `REQUIRES_NEW` audit writes
  unchanged.

## 3. Test results

- Mockito unit tests: see final report.
- H2 `MODE=Oracle` integration tests: see final report.
- **Oracle 19c: not run.**
- **Google Dialogflow: not connected.**

## 4. Remaining limitations
- No live Oracle 19c verification.
- Rate limiter and replay guard are instance-local.
- Replay protection not guaranteed without a timestamp header.
- No refresh-token endpoint.
