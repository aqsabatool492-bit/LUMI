# Phase 3D — Final Verification Audit

Date: 2026-12-23. Scope: audit of the Phase 3D implementation. No Phase 4, no frontend.

## 1. Missing planned tests — now implemented

The four planned test classes were **absent** and have been created:

| File | Tests |
|---|---|
| `src/test/java/com/lumi/assistant/common/ConstraintIntegrationTest.java` | 4 (H2 MODE=Oracle) |
| `src/test/java/com/lumi/assistant/service/PaginationIntegrationTest.java` | 4 (H2 MODE=Oracle) |
| `src/test/java/com/lumi/assistant/web/DtoConstraintMatrixTest.java` | 7 (Bean Validation, H2 context) |
| `src/test/java/com/lumi/assistant/web/EndpointAuthorizationMatrixTest.java` | 5 (MockMvc + SecurityConfig) |

Test methods:
- ConstraintIntegrationTest: `duplicateEmailIsClassifiedAsUniqueViolation`,
  `duplicateTicketNumberIsClassifiedAsTicketNumberCollision`,
  `duplicateServiceSlugIsClassifiedAsUniqueViolation`,
  `notNullViolationIsClassifiedAsClientError`.
- PaginationIntegrationTest: `ticketPageSizeIsCappedAt50`,
  `negativePageAndZeroSizeAreClamped`, `conversationPageSizeIsCappedAt50`,
  `feedbackPageSizeIsCappedAt50`.
- DtoConstraintMatrixTest: `registerRequestRejectsBlankAndWeakValues`,
  `loginRequestRequiresEmailAndPassword`, `changePasswordRequiresStrongNewPassword`,
  `createTicketRejectsBadPriorityAndSource`,
  `ticketReplyAndStatusAndAssignAreValidated`, `conversationDtosAreValidated`,
  `feedbackDtosAreValidated`.
- EndpointAuthorizationMatrixTest: `everyAdminEndpointRejectsAnonymous`,
  `everyAdminEndpointRejectsNonAdminUser`, `userEndpointsRequireAuthentication`,
  `publicEndpointsRemainPublic`, `webhookIsNotJwtProtectedButRequiresSecret`.

## 2. Ticket-number retry

`TicketNumberAllocator` is a separate `@Component` with
`@Transactional(propagation = REQUIRES_NEW)`; `TicketService.createTicket` loops
at most `MAX_TICKET_NUMBER_ATTEMPTS = 3`, calling the allocator once per attempt.
Only `DatabaseConstraintMapper.isTicketNumberCollision(ex)` triggers a retry;
any other `DataIntegrityViolationException` is mapped and rethrown immediately.
Each attempt is a fresh transaction, so a rollback-only transaction is never reused.

## 3. Database error handling

`DatabaseConstraintMapper` classifies unique (SQLState 23505 / ORA-00001) → 409,
check/not-null (23502/23514, ORA-01400/02290) → 400, else generic 409.
`GlobalExceptionHandler` returns only generic messages (`CONFLICT`, `BAD_REQUEST`,
`INTERNAL_ERROR`); raw SQL, constraint names and stack traces are never in the body.

## 4. JWT issuer

`lumi.jwt.issuer` defaults to blank → no `iss` claim, no issuer check (backward
compatible; existing dev/demo logins unaffected). When set, new tokens carry
`iss` and `parse()` requires it; tokens issued before the value was set are
rejected and users must log in again.

## 5. Webhook security

`WebhookReplayGuard`: `ConcurrentHashMap`, `synchronized tryAccept`, TTL 300 s,
cap 10,000, purges expired entries on every insert, evicts oldest at cap.
`DialogflowWebhookController`: constant-time secret compare, 503 when no secret,
401 on wrong secret, optional timestamp (±300 s) rejected if stale/unparseable,
401 on replayed `responseId`. Timestamp absent → accepted after secret check
(replay protection not guaranteed).

## 6. Rate limiting

`RateLimitFilter` (fixed window, per client IP) on `/api/auth/**` and
`/api/dialogflow/webhook`; `lumi.rate-limit.enabled=false` disables it (tests/dev).
In-memory and instance-local; production must also rate limit at the edge/proxy.

## 7. Authorization and pagination

`SecurityConfig`: `/api/admin/**` → `hasRole("ADMIN")`; all other `/api/**`
authenticated. Ownership derived from `CurrentUser.id()`; services return 404 for
another user's resource. Page size capped at 50 in Ticket/Conversation/Feedback/
Analytics services; sort is fixed (`createdAt`/`updatedAt` DESC, messages ASC).
N+1: added `@EntityGraph` fetch joins on Ticket (`user`, `assignedTo`), Feedback
(`user`) and Message (`conversation`) paged queries.

## 8. Failed-login auditing

`AuthService.login` audits a normalized email, timestamp and outcome via
`auditService.failure(...)`; no password, hash, JWT or reset token is logged.

## 9. Oracle script

`database/05_phase3d_oracle.sql` — pre-flight duplicate checks, idempotent
function-based unique indexes, verification queries, privileges and execution
instructions. **Not executed against Oracle 19c.**

## 10. Documentation

`docs/PHASE3D.md`, `docs/phase-3d-report.md` exist; added
`docs/setup-guide-phase3d.md` (deployment/config addendum).

## Test / build results

- `mvn -o clean test -DargLine="-Xmx512m"`: **Tests run: 354, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**
- `mvn -o clean package -DargLine="-Xmx512m"`: **BUILD SUCCESS**; jar `target/lumi-assistant-backend-1.0.0.jar`

Mockito/unit: controller `@WebMvcTest` classes, service unit tests,
DatabaseConstraintMapperTest, RateLimitFilterTest, WebhookReplayGuardTest,
JwtServiceTest, AuthServiceTest, TicketServiceTest, DtoConstraintMatrixTest.
H2 MODE=Oracle: ConstraintIntegrationTest, PaginationIntegrationTest,
OracleCompatibilityQueryTest, TicketIntegrationTest, ConversationIntegrationTest,
NotificationIntegrationTest, CatalogueIntegrationTest, AuditRequiresNewTransactionTest.
Oracle 19c: not verified. Google Dialogflow: not connected/verified.
