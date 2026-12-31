# LUMI — Phase 6: Full Frontend & Backend Integration Report

**Project:** LUMI — Your Intelligent Multi-Service Assistant
**Scope:** Phase 6 only (integration). Phase 7, deployment and final submission were NOT started.
**Date:** 2026-12-23

---

## 1. Environment used for verification

| Component | What was actually run |
|---|---|
| Backend | Spring Boot 3.2.5 / Java 17, started with `SPRING_PROFILES_ACTIVE=h2` against **H2 in `MODE=Oracle`** (in-memory), seeded with the same roles/users/catalogue/FAQ/announcement/Dialogflow-settings rows as `02_seed.sql` |
| Frontend | React 18 + Vite 5 dev server on `http://localhost:5173`, proxying `/api` to the backend |
| Browser | Chromium (Playwright), 1440×900 desktop and 390×844 mobile |
| Oracle 19c | **NOT used** — no Oracle instance available in this environment |
| Google Dialogflow | **NOT connected** — no credentials; fallback path exercised instead |

> All integration results below are **H2 (Oracle mode) + real HTTP + real browser**. They are not Oracle 19c results and not live Dialogflow results.

---

## 2. Integration bugs found and fixed

Four real defects were found by running the application end-to-end (not by unit tests) and fixed without weakening security.

### 2.1 Search queries returned zero results (backend, high impact)
**Symptom:** `GET /api/catalogue/services?q=device`, `GET /api/conversations?q=...`, `GET /api/admin/users?q=...`, `GET /api/admin/tickets?q=...` all returned `totalElements: 0` even when matching rows existed.

**Cause:** Hibernate 6 renders JPQL `LIKE` as `... like lower(('%'||(?||'%'))) escape ''`. An empty `ESCAPE` string makes the predicate always false in H2 Oracle mode, and `ESCAPE ''` is invalid on Oracle 19c (ORA-01425). The Phase 3D tests only asserted `totalElements` on a query that happened to be evaluated differently, so the defect was not caught.

**Fix:** the four search queries now use portable `LOCATE(LOWER(:q), LOWER(col)) > 0`. Hibernate's `OracleDialect` maps `LOCATE` to `INSTR`, so the same JPQL is valid on Oracle 19c and on H2.

**Files:** `repository/ServiceRepository.java`, `repository/ConversationRepository.java`, `repository/UserRepository.java`, `repository/TicketRepository.java`

**Regression tests:** `OracleCompatibilityQueryTest` now asserts `getContent().size()` (not only `totalElements`) for all four queries, plus a no-match case.

### 2.2 Deleting a conversation failed with 409 (backend, high impact)
**Symptom:** `DELETE /api/conversations/{id}` returned `409 CONFLICT` for any conversation that had messages.

**Cause:** `MESSAGES.conversation_id` is a NOT NULL FK and `TICKETS.conversation_id` is an optional FK. `ConversationService.delete` deleted the conversation row without removing messages or detaching tickets, so the database rejected it.

**Fix:** `ConversationService.delete` now deletes the conversation's messages (`MessageRepository.deleteByConversationId`) and detaches any ticket link (`TicketRepository.detachConversation`) before deleting the conversation, inside the same transaction. Ownership check (`requireOwned`) is unchanged.

**Files:** `service/conversation/ConversationService.java`, `repository/MessageRepository.java`, `repository/TicketRepository.java`

**Regression test:** `ConversationIntegrationTest.deleteRemovesMessagesSoForeignKeyDoesNotBlock`

### 2.3 Feedback form sent an invalid category (frontend)
**Symptom:** submitting feedback from the UI always failed with `400 VALIDATION_ERROR` — the form sent a free-text category, but `CreateFeedbackRequest` requires one of `GENERAL|SUGGESTION|BUG|SERVICE|AI_ASSISTANT|OTHER`.

**Fix:** the feedback form now uses a select with exactly those six values (default `GENERAL`).

**File:** `frontend/src/pages/user/FeedbackPage.jsx`

### 2.4 Ticket form allowed an empty category (frontend)
**Symptom:** `CreateTicketRequest.category` is `@NotBlank`, but the form allowed submitting without a category.

**Fix:** client-side validation now requires the category and marks the field invalid; the value is sent trimmed (no longer `null`).

**File:** `frontend/src/pages/user/TicketsPage.jsx`

---

## 3. End-to-end API verification (real HTTP, H2 Oracle mode)

A scripted run of **84 requests** covering every module: **84 passed, 0 failed**.

| Area | Verified |
|---|---|
| Auth | login (user + admin), wrong password → 400, register → 201, duplicate register → 409, invalid register → 400 |
| U1 | `GET/PUT /api/users/me`, notifications list / unread / unread count |
| U2 | create conversation, send message (assistant reply stored, `fallback: true` when Dialogflow unconfigured), list messages, rename, save, archive, rate, list, search, delete |
| U3 | categories, services search, featured, by-category, by-slug, service FAQs, all FAQs, unknown slug → 404 |
| U4 | create ticket (real `TKT-…` number), list, detail, user reply, list replies |
| U6 | create feedback, list, detail |
| Ownership | a second user gets **404** on another user's ticket, conversation and feedback |
| RBAC | user → `/api/admin/**` = **403**; anonymous → **401** |
| A1 | overview, ticket stats, conversation stats, audit logs |
| A2 | user search, detail, activate/deactivate, assign role, remove role, roles list |
| A3 | category create/update/delete, service create/publish/delete, FAQ create/publish/delete, announcement create/publish/delete |
| A4 | status, intents, entities, settings, webhook handler test |
| A5 | ticket search, detail, status change, assign, internal note, public reply |
| A6 | feedback search, stats, respond |
| Internal notes | user-visible reply list contains **no** internal note (`internal` all `false`) |
| Webhook | `POST /api/dialogflow/webhook` without secret → **503** (not configured) |

---

## 4. Browser verification (real Chromium)

**Screenshots captured: 25** (in `docs/phase6-screenshots/`).

| # | Screen | File |
|---|---|---|
| 1 | Login | `01_login.png` |
| 2 | Register | `02_register.png` |
| 3 | User dashboard | `03_user_dashboard.png` |
| 4 | AI Assistant | `04_assistant.png` |
| 5 | Service Catalogue | `05_services.png` |
| 6 | Ticket Management | `06_tickets.png` |
| 7 | Conversation History | `07_history.png` |
| 8 | Feedback | `08_feedback.png` |
| 9 | Profile | `09_profile.png` |
| 10 | Admin Analytics | `10_admin_analytics.png` |
| 11 | Admin Users | `11_admin_users.png` |
| 12 | Admin Content | `12_admin_content.png` |
| 13 | Admin Dialogflow | `13_admin_dialogflow.png` |
| 14 | Admin Tickets | `14_admin_tickets.png` |
| 15 | Admin Reports | `15_admin_reports.png` |
| 16 | Assistant with real fallback reply | `16_assistant_chat.png` |
| 17 | Ticket detail after UI creation | `17_ticket_detail.png` |
| 18 | Feedback list after UI submission | `18_feedback_list.png` |
| 19 | Services search result | `19_services_search.png` |
| 20 | Admin tickets with data | `20_admin_tickets_data.png` |
| 21 | Admin content with data | `21_admin_content_data.png` |
| 22 | Admin Dialogflow with data | `22_admin_dialogflow_data.png` |
| 23 | Admin reports with audit rows | `23_admin_reports_data.png` |
| 24 | Mobile dashboard (390×844) | `24_mobile_dashboard.png` |
| 25 | Mobile services (390×844) | `25_mobile_services.png` |

**Interactive browser flows (all passed, 0 console errors):**
- login as demo user → dashboard
- Assistant: new conversation → send message → assistant fallback reply rendered with `fallback` badge
- Tickets: create via form → detail view shows the real `TKT-…` number
- Feedback: submit via form → appears in the list
- Services: search "device" → matching service shown
- Admin: tickets table populated, content tabs render, Dialogflow status renders, audit log shows 10 rows
- Mobile viewport: dashboard and services render without overflow

---

## 5. Test and build results (actual)

### Backend
```
mvn -o clean test -DargLine="-Xmx512m"
Tests run: 384, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```
(Phase 5 ended at 383; +1 new regression test in `ConversationIntegrationTest`.)

### Frontend
```
npx vitest run
Test Files  4 passed (4)
Tests       20 passed (20)

npm run build
✓ 1676 modules transformed
dist/index.html   0.80 kB │ gzip: 0.42 kB
dist/assets/index-*.css  14.41 kB │ gzip: 3.63 kB
dist/assets/index-*.js  361.32 kB │ gzip: 105.07 kB
✓ built
```

### Test-type separation
| Type | What it covers |
|---|---|
| **Mockito / unit** | service unit tests, `@WebMvcTest` controller tests, `DatabaseConstraintMapperTest`, `RateLimitFilterTest`, `WebhookReplayGuardTest`, `JwtServiceTest`, `AuthServiceTest`, `TicketServiceTest`, `DtoConstraintMatrixTest` |
| **H2 (MODE=Oracle) integration** | `ConstraintIntegrationTest`, `PaginationIntegrationTest`, `OracleCompatibilityQueryTest`, `TicketIntegrationTest`, `ConversationIntegrationTest`, `NotificationIntegrationTest`, `CatalogueIntegrationTest`, `CatalogueQueryIntegrationTest`, `AuditRequiresNewTransactionTest`, `Phase5ControllersTest` |
| **Real HTTP against running backend (H2)** | the 84-request script in §3 |
| **Real browser (Chromium)** | the flows and 25 screenshots in §4 |
| **Oracle 19c** | **not verified** |
| **Google Dialogflow** | **not verified** (fallback path only) |

---

## 6. Files changed in Phase 6

### Backend (modified)
- `backend/src/main/java/com/lumi/assistant/repository/ServiceRepository.java` — search query → `LOCATE`
- `backend/src/main/java/com/lumi/assistant/repository/ConversationRepository.java` — search query → `LOCATE`
- `backend/src/main/java/com/lumi/assistant/repository/UserRepository.java` — search query → `LOCATE`
- `backend/src/main/java/com/lumi/assistant/repository/TicketRepository.java` — search query → `LOCATE`; added `detachConversation`
- `backend/src/main/java/com/lumi/assistant/repository/MessageRepository.java` — added `deleteByConversationId`
- `backend/src/main/java/com/lumi/assistant/service/conversation/ConversationService.java` — delete children before conversation
- `backend/src/test/java/com/lumi/assistant/repository/OracleCompatibilityQueryTest.java` — assert returned content, not only counts
- `backend/src/test/java/com/lumi/assistant/service/conversation/ConversationIntegrationTest.java` — new delete regression test
- `backend/src/test/java/com/lumi/assistant/service/conversation/ConversationServiceTest.java` — constructor updated for new repository dependency

### Frontend (modified)
- `frontend/src/pages/user/FeedbackPage.jsx` — category select with the six allowed values
- `frontend/src/pages/user/TicketsPage.jsx` — category required + validation
- `frontend/src/test/modules.test.jsx` — ticket test fills the required category

### Documentation (new)
- `docs/PHASE6_REPORT.md` (this file)
- `docs/phase6-screenshots/*.png` (25 screenshots)

No frontend foundation file (router, auth context, API client, layouts, design tokens) was rewritten. No security control was weakened.

---

## 7. Remaining limitations

1. **Oracle 19c not verified.** All database verification used H2 in `MODE=Oracle`. The `LOCATE` → `INSTR` mapping is confirmed from Hibernate's `OracleDialect`, but no query was executed against a real Oracle 19c instance. `database/05_phase3d_oracle.sql` remains unexecuted.
2. **Google Dialogflow not connected.** The assistant always returns the explicit "not configured" fallback. Live intent detection, confidence and webhook fulfillment are unverified.
3. **No refresh-token flow** — the backend has none; the access token simply expires and the user signs in again.
4. **Rate limiting is in-memory and instance-local** — production needs edge/proxy rate limiting (documented in Phase 3D).
5. **Password reset email** requires SMTP configuration; without it the endpoint returns 503 by design.
6. **Admin Dialogflow intents/entities** are local mirror rows, not a live Google sync.
7. **No automated browser test suite in the repo** — the Playwright scripts used for this verification live in the working directory, not in the project.

---

## 8. Manual configuration still required

| Item | How |
|---|---|
| Oracle 19c | Create the schema, run `01_schema.sql`, `02_seed.sql`, `03_verify.sql`, `04_phase3a_fixes.sql`, `05_phase3d_oracle.sql`; set `LUMI_DB_URL`, `LUMI_DB_USERNAME`, `LUMI_DB_PASSWORD` |
| JWT secret | `LUMI_JWT_SECRET` (Base64, ≥256 bits) |
| CORS | `LUMI_CORS_ORIGINS` (production) |
| Dialogflow | `DIALOGFLOW_PROJECT_ID`, `GOOGLE_APPLICATION_CREDENTIALS`, `DIALOGFLOW_WEBHOOK_SECRET` |
| Mail | `LUMI_MAIL_HOST`, `LUMI_MAIL_PORT`, `LUMI_MAIL_USERNAME`, `LUMI_MAIL_PASSWORD`, `LUMI_MAIL_ENABLED=true` |
| Frontend | `VITE_API_BASE_URL` (production), `VITE_DEV_PROXY_TARGET` (dev) |

---

**Phase 6 complete. Phase 7, deployment and final submission were not started. Awaiting explicit approval.**
