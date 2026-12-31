# LUMI — Phase 2 Report

**Scope:** JPA entities, repositories, DTOs, JWT authentication, Spring Security, BCrypt.
**Status:** Complete. Phase 3 not started.

## 1. Entities (18 — one per Oracle table)

| Entity | Table | Notes |
|---|---|---|
| Role | roles | role_name USER/ADMIN |
| User | users | roles via @ManyToMany on user_roles; Boolean ↔ NUMBER(1) |
| UserRole | user_roles | join row with assigned_at / assigned_by |
| ServiceCategory | service_categories | |
| Service | services | description CLOB → @Lob String; category FK |
| Faq | faqs | answer CLOB; service FK |
| Announcement | announcements | body CLOB |
| Conversation | conversations | user FK; session_id unique |
| Message | messages | content CLOB; confidence NUMBER(5,4) → BigDecimal |
| Ticket | tickets | user / assignedTo / conversation FKs |
| TicketReply | ticket_replies | is_internal flag |
| Feedback | feedback | rating 1–5 |
| Notification | notifications | |
| DialogflowIntent | dialogflow_intents | local mirror; sync_status |
| DialogflowEntity | dialogflow_entities | local mirror; sync_status |
| DialogflowSettings | dialogflow_settings | singleton_key read-only (insertable=false, updatable=false) |
| AuditLog | audit_logs | @Immutable, no setters for persisted fields |
| PasswordResetToken | password_reset_tokens | token_hash only; user FK |

## 2. Repositories (18)

RoleRepository, UserRepository, UserRoleRepository, ServiceCategoryRepository,
ServiceRepository, FaqRepository, AnnouncementRepository, ConversationRepository,
MessageRepository, TicketRepository, TicketReplyRepository, FeedbackRepository,
NotificationRepository, DialogflowIntentRepository, DialogflowEntityRepository,
DialogflowSettingsRepository, AuditLogRepository, PasswordResetTokenRepository.

## 3. DTOs

- auth: RegisterRequest, LoginRequest, AuthResponse, ForgotPasswordRequest,
  ResetPasswordRequest, ChangePasswordRequest
- user: UserResponse (never exposes passwordHash), UpdateProfileRequest
- common: PageResponse<T>

## 4. Security

- `JwtService` — HS256, claims: sub=userId, email, roles, iat, exp. Fails fast at
  startup if `LUMI_JWT_SECRET` is missing or < 32 bytes.
- `JwtAuthenticationFilter` — reads `Authorization: Bearer`, validates, loads user.
- `UserPrincipal` — authorities `ROLE_<role_name>`.
- `CustomUserDetailsService` — loads by email or id.
- `RestAuthenticationEntryPoint` (401 JSON) / `RestAccessDeniedHandler` (403 JSON).
- `SecurityConfig` — stateless, `/api/admin/**` → ROLE_ADMIN, everything else
  authenticated; `/api/auth/**`, `/api/health`, Swagger public; BCrypt(10).
- `@EnableMethodSecurity` for ownership checks in later phases.

## 5. Build & tests (actually run)

```
mvn clean package -DskipTests   → BUILD SUCCESS (23.8 s), jar 113 MB
mvn test                        → Tests run: 12, Failures: 0, Errors: 0
  JwtServiceTest        5
  UserPrincipalTest     2
  HealthControllerTest  2
  EmailNormalizerTest   3
```

## 6. Not verified (needs live Oracle 19c)

- Hibernate `ddl-auto: validate` against the real schema
- Any repository query execution
- Trigger behaviour

## 7. Configuration required before running

- `LUMI_JWT_SECRET` (Base64, ≥ 32 bytes) — **required**, app will not start without it
- `LUMI_DB_PASSWORD`, `LUMI_DB_URL`, `LUMI_DB_USERNAME`
