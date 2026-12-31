# LUMI — Architecture

**LUMI — Your Intelligent Multi-Service Assistant** is a general-purpose, AI-powered
multi-service assistant. It is not a university-only chatbot.

## 1. System overview

```
Browser (User / Admin)
  React 18 + Vite + React Router + Axios + Lucide
        │  HTTPS / REST (JSON) + JWT Bearer
        ▼
Spring Boot 3.2 REST API (Java 17)
  Controllers → Services → Repositories (Spring Data JPA / Hibernate 6)
  Spring Security (stateless JWT) · Bean Validation · OpenAPI
        │ JDBC (HikariCP)                 │ gRPC / REST (server-side only)
        ▼                                 ▼
Oracle Database 19c (18 tables)      Google Dialogflow ES
```

**Key rule:** the browser never talks to Oracle or Dialogflow directly. All access is
mediated by the Spring Boot API, which holds the credentials.

## 2. Layers

| Layer | Responsibility |
|---|---|
| `web/` | REST controllers, request validation, `ApiResponse` envelope |
| `service/` | Business logic, ownership checks, transactions, audit logging |
| `repository/` | Spring Data JPA repositories, portable JPQL (`LOCATE`, not `LIKE`) |
| `entity/` | JPA entities mapped to the Oracle 19c schema |
| `security/` | JWT issue/parse, authentication filter, rate limiter, entry points |
| `dialogflow/` | Dialogflow client, webhook service, replay guard |
| `config/` | Security, CORS, OpenAPI, production config validation |
| `common/` | `ApiResponse`, `GlobalExceptionHandler`, `DatabaseConstraintMapper` |

## 3. Frontend structure

```
frontend/src/
├── main.jsx / App.jsx
├── styles/          tokens.css, global.css (navy / indigo / violet design system)
├── services/        api.js (Axios + JWT interceptor), authApi, catalogueApi,
│                    conversationApi, ticketApi, feedbackApi, adminApi
├── contexts/        AuthContext (login, register, logout, session restore)
├── router/          AppRoutes, ProtectedRoute, AdminRoute, PublicOnlyRoute
├── layouts/         UserLayout, AdminLayout (sidebar + topbar)
├── components/ui/   Button, Card, Alert, Badge, Spinner, EmptyState,
│                    ErrorState, PageHeader, Field, Pagination
└── pages/           auth/ (4), user/ (7), admin/ (6), NotFoundPage
```

## 4. The 12 modules

### User modules
| ID | Module | Route |
|---|---|---|
| U1 | Account & Dashboard | `/app` , `/app/profile` |
| U2 | AI Assistant | `/app/assistant` |
| U3 | Service Catalogue | `/app/services` |
| U4 | Ticket Management | `/app/tickets` |
| U5 | Conversation History | `/app/history` |
| U6 | Feedback & Suggestions | `/app/feedback` |

### Admin modules
| ID | Module | Route |
|---|---|---|
| A1 | Analytics Dashboard | `/admin` |
| A2 | User Management | `/admin/users` |
| A3 | Content & Service Management | `/admin/content` |
| A4 | Dialogflow Management | `/admin/dialogflow` |
| A5 | Ticket Operations | `/admin/tickets` |
| A6 | Reports & Audit Logs | `/admin/reports` |

## 5. Cross-cutting rules

- **Authentication:** stateless JWT (HS256/384/512 chosen by key size). Claims:
  `sub` (user id), `email`, `roles`, `iat`, `exp`, optional `iss`.
- **Authorization:** `/api/admin/**` requires `ROLE_ADMIN`; all other `/api/**`
  requires authentication. Ownership is enforced in services from the authenticated
  principal, never from a request parameter.
- **Errors:** every response uses the `ApiResponse` envelope. No SQL, constraint
  names, stack traces or database internals are returned to clients.
- **Pagination:** page size capped at 50; sorting is stable (fixed sort keys).
- **Audit:** append-only audit log written in a `REQUIRES_NEW` transaction; never
  contains passwords, hashes, JWTs or reset tokens.
- **Dialogflow:** server-side only. When not configured, the assistant returns an
  explicit fallback message instead of failing.

## 6. Related documents

- `TECH_STACK.md` — versions and libraries
- `DATABASE_SETUP.md` — Oracle 19c schema and scripts
- `DIALOGFLOW_SETUP.md` — Dialogflow ES configuration
- `ENVIRONMENT_VARIABLES.md` — every variable, names only
- `INSTALLATION_AND_RUN.md` — local setup
- `DEPLOYMENT_GUIDE.md` — deployment options (nothing is published)
- `SECURITY_REVIEW.md` — security settings review
- `DEMO_WORKFLOW.md` — university demonstration script
- `PHASE7_FINAL_REPORT.md` — final report
