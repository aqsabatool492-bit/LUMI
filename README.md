# LUMI — Your Intelligent Multi-Service Assistant

> **Your Intelligent Multi-Service Assistant**

LUMI is a full-stack, AI-powered multi-service assistant built as a university semester project.
It combines a **React + Vite** frontend, a **Java 17 / Spring Boot 3** backend, an **Oracle Database 19c**
data layer, and **Google Dialogflow ES** as the natural-language understanding engine.

The application is a **general-purpose** assistant (not limited to university topics) and exposes
**exactly 12 modules**: 6 user modules and 6 admin modules.

---

## Project Status

| Phase | Scope | Status |
|-------|-------|--------|
| **Phase 1** | Architecture, repository structure, Oracle 19c schema, backend configuration | ✅ Complete (this delivery) |
| Phase 2 | Backend entities, repositories, DTOs, JWT authentication & security | ⏳ Pending approval |
| Phase 3A | Core backend services | ⏳ Pending |
| Phase 3B | Auth, ticket management, feedback services | ⏳ Pending |
| Phase 3C | Dialogflow integration, conversations, analytics, REST controllers | ⏳ Pending |
| Phase 3D | Security hardening, Oracle compatibility, pagination, backend tests | ⏳ Pending |
| Phase 4 | React foundation, design system, routing, contexts, layouts, API services | ⏳ Pending |
| Phase 5 | All six user modules | ⏳ Pending |
| Phase 6 | All six admin modules | ⏳ Pending |
| Phase 7 | Frontend/backend integration + Dialogflow integration | ⏳ Pending |
| Phase 8 | Testing, bug fixing, documentation, deployment | ⏳ Pending |

> **Important:** Phase 1 is a foundation only. No business logic, entities, or UI exist yet.
> Nothing in this phase claims to be connected to Oracle or Dialogflow — those connection
> tests are manual steps documented in `docs/setup-guide.md`.

---

## Repository Structure

```
lumi-assistant/
├── README.md                  # This file
├── .gitignore
├── backend/                   # Spring Boot 3 / Java 17 REST API
│   ├── pom.xml
│   ├── .env.example
│   └── src/
│       ├── main/java/com/lumi/assistant/
│       │   ├── LumiApplication.java
│       │   ├── config/        # Security, CORS, OpenAPI, JPA config
│       │   ├── common/        # ApiResponse, exception handling
│       │   └── web/           # Health controller (Phase 1 only)
│       └── main/resources/
│           ├── application.yml
│           └── application-dev.yml
├── frontend/                  # React + Vite (Phase 4+)
│   └── README.md
├── database/                  # Oracle 19c SQL scripts
│   ├── 01_schema.sql          # 18 tables, constraints, indexes
│   ├── 02_seed.sql            # Roles, admin user, categories, 12 services, FAQs
│   ├── 03_verify.sql          # Verification queries
│   └── README.md
├── dialogflow-agent/          # Dialogflow ES agent assets (Phase 3C)
│   └── README.md
└── docs/
    ├── architecture.md        # System architecture & design decisions
    ├── database-design.md     # ER model & table reference
    ├── setup-guide.md         # Windows + Linux manual setup
    └── phase-1-report.md      # Phase 1 delivery report
```

---

## Technology Stack

| Layer | Technology |
|-------|-----------|
| Frontend | React.js, Vite, JavaScript, React Router DOM, HTML5, CSS3, Axios, Lucide React, Recharts |
| Backend | Java 17, Spring Boot 3.x, Spring Web, Spring Data JPA, Spring Security, JWT, Maven, Bean Validation |
| Database | Oracle Database 19c, Hibernate 6, Oracle-compatible SQL |
| AI | Google Dialogflow ES (intents, entities, contexts, fulfillment webhook) |
| Deployment | GitHub, Cloudflare Pages (frontend), Java hosting (backend), Oracle DB |

---

## The 12 Modules

### User Modules
| ID | Module | Summary |
|----|--------|---------|
| U1 | Account & Dashboard | Register, login, profile, password reset, notifications, DB-backed dashboard stats |
| U2 | AI Assistant | Chat UI, Dialogflow ES NLU, history, ratings, fallback, escalation to ticket |
| U3 | Service Catalogue | 12+ services, categories, search, filters, details, FAQs, recommendations |
| U4 | Ticket Management | Create/track tickets, replies, escalation, close/reopen, ownership enforced |
| U5 | Conversation History | List, search, date filter, rename, delete, pagination |
| U6 | Feedback & Suggestions | Star ratings, feedback categories, issue reports, status tracking |

### Admin Modules
| ID | Module | Summary |
|----|--------|---------|
| A1 | Analytics Dashboard | Users, conversations, tickets, feedback stats + charts, date filters |
| A2 | User Management | List/search/filter/sort, activate/deactivate, roles, last-admin protection |
| A3 | Content & Service Management | Service/category/FAQ CRUD, announcements, publish/unpublish |
| A4 | Dialogflow Management | Connection status, intents, entities, contexts, fallback, escalation settings |
| A5 | Ticket Operations | All tickets, assignment, status/priority, replies, private internal notes |
| A6 | Reports & Audit Logs | Reports, CSV/PDF export, append-only audit logs |

---

## Quick Start (Phase 1)

### Prerequisites
- Java 17 (JDK)
- Maven 3.8+
- Oracle Database 19c (XE or full) — see `docs/setup-guide.md`
- Node.js 20+ (needed from Phase 4)

### 1. Create the Oracle schema
```sql
-- Run as a DBA or a user with CREATE USER privilege
@database/01_schema.sql
@database/02_seed.sql
@database/03_verify.sql
```

### 2. Configure the backend
```bash
cd backend
cp .env.example .env      # then edit values (never commit .env)
```

### 3. Build
```bash
mvn -q -DskipTests package
```

### 4. Run (requires a reachable Oracle 19c instance)
```bash
mvn spring-boot:run
```

Health check: `GET http://localhost:8080/api/health`

---

## Security Notes
- No secrets are stored in the repository. All credentials come from environment variables.
- `.env` files are git-ignored; only `.env.example` templates are committed.
- The frontend never talks to Oracle or Dialogflow directly — all access goes through the Spring Boot API.

## Demo Credentials
Seed data creates a local demo administrator (`admin@lumi.local`). The password is **not** stored in
plain text — the seed script stores a BCrypt hash. See `database/README.md` for the demo password
and how to change it. **Never use demo credentials in production.**

---

## Documentation

| Document | Purpose |
|---|---|
| `docs/ARCHITECTURE.md` | System architecture and the 12 modules |
| `docs/TECH_STACK.md` | Versions and libraries |
| `docs/DATABASE_SETUP.md` | Oracle 19c schema and scripts |
| `docs/DIALOGFLOW_SETUP.md` | Dialogflow ES configuration |
| `docs/ENVIRONMENT_VARIABLES.md` | All environment variables (names only) |
| `docs/INSTALLATION_AND_RUN.md` | Local installation and run |
| `docs/DEPLOYMENT_GUIDE.md` | Deployment options (nothing published) |
| `docs/SECURITY_REVIEW.md` | Security settings review |
| `docs/DEMO_WORKFLOW.md` | University demonstration script |
| `docs/PHASE7_FINAL_REPORT.md` | Final Phase 7 report |
| `e2e/README.md` | How to re-run the Playwright browser checks |

---

## License
Academic project — for university coursework and demonstration.
