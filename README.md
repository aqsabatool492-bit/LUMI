# LUMI — Your Intelligent Multi-Service Assistant

**An AI-powered, full-stack multi-service assistant with dedicated user and administrator modules.**

LUMI is a full-stack intelligent assistant designed to provide multiple digital services through a unified platform. It combines a modern React frontend, a Spring Boot REST API, an Oracle-compatible database layer, and Google Dialogflow ES integration for conversational assistance.

The platform is designed as a general-purpose multi-service assistant rather than a university-only chatbot. Users can access services, interact with the AI assistant, manage support tickets, review conversation history, and submit feedback. Administrators have dedicated tools for managing users, content, tickets, analytics, and Dialogflow configuration.

---

## Project Scope

LUMI follows a clearly defined scope of **12 functional modules: 6 User modules and 6 Admin modules.**

The system is divided into two role-based areas:

- **User Portal:** Provides account management, AI assistance, service discovery, ticket handling, conversation history, and feedback.
- **Admin Portal:** Provides administrative control over analytics, users, services and content, Dialogflow settings, ticket operations, and reports.

The project includes frontend and backend implementation, database scripts, authentication and authorization, API integration, testing, and technical documentation.

## Project Status

**Phase 7 — Approved Baseline**

The seven development phases have been completed and the Phase 7 baseline has been approved and frozen.

| Phase | Scope | Status |
|---|---|---|
| Phase 1 | Architecture, project structure, database design and configuration | Complete |
| Phase 2 | Backend entities, repositories, DTOs, authentication and security | Complete |
| Phase 3 | Backend services, REST APIs, ticketing, feedback and assistant integration structure | Complete |
| Phase 4 | React foundation, design system, routing, contexts and API services | Complete |
| Phase 5 | Six User modules | Complete |
| Phase 6 | Six Admin modules | Complete |
| Phase 7 | Frontend/backend integration, testing, documentation and final verification | Complete |
| External environment verification | Live Oracle 19c, Dialogflow ES credentials, SMTP and deployment | Pending |

**Verification notes:** The Phase 7 handover records 384 backend tests passing, 20 frontend tests passing, a successful frontend production build, and 25 Playwright screenshots with zero reported browser-console errors.

Some integrations require external environment configuration and have not been verified against live services. In particular, a successful Oracle 19c connection, live Dialogflow communication, SMTP delivery, and production deployment have not yet been confirmed.

---

## Functional Modules

### User Modules — 6

| ID | Module | Scope |
|---|---|---|
| U1 | Account & Dashboard | Registration, login, profile management, password reset and dashboard |
| U2 | AI Assistant | Conversational interface, Dialogflow integration structure, conversation history and fallback handling |
| U3 | Service Catalogue | Service browsing, categories, search, filtering, service details and FAQs |
| U4 | Ticket Management | Ticket creation, tracking, replies, status management and escalation |
| U5 | Conversation History | Conversation listing, searching, filtering and history management |
| U6 | Feedback & Suggestions | Ratings, feedback submission, issue reporting and feedback tracking |

### Admin Modules — 6

| ID | Module | Scope |
|---|---|---|
| A1 | Analytics Dashboard | Administrative statistics, activity summaries and charts |
| A2 | User Management | User listing, search, filtering, account status and role management |
| A3 | Content & Service Management | Service, category, FAQ and content management |
| A4 | Dialogflow Management | Dialogflow configuration and assistant integration management |
| A5 | Ticket Operations | Ticket oversight, assignment, priority, status and replies |
| A6 | Reports & Audit Logs | Administrative reports, export functionality and audit records |

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 18, Vite 5, JavaScript, React Router, HTML5, CSS3 |
| UI & Visualization | Lucide React, Recharts, custom CSS design system |
| Backend | Java 17, Spring Boot 3.2.5, Spring Web, Spring Data JPA, Spring Security |
| Persistence | Hibernate 6, Spring Data JPA, Oracle JDBC |
| Authentication | JWT-based authentication and role-based authorization |
| Database | Oracle Database 19c (target database) |
| AI Integration | Google Dialogflow ES |
| Testing | JUnit, Spring Boot Test, Vitest, Playwright |
| Build Tools | Maven, npm |
| Version Control | Git and GitHub |

---

## Repository Structure

```text
LUMI/
├── backend/                  # Spring Boot REST API
│   ├── src/
│   ├── pom.xml
│   └── .env.example
│
├── frontend/                 # React + Vite application
│   ├── src/
│   ├── public/
│   └── package.json
│
├── database/                 # Oracle database scripts
│
├── dialogflow-agent/         # Dialogflow documentation and assets
│
├── docs/                     # Project documentation and reports
│
├── e2e/                      # End-to-end testing resources
│
├── .gitignore
└── README.md
```

---

## Application Architecture

LUMI uses a layered full-stack architecture:

1. **Frontend Layer:** React provides the user and administrator interfaces.
2. **API Layer:** Spring Boot exposes REST endpoints and handles application requests.
3. **Security Layer:** Spring Security and JWT provide authentication and role-based access control.
4. **Service Layer:** Backend services handle application logic and business operations.
5. **Persistence Layer:** Spring Data JPA and Hibernate manage database operations.
6. **Database Layer:** Oracle Database 19c is the intended production/coursework database.
7. **AI Layer:** Dialogflow ES provides natural-language understanding for the assistant.

The frontend communicates with the backend API rather than accessing the database or Dialogflow directly.

---

## Installation and Setup

### Prerequisites

- Java Development Kit (JDK) 17
- Maven 3.8 or later
- Node.js 20 or later
- npm
- Oracle Database 19c for the intended Oracle environment

### 1. Clone the repository

```bash
git clone https://github.com/aqsabatool492-bit/LUMI.git
cd LUMI
```

### 2. Configure the backend

Navigate to the backend directory:

```bash
cd backend
```

Create your local environment configuration using the provided `.env.example` as a reference. Configure the required database and application settings without committing real credentials.

### 3. Build and run the backend

```bash
mvn clean package
mvn spring-boot:run
```

The backend uses port `8080` by default.

Health endpoint:

```text
http://localhost:8080/api/health
```

### 4. Configure and run the frontend

Open another terminal:

```bash
cd frontend
npm ci
npm run dev
```

The Vite development server uses:

```text
http://localhost:5173
```

For detailed environment configuration, database setup, and troubleshooting, refer to the documentation in the `docs/` directory.

---

## Testing and Verification

The Phase 7 verification handover records the following results:

| Verification | Result |
|---|---|
| Backend automated tests | 384 passed, 0 failures |
| Frontend automated tests | 20 passed |
| Frontend production build | Successful |
| Playwright browser checks | 25 screenshots |
| Browser console errors | 0 reported |

**Environment limitations:** Automated tests and build checks do not establish that every external integration is live. Oracle 19c connectivity, live Dialogflow ES communication, SMTP delivery, and production deployment remain subject to separate environment verification.

---

## Security

LUMI incorporates:

- JWT-based authentication.
- Role-based access control for User and Admin functionality.
- Protected administrative API endpoints.
- Password hashing.
- Environment-based configuration for sensitive values.
- Git ignore rules for local environment files and credentials.

Never commit database passwords, JWT secrets, Dialogflow service-account credentials, or other private configuration values.

---

## Documentation

The `docs/` directory contains supporting technical documentation, including:

- System architecture
- Technology stack
- Database setup and design
- Dialogflow configuration
- Environment variables
- Installation and execution guide
- Deployment guide
- Security review
- Demonstration workflow
- Phase 7 final report

The `e2e/` directory also contains resources for browser-based end-to-end testing.

---

## Project Information

**Project:** LUMI — Your Intelligent Multi-Service Assistant  
**Project Type:** University Semester Project  
**Architecture:** Full-Stack Web Application  
**Functional Scope:** 12 Modules (6 User + 6 Admin)  
**Development Status:** Phase 7 Approved Baseline

**Repository:** https://github.com/aqsabatool492-bit/LUMI

---

*LUMI brings multiple digital services together in one intelligent, role-based platform.*
