# LUMI — Technology Stack

## Frontend

| Item | Version / choice |
|---|---|
| Framework | React 18.3 |
| Build tool | Vite 5.4 |
| Language | JavaScript (ES modules, JSX) |
| Routing | React Router DOM 6.27 |
| HTTP | Axios 1.7 |
| Icons | Lucide React 0.454 |
| Styling | Hand-written CSS design system (`tokens.css`, `global.css`) |
| Tests | Vitest 2.1 + jsdom + Testing Library |
| Browser verification | Playwright (Python) — see `e2e/README.md` |

## Backend

| Item | Version / choice |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2.5 |
| Web | Spring Web (REST) |
| Persistence | Spring Data JPA + Hibernate 6 |
| Security | Spring Security, stateless JWT (jjwt 0.12.5) |
| Validation | Bean Validation (Jakarta) |
| API docs | springdoc-openapi 2.5 |
| Build | Maven 3.8+ |
| Tests | JUnit 5, Mockito, MockMvc, H2 (Oracle mode) |

## Database

| Item | Version / choice |
|---|---|
| Production | Oracle Database 19c (XE or full) |
| Driver | `ojdbc11` 23.4 |
| Schema | 18 tables, sequences, constraints, indexes (`database/01_schema.sql`) |
| Test database | H2 2.2 in `MODE=Oracle` — **not** real Oracle |

## AI

| Item | Version / choice |
|---|---|
| NLU | Google Dialogflow ES |
| Integration | Server-side only (`dialogflow/GoogleDialogflowClient`) |
| Fallback | Explicit fallback message when Dialogflow is not configured |

## Deployment (planned, not performed)

| Component | Option |
|---|---|
| Frontend | Static build (`dist/`) on any static host / CDN |
| Backend | Java 17 runtime (container or VM) |
| Database | Oracle 19c instance |
| Edge | Reverse proxy / CDN for TLS and rate limiting |
