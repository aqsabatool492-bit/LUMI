# LUMI — Google Dialogflow ES Integration

This directory contains documentation and supporting resources for integrating **Google Dialogflow ES** with LUMI — Your Intelligent Multi-Service Assistant.

Dialogflow ES serves as the natural-language understanding (NLU) engine for the LUMI AI Assistant. It is designed to process user messages, identify intents, extract relevant entities, and support conversational interactions through the Spring Boot backend.

## Integration Status

**Development baseline: Phase 7 — Approved**

The Dialogflow integration structure and backend communication components are included in the LUMI project.

However, live communication with Google Dialogflow ES has not yet been independently verified. A valid Google Cloud project, Dialogflow ES agent, service-account credentials, and environment configuration are required to activate the external service.

LUMI handles an unconfigured Dialogflow environment explicitly and displays a clear **"Dialogflow not configured"** status rather than presenting a false connected state.

## Integration Architecture

The intended communication flow is:

1. The user submits a message through the LUMI React interface.
2. The frontend sends the request to the Spring Boot backend.
3. The backend's Dialogflow integration component communicates with the Dialogflow ES API.
4. Dialogflow processes the message and returns the detected intent and response information.
5. The backend processes the result and returns an appropriate response to the frontend.

The frontend does not communicate directly with Google Dialogflow or store service-account credentials.

## Directory Contents

This directory is reserved for Dialogflow-related documentation and agent resources.

Planned supporting resources include:

- `agent/` — Exported Dialogflow ES agent configuration, including intents, entities, and other supported agent resources.
- `setup.md` — Google Cloud and Dialogflow ES configuration instructions.
- `webhook.md` — Fulfillment webhook documentation, request/response contract, and verification guidance.

Only actual exported agent assets and configuration files should be added here.

## Google Dialogflow ES Setup

To activate live Dialogflow communication, the following external configuration is required:

1. Create or select a Google Cloud project.
2. Enable the Dialogflow API.
3. Create a **Dialogflow ES** agent.
4. Configure the required language and default settings.
5. Create a service account with the appropriate Dialogflow API permissions.
6. Download the service-account JSON key and store it securely outside the public repository.
7. Configure the backend environment variables:
   - `DIALOGFLOW_PROJECT_ID`
   - `GOOGLE_APPLICATION_CREDENTIALS`
8. Configure fulfillment and webhook settings if required by the selected agent design.
9. Restart the backend and verify communication with the live Dialogflow ES agent.

Refer to the main LUMI documentation for the complete application setup and environment configuration.

## Security Guidelines

- Never upload Google service-account JSON keys to GitHub.
- Never commit private credentials or API secrets.
- Keep credential files outside the project repository whenever possible.
- Use environment variables for sensitive configuration.
- Restrict service-account permissions to the minimum required.

## Important Notes

- LUMI uses **Dialogflow ES**, not Dialogflow CX.
- Dialogflow is an external service and requires valid Google Cloud configuration.
- The application must not claim successful Dialogflow connectivity without a verified API connection.
- Agent exports should be maintained separately from application source code.
- Live Dialogflow communication remains subject to external configuration and verification.

---

**Project:** LUMI — Your Intelligent Multi-Service Assistant  
**Component:** Google Dialogflow ES Integration  
**Development Status:** Phase 7 Approved Baseline  
**Live External Connectivity:** Pending Verification

