# LUMI — Dialogflow ES Setup

> **Status:** live Google Dialogflow connectivity has **not** been verified in this
> project. No Google credentials were available. The backend's explicit fallback path
> is implemented and exercised by tests and browser flows.

## 1. How LUMI uses Dialogflow

- The browser never calls Google. The Spring Boot backend calls Dialogflow's
  `detectIntent` API server-side and stores the result.
- If Dialogflow is not configured (`DIALOGFLOW_PROJECT_ID` /
  `GOOGLE_APPLICATION_CREDENTIALS` blank), the assistant returns an explicit fallback
  message and the conversation still works.
- Admin module A4 shows the **configured** status from `/api/health`
  (`dialogflowConfigured`) and manages local intent/entity mirror rows. "Configured"
  does not mean a live Google call was verified.

## 2. Required configuration

| Variable | Purpose |
|---|---|
| `DIALOGFLOW_PROJECT_ID` | Google Cloud project id of the Dialogflow ES agent |
| `GOOGLE_APPLICATION_CREDENTIALS` | Path to the service-account JSON key file (server-side only) |
| `DIALOGFLOW_LANGUAGE_CODE` | Default language, e.g. `en` |
| `DIALOGFLOW_WEBHOOK_SECRET` | Shared secret for the fulfillment webhook |

Never put any of these in the frontend. Never commit the service-account JSON.

## 3. Steps

1. Create a Dialogflow ES agent in the Google Cloud console.
2. Create a service account with the Dialogflow API role and download the JSON key.
3. Place the key on the backend host (outside the repository) and set
   `GOOGLE_APPLICATION_CREDENTIALS` to its path.
4. Set `DIALOGFLOW_PROJECT_ID` and `DIALOGFLOW_LANGUAGE_CODE`.
5. Set `DIALOGFLOW_WEBHOOK_SECRET` to a long random value.
6. In Dialogflow, configure the fulfillment webhook URL to
   `https://<backend-host>/api/dialogflow/webhook` and send the shared secret in the
   configured header.
7. Restart the backend and check `GET /api/health` → `dialogflowConfigured: true`.

## 4. Webhook security

- Shared-secret header compared in constant time.
- Returns 503 when the webhook secret is not configured.
- Optional timestamp header checked within ±300 s.
- `WebhookReplayGuard` rejects a repeated `responseId` within a 300 s TTL
  (bounded map, 10,000 entries, expired entries purged on insert).
- If the timestamp header is absent, the request is accepted after the secret check;
  replay protection is then not guaranteed.

## 5. Local agent assets

`dialogflow-agent/` holds the agent assets (intents/entities) for import into
Dialogflow ES. See `dialogflow-agent/README.md`.

## 6. What remains unverified

- A live `detectIntent` call against a real Dialogflow ES agent.
- Live intent/entity sync from the admin UI.
- End-to-end fulfillment webhook delivery from Google.
