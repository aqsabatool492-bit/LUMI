# LUMI — Phase 3C Implementation Plan

Scope: REST controllers, conversation/message services, Google Dialogflow ES
integration (server-side only), webhook fulfillment, analytics/reporting.
Phase 3D and frontend are explicitly out of scope.

## 1. Existing approved code reused (not rewritten)

| Area | Existing class |
|---|---|
| Auth business logic | `service/auth/AuthService` (register/login/changePassword) |
| Ticket business logic | `service/ticket/TicketService` |
| Feedback business logic | `service/feedback/FeedbackService` |
| Audit | `service/audit/AuditService`, `AuditActor` |
| Security | `config/SecurityConfig`, `security/JwtAuthenticationFilter`, `UserPrincipal` |
| Envelope / errors | `common/ApiResponse`, `common/GlobalExceptionHandler` |
| Pagination | `dto/common/PageResponse` |
| Entities/repos | `Conversation`, `Message`, `DialogflowSettings/Intent/Entity` + repositories |

## 2. New modules and files

### 2.1 Dialogflow integration (`dialogflow/`, `config/`)
- `config/DialogflowProperties` — binds `lumi.dialogflow.*` (project id, credentials path, language, webhook secret). No secrets in source.
- `dialogflow/DialogflowClient` — interface (`isConfigured`, `detectIntent`).
- `dialogflow/GoogleDialogflowClient` — real Dialogflow ES v2 `SessionsClient` implementation; throws `DialogflowNotConfiguredException` when no project id; never fabricates a response.
- `dialogflow/DialogflowResult` — normalised intent/confidence/text/fallback/action/parameters.
- `dialogflow/DialogflowNotConfiguredException`, `DialogflowCallException`.
- `dialogflow/DialogflowWebhookService` — parses a Dialogflow ES webhook request, dispatches by intent/action, returns a webhook response; fallback when unmatched.
- `web/DialogflowWebhookController` — `POST /api/dialogflow/webhook`, shared-secret header check.

### 2.2 Conversation & message (`dto/conversation/`, `service/conversation/`, `web/`)
- `dto/conversation/ConversationResponse`, `MessageResponse`, `SendMessageRequest`, `CreateConversationRequest`, `RateConversationRequest`.
- `service/conversation/ConversationService` — create/list/get/rename/archive/rate conversations (ownership-scoped), list messages, send message (persists user message, calls `DialogflowClient`, persists assistant message with intent/confidence/fallback; when Dialogflow is not configured stores an explicit "assistant unavailable" fallback message — never a fake answer).
- `web/ConversationController` — `/api/conversations/**` (authenticated user).

### 2.3 Ticket & feedback controllers (`web/`, `web/admin/`)
- `web/TicketController` — `/api/tickets/**` user endpoints (create, list mine, get mine, list my replies, add reply). Internal replies never returned; user replies forced `internal=false`.
- `web/FeedbackController` — `/api/feedback/**` user endpoints (create, list mine, get mine) using `FeedbackResponse.fromUser` (hides admin responder id).
- `web/admin/AdminTicketController` — `/api/admin/tickets/**` (search, get, all replies, status, assign, admin reply).
- `web/admin/AdminFeedbackController` — `/api/admin/feedback/**` (search, get, respond, stats).

### 2.4 Analytics (`dto/analytics/`, `service/analytics/`, `web/admin/`)
- `dto/analytics/OverviewResponse`, `TicketStatsResponse`, `ConversationStatsResponse`, `AuditLogResponse`.
- `service/analytics/AnalyticsService` — counts from real repository queries (users, tickets by status, feedback average, conversations, messages, fallback count, audit log search).
- `web/admin/AdminAnalyticsController` — `/api/admin/analytics/**` and `/api/admin/audit-logs`.

### 2.5 Security config
- `SecurityConfig`: keep `/api/admin/**` → `hasRole("ADMIN")`; add `/api/dialogflow/webhook` as `permitAll` at the filter-chain level because it is authenticated by the shared-secret header inside the controller (Google cannot send a JWT). All other `/api/**` remain authenticated.

### 2.6 Config
- `application.yml`: add `lumi.dialogflow.webhook-secret` env placeholder (already present) and document `DIALOGFLOW_PROJECT_ID`, `GOOGLE_APPLICATION_CREDENTIALS`, `DIALOGFLOW_WEBHOOK_SECRET`.

## 3. Tests
- Mockito `@WebMvcTest` controller tests: auth (register/login/change-password), ticket user/admin, feedback user/admin, conversation, analytics, webhook.
- Mockito service tests: `ConversationService` (Dialogflow mocked), `DialogflowWebhookService`, `AnalyticsService`.
- H2 integration tests: conversation/message persistence + ownership; feedback ownership.
- Authorization tests: 401 unauthenticated, 403 non-admin on `/api/admin/**`.
- Dialogflow not-configured path: explicit fallback message, no fake answer.

## 4. Explicitly NOT done
- No Phase 3D, no frontend.
- No live Oracle 19c verification.
- No live Google Dialogflow connection (no credentials in this environment).
