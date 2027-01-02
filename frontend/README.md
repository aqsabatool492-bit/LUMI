# LUMI Frontend

React 18 + Vite 5 + JavaScript frontend for **LUMI — Your Intelligent Multi-Service Assistant**.

## Stack
- React 18, Vite 5, React Router 6
- Axios (JWT interceptor + ApiResponse unwrapping)
- Lucide React icons
- Vitest + Testing Library

## Setup
```bash
npm install
cp .env.example .env.local
npm run dev      # http://localhost:5173 (proxies /api -> http://localhost:8080)
npm run build    # -> dist/
npm test
```

## Environment
| Variable | Default | Purpose |
|---|---|---|
| `VITE_API_BASE_URL` | `/api` | Backend API base including `/api` |
| `VITE_DEV_PROXY_TARGET` | `http://localhost:8080` | Dev proxy target |

Never put database, Dialogflow or JWT secrets in the frontend.

## Structure
```
src/
├── styles/      design tokens + global CSS
├── services/    api.js (Axios client), authApi.js
├── contexts/    AuthContext.jsx
├── router/      AppRoutes, ProtectedRoute, AdminRoute, PublicOnlyRoute
├── layouts/     UserLayout, AdminLayout
├── components/  ui/ primitives + ModulePlaceholder
├── pages/       auth/, user/ (6 modules), admin/ (6 modules)
└── test/        Vitest tests
```

Phase 4 delivers the foundation (auth, routing, API client, design system, layouts).
The 6 user and 6 admin module pages are routed placeholders until Phase 5.
