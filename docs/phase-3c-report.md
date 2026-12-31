# LUMI — Phase 3C Report

Scope delivered: REST controllers (auth, user, tickets, feedback, admin ticket/feedback,
conversations/messages, analytics), Google Dialogflow ES integration (server-side only),
webhook fulfillment, analytics/reporting. Phase 3D and frontend were NOT started.

## 1. Files created

### Dialogflow integration
- `config/DialogflowProperties.java` — binds `lumi.dialogflow.*` (project id, credentials path, language, webhook secret). No secrets in source.
- `dialogflow/DialogflowClient.java` — interface (`isConfigured`, `detectIntent`).
- `dialogflow/GoogleDialogflowClient.java` — real Dialogflow ES v2 `SessionsClient`; throws `DialogflowNotConfiguredException` when no project id; never fabricates a response.
- `dialogflow/DialogflowResult.java` — normalised intent/confidence/text/fallback/action/parameters.
- `dialogflow/DialogflowNotConfiguredException.java`, `dialogflow/DialogflowCallException.java`.
- `dialogflow/DialogflowWebhookService.java` — intent/action dispatch + fallback.
- `dto/dialogflow/WebhookRequestDto.java`, `dto/dialogflow/WebhookResponseDto.java`.
- `web/DialogflowWebhookController.java` — `POST /api/dialogflow/webhook`, shared-secret header, constant-time compare, 503 when no secret configured.

### Conversation & message
- `dto/conversation/ConversationResponse.java`, `MessageResponse.java`, `CreateConversationRequest.java`, `SendMessageRequest.java`, `RateConversationRequest.java`.
- `service/conversation/ConversationService.java` — ownership-scoped CRUD, messages, Dialogflow call, explicit fallback when not configured/failed.
- `web/ConversationController.java` — `/api/conversations/**`.

### Controllers
- `web/AuthController.java` — extended with `/register`, `/login` (existing forgot/reset preserved).
- `web/UserController.java` — `/api/users/me` (get/update profile, change password).
- `web/TicketController.java` — `/api/tickets/**` (user).
- `web/FeedbackController.java` — `/api/feedback/**` (user).
- `web/admin/AdminTicketController.java` — `/api/admin/tickets/**`.
- `web/admin/AdminFeedbackController.java` — `/api/admin/feedback/**`.
- `web/admin/AdminAnalyticsController.java` — `/api/admin/analytics/**`, `/api/admin/audit-logs`.
- `web/CurrentUser.java` — principal/audit-actor helper (user id always from JWT).

### Analytics
- `dto/analytics/OverviewResponse.java`, `TicketStatsResponse.java`, `ConversationStatsResponse.java`, `AuditLogResponse.java`.
- `service/analytics/AnalyticsService.java` — real repository aggregate queries.

### Tests
- `web/TestAuth.java` — test principal helper.
- `web/AuthControllerTest.java` (updated, 10), `TicketControllerTest.java` (7), `FeedbackControllerTest.java` (6), `ConversationControllerTest.java` (6), `AdminControllersTest.java` (10), `DialogflowWebhookControllerTest.java` (4).
- `service/conversation/ConversationServiceTest.java` (5, Mockito), `ConversationIntegrationTest.java` (2, H2).
- `dialogflow/DialogflowWebhookServiceTest.java` (4).

## 2. Files modified
- `config/SecurityConfig.java` — added `POST /api/dialogflow/webhook` permitAll (authenticated by shared-secret header inside the controller); `/api/admin/**` remains `hasRole("ADMIN")`.
- `repository/ConversationRepository.java` — added `averageRating()` aggregate.
- `repository/TicketRepository.java` — added `countByPriority(String)`.
- `web/AuthController.java` — added register/login endpoints (rewritten, forgot/reset preserved).
- `test/.../web/AuthControllerTest.java` — updated for new constructor + register/login tests.

## 3. Security properties
- All user endpoints derive the user id from the JWT principal (`CurrentUser`), never from the body/path.
- `/api/admin/**` requires ROLE_ADMIN (SecurityConfig); verified by 403 tests.
- Internal ticket replies are never returned by user endpoints; user replies forced `internal=false` (TicketService).
- Feedback user view uses `FeedbackResponse.fromUser` (hides admin responder id).
- Webhook authenticated by shared secret (constant-time compare); 503 if unconfigured, 401 if wrong/missing.
- Dialogflow credentials only from env/file path; never in source; never logged.
- Errors go through `GlobalExceptionHandler` (safe messages only).

## 4. Test / build results (exact)
- `mvn -o test`: **Tests run: 302, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**
- `mvn -o clean package`: **Tests run: 302, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**
- Jar: `target/lumi-assistant-backend-1.0.0.jar`

### Test classification
- **Mockito-only**: all `@WebMvcTest` controller tests (Auth/Ticket/Feedback/Conversation/Admin/DialogflowWebhook), `ConversationServiceTest`, `DialogflowWebhookServiceTest`, plus existing Phase 1–3B Mockito tests.
- **H2 (MODE=Oracle) integration**: `ConversationIntegrationTest` (2), plus existing `TicketIntegrationTest`, `NotificationIntegrationTest`, `CatalogueIntegrationTest`, `AuditRequiresNewTransactionTest`.
- **Oracle 19c**: NOT verified. **Google Dialogflow**: NOT connected/verified (no credentials in this environment).

## 5. Manual configuration steps (not performed here)
1. Create a Google Cloud project, enable the Dialogflow API, create a Dialogflow **ES** agent.
2. Create a service account with the *Dialogflow API Client* role; download the JSON key to the server.
3. Set env vars: `DIALOGFLOW_PROJECT_ID`, `GOOGLE_APPLICATION_CREDENTIALS` (path to the JSON key), `DIALOGFLOW_LANGUAGE_CODE`, `DIALOGFLOW_WEBHOOK_SECRET`.
4. In the Dialogflow agent, set the fulfillment webhook URL to `https://<backend-host>/api/dialogflow/webhook` and add the `X-Dialogflow-Webhook-Secret` header value matching `DIALOGFLOW_WEBHOOK_SECRET`.
5. Set `LUMI_JWT_SECRET`, `LUMI_DB_*`, `LUMI_CORS_ORIGINS` as before.

## 6. Known limitations
- No live Oracle 19c verification (schema validation, SELECT FOR UPDATE, audit triggers, migrations, REQUIRES_NEW).
- No live Google Dialogflow connection; `GoogleDialogflowClient` is compiled against the real SDK but not exercised against Google.
- Webhook fulfillment is a minimal intent/action dispatcher (support/hours/fallback); richer fulfillment is future work.
- No refresh-token endpoint; JWT access token only.
- Preserved for later: DB-level case-insensitive unique indexes; global DataIntegrityViolationException → 409 mapping.
