# LUMI — University Demonstration Workflow

A scripted walkthrough of all 12 modules. Total time: ~15 minutes.

## 0. Preparation

1. Start the backend and frontend (see `INSTALLATION_AND_RUN.md`).
2. Confirm `GET /api/health` returns `status: UP`.
3. Open `http://localhost:5173`.

Demo accounts (from the seed):

| Role | Email | Password |
|---|---|---|
| User | `demo@lumi.local` | `Lumi@12345` |
| Admin | `admin@lumi.local` | `Lumi@12345` |

> If Dialogflow is not configured, the assistant shows an explicit fallback reply.
> State this openly during the demo — it is the designed behaviour.

## 1. Authentication (U1)

1. Open `/register`, create a new account, and show validation errors on an empty form.
2. Log in as `demo@lumi.local`.
3. Show the dashboard: real per-user totals, system status, notifications.
4. Open **Profile**: update the profile, change the password, show validation.

## 2. User modules

### U2 — AI Assistant (`/app/assistant`)
1. Click **New conversation**.
2. Send a message. Show the reply (Dialogflow result or explicit fallback).
3. Show the conversation list: rename, save, archive, delete.
4. Point out loading and error states.

### U3 — Service Catalogue (`/app/services`)
1. Browse categories and services.
2. Search for "device" and show the filtered result.
3. Open a service detail and its FAQs.

### U4 — Ticket Management (`/app/tickets`)
1. Click **New ticket**, fill subject/description/category, submit.
2. Open the ticket detail, show status and the ticket number (`TKT-…`).
3. Add a reply and show it in the thread.

### U5 — Conversation History (`/app/history`)
1. Search and paginate the conversation list.
2. Open a conversation, then archive/delete one.

### U6 — Feedback & Suggestions (`/app/feedback`)
1. Click **New feedback**, choose a category and rating, submit.
2. Show the submitted feedback and any admin response.

## 3. Admin modules

Log out, then log in as `admin@lumi.local`.

### A1 — Analytics Dashboard (`/admin`)
Show real overview numbers and the ticket/conversation charts.

### A2 — User Management (`/admin/users`)
Search users, open a user detail, activate/deactivate an account, assign/remove a role.
Mention the last-admin protection.

### A3 — Content & Service Management (`/admin/content`)
Show the tabs: categories, services, FAQs, announcements. Create/edit one item and
show the confirmation before delete.

### A4 — Dialogflow Management (`/admin/dialogflow`)
Show the connection status (configured vs. not configured), local intents/entities,
settings, and the webhook test. State clearly that "configured" is not a verified
live Google connection.

### A5 — Ticket Operations (`/admin/tickets`)
Filter tickets, open one, change status, assign to an admin, reply to the user, and
add an internal note. Then log in as the user and show the internal note is not visible.

### A6 — Reports & Audit Logs (`/admin/reports`)
Show the audit log table and feedback moderation.

## 4. Security demonstration

1. As the user, try to open `/admin` → redirected/denied.
2. Show that another user's ticket/conversation returns 404 (ownership).
3. Show that an anonymous request to `/api/admin/**` returns 401.

## 5. Closing

Summarise: 6 user + 6 admin modules, JWT auth, role-based access, ownership checks,
audit logging, and the documented limitations (Oracle 19c, live Dialogflow, SMTP).
