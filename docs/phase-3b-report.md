# LUMI — Phase 3B Report (Authentication, Ticket Management, Feedback)

Scope: Phase 3B business services only. Phase 3C, 3D and frontend were NOT started.
Oracle 19c integration testing was NOT performed.

## Files created

### DTOs
- `dto/ticket/CreateTicketRequest.java`
- `dto/ticket/TicketResponse.java`
- `dto/ticket/TicketReplyRequest.java`
- `dto/ticket/TicketReplyResponse.java`
- `dto/ticket/UpdateTicketStatusRequest.java`
- `dto/ticket/AssignTicketRequest.java`
- `dto/feedback/CreateFeedbackRequest.java`
- `dto/feedback/FeedbackResponse.java`
- `dto/feedback/FeedbackRespondRequest.java`
- `dto/feedback/FeedbackStatsResponse.java`

### Services
- `service/auth/AuthService.java` — register, login, changePassword
- `service/ticket/TicketService.java` — create, list mine, get mine, list replies (internal hidden), add user reply (internal forced false), admin search, get, list all replies, update status (resolvedAt/closedAt), assign, add admin reply (internal allowed)
- `service/feedback/FeedbackService.java` — create, list mine, get mine (ownership), admin search, get, respond, stats

### Tests
- `service/auth/AuthServiceTest.java` — 9 tests
- `service/ticket/TicketServiceTest.java` — 9 tests
- `service/feedback/FeedbackServiceTest.java` — 7 tests

## Design notes
- Ownership: user-facing ticket/feedback reads and mutations are scoped to the authenticated user id; another user's row is reported as NOT_FOUND (no id probing).
- Internal ticket replies are never returned to users; user replies always have internal=false.
- Ticket numbers: `TKT-yyyyMMdd-XXXXXX` from SecureRandom, uniqueness checked against `uq_tickets_number`.
- Emails normalized via EmailNormalizer (trim + lower-case) before lookup/storage.
- Passwords hashed with BCrypt; login returns a generic error for unknown email / wrong password / inactive account.
- Registration assigns the USER role through UserRoleRepository (single write path for USER_ROLES).
- Audit records written via AuditService for register, login (success/failure), password change, ticket create/reply/status/assign, feedback create/respond.
- Page size clamped to 50, page >= 0, sorted by createdAt DESC.

## Test / build results
- `mvn -o clean test`: Tests run 242, Failures 0, Errors 0, Skipped 0.
- `mvn -o clean package`: Tests run 242, Failures 0, Errors 0, Skipped 0, BUILD SUCCESS, jar built.

## Known limitations
- No REST controllers for ticket/feedback/auth register-login endpoints yet (Phase 3B is service layer; controllers belong to a later phase).
- No H2 integration tests for the new Phase 3B services (unit tests with Mockito only).
- Oracle 19c verification pending: schema validation, SELECT FOR UPDATE, audit triggers, migrations, REQUIRES_NEW behaviour.
- DB-level case-insensitive unique indexes not added.
- DataIntegrityViolationException not mapped to HTTP 409.
- Ticket number generation is check-then-insert; a concurrent collision would hit uq_tickets_number and surface as 500 (retry loop mitigates but does not eliminate).
