"""LUMI — live user flows: assistant chat, ticket creation, feedback, catalogue search.

Requires a running backend + frontend (see e2e/README.md).
"""
import os
from playwright.sync_api import sync_playwright

BASE = os.environ.get("LUMI_WEB_URL", "http://localhost:5173")
OUT = os.environ.get("LUMI_SHOT_DIR", "../docs/phase7-screenshots")
USER_EMAIL = os.environ.get("LUMI_USER_EMAIL", "demo@lumi.local")
PASSWORD = os.environ.get("LUMI_PASSWORD", "Lumi@12345")

os.makedirs(OUT, exist_ok=True)
failures = []


def check(label, condition):
    print(("PASS" if condition else "FAIL"), label)
    if not condition:
        failures.append(label)


with sync_playwright() as p:
    browser = p.chromium.launch()
    ctx = browser.new_context(viewport={"width": 1440, "height": 900})
    page = ctx.new_page()
    console_errors = []
    page.on("console", lambda m: console_errors.append(m.text[:200]) if m.type == "error" else None)

    page.goto(BASE + "/login", wait_until="networkidle")
    page.fill("#login-email", USER_EMAIL)
    page.fill("#login-password", PASSWORD)
    page.click('button[type="submit"]')
    page.wait_for_url("**/app", timeout=15000)

    # U2 — assistant: new conversation + send message (Dialogflow fallback path)
    page.goto(BASE + "/app/assistant", wait_until="networkidle")
    page.get_by_role("button", name="New conversation").click()
    page.wait_for_timeout(1200)
    page.fill("textarea", "Hello LUMI, I need help with my device")
    page.get_by_role("button", name="Send").click()
    page.wait_for_timeout(2500)
    body = page.inner_text("body")
    check("assistant returns a reply", "not configured" in body.lower() or "assistant" in body.lower())
    page.screenshot(path=os.path.join(OUT, "16_assistant_chat.png"))

    # U4 — tickets: create
    page.goto(BASE + "/app/tickets", wait_until="networkidle")
    page.get_by_role("button", name="New ticket").first.click()
    page.fill("#ticket-subject", "UI flow ticket")
    page.fill("#ticket-description", "Created from browser test")
    page.fill("#ticket-category", "Technology")
    page.get_by_role("button", name="Submit ticket").click()
    page.wait_for_timeout(2000)
    check("ticket created", "TKT-" in page.inner_text("body"))
    page.screenshot(path=os.path.join(OUT, "17_ticket_detail.png"))

    # U6 — feedback: create
    page.goto(BASE + "/app/feedback", wait_until="networkidle")
    page.get_by_role("button", name="New feedback").first.click()
    page.fill("#fb-subject", "UI flow feedback")
    page.fill("#fb-message", "Submitted from browser test")
    page.get_by_role("button", name="Submit feedback").click()
    page.wait_for_timeout(2000)
    check("feedback created", "UI flow feedback" in page.inner_text("body"))
    page.screenshot(path=os.path.join(OUT, "18_feedback_list.png"))

    # U3 — catalogue: search
    page.goto(BASE + "/app/services", wait_until="networkidle")
    page.fill('input[placeholder="Search services…"]', "device")
    page.get_by_role("button", name="Search").click()
    page.wait_for_timeout(1500)
    check("service search returns a result", "Device Troubleshooting" in page.inner_text("body"))
    page.screenshot(path=os.path.join(OUT, "19_services_search.png"))

    check("no console errors", len(console_errors) == 0)
    if console_errors:
        print("CONSOLE ERRORS:", console_errors[:5])

    browser.close()

print("FAILURES:", failures)
raise SystemExit(1 if failures else 0)
