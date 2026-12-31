# Phase 3D — Implementation Report

Status: implemented, awaiting review. Frontend and Phase 4 not started.
**No live Oracle 19c verification. No live Google Dialogflow connection.**

## Test / build results (actual)

- `mvn -o clean test -DargLine="-Xmx512m"`: **Tests run: 334, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**
- `mvn -o clean package -DargLine="-Xmx512m"`: **Tests run: 334, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**
- Jar: `target/lumi-assistant-backend-1.0.0.jar`

Note: the sandbox has 2 GB RAM; the default surefire fork was OOM-killed
(exit 137) once, so the final runs used `-DargLine="-Xmx512m"`. No test was
skipped or removed.

### Test split
- **Mockito / unit**: all `@WebMvcTest` controller tests, service unit tests,
  `DatabaseConstraintMapperTest` (7), `RateLimitFilterTest` (4),
  `WebhookReplayGuardTest` (5), `JwtServiceTest` (12), `AuthServiceTest` (11),
  `TicketServiceTest` (17).
- **H2 MODE=Oracle**: `OracleCompatibilityQueryTest` (4),
  `TicketIntegrationTest` (3), `ConversationIntegrationTest` (3),
  `NotificationIntegrationTest`, `CatalogueIntegrationTest`,
  `AuditRequiresNewTransactionTest`.
- **Oracle 19c**: not run.
- **Google Dialogflow**: not connected.

## Files created
- `common/DatabaseConstraintMapper.java`
- `service/ticket/TicketNumberAllocator.java`
- `dialogflow/WebhookReplayGuard.java`
- `config/RateLimitProperties.java`
- `security/RateLimitFilter.java`
- `database/05_phase3d_oracle.sql`
- `docs/PHASE3D.md`
- Tests: `common/DatabaseConstraintMapperTest.java`,
  `security/RateLimitFilterTest.java`,
  `dialogflow/WebhookReplayGuardTest.java`,
  `repository/OracleCompatibilityQueryTest.java`

## Files modified
- `common/GlobalExceptionHandler.java` — DataIntegrityViolationException handler
- `repository/ConversationRepository.java`, `ServiceRepository.java`,
  `TicketRepository.java`, `UserRepository.java` — nested CONCAT
- `service/ticket/TicketService.java` — bounded 3-attempt retry, fresh tx
- `web/DialogflowWebhookController.java` — replay guard
- `security/JwtProperties.java`, `security/JwtService.java` — optional issuer
- `service/auth/AuthService.java` — failed-login audit with normalized email
- `config/SecurityConfig.java` — rate-limit filter wired
- `resources/application.yml` — rate-limit + jwt.issuer keys
- Tests: `TicketServiceTest`, `TicketIntegrationTest`, `JwtServiceTest`,
  `AuthServiceTest`, and the 7 `@WebMvcTest` classes (imports for new beans)

## Oracle script
`database/05_phase3d_oracle.sql` — **NOT executed against Oracle 19c**.
Requires `CREATE INDEX` as schema owner. Idempotent; includes pre-flight
duplicate report and verification queries.

## Unverified
- Oracle 19c execution of the script and all queries.
- Live Dialogflow.
- Rate limiter / replay guard are instance-local (not distributed).
- Replay protection not guaranteed without a timestamp header.
