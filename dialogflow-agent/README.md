# LUMI Dialogflow ES Agent (Phase 3C)

This directory will hold the Dialogflow ES agent assets and setup instructions.
Nothing here is connected to Google yet — the integration is built in **Phase 3C**.

## Planned contents
- `agent/` — exported Dialogflow ES agent (intents, entities, contexts) as JSON
- `setup.md` — step-by-step Google Cloud + Dialogflow ES setup
- `webhook.md` — fulfillment webhook contract and verification

## Manual steps you will need (Phase 3C)
1. Create a Google Cloud project.
2. Enable the **Dialogflow API**.
3. Create a **Dialogflow ES** agent (not CX).
4. Create a service account with the *Dialogflow API Client* role and download the JSON key.
5. Set `DIALOGFLOW_PROJECT_ID` and `GOOGLE_APPLICATION_CREDENTIALS` in the backend environment.
6. Configure the fulfillment webhook URL and shared secret.

> Until these steps are done, the app will show a clear **"Dialogflow not configured"** state.
> It will never pretend to be connected.
