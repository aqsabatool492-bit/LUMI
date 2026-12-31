"""LUMI — live admin flows: ticket table, content tabs, dialogflow status, audit logs.

Requires a running backend + frontend (see e2e/README.md).
"""
import os
from playwright.sync_api import sync_playwright

BASE = os.environ.get("LUMI_WEB_URL", "http://localhost:5173")
OUT = os.environ.get("LUMI_SHOT_DIR", "../docs/phase7-screenshots")
ADMIN_EMAIL = os.environ.get("LUMI_ADMIN_EMAIL", "admin@lumi.local")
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
    page.fill("#login-email", ADMIN_EMAIL)
    page.fill("#login-password", PASSWORD)
    page.click('button[type="submit"]')
    page.wait_for_url("**/admin", timeout=15000)

    page.goto(BASE + "/admin/tickets", wait_until="networkidle")
    page.wait_for_timeout(1500)
    check("admin tickets table has rows", page.locator("table tbody tr").count() > 0)
    page.screenshot(path=os.path.join(OUT, "20_admin_tickets_data.png"))

    page.goto(BASE + "/admin/content", wait_until="networkidle")
    page.wait_for_timeout(1500)
    check("admin content tabs render", page.locator("button").count() > 3)
    page.screenshot(path=os.path.join(OUT, "21_admin_content_data.png"))

    page.goto(BASE + "/admin/dialogflow", wait_until="networkidle")
    page.wait_for_timeout(1500)
    check("admin dialogflow status renders", "Dialogflow" in page.inner_text("body"))
    page.screenshot(path=os.path.join(OUT, "22_admin_dialogflow_data.png"))

    page.goto(BASE + "/admin/reports", wait_until="networkidle")
    page.wait_for_timeout(1500)
    check("admin audit log table has rows", page.locator("table tbody tr").count() > 0)
    page.screenshot(path=os.path.join(OUT, "23_admin_reports_data.png"))

    check("no console errors", len(console_errors) == 0)
    if console_errors:
        print("CONSOLE ERRORS:", console_errors[:5])

    browser.close()

print("FAILURES:", failures)
raise SystemExit(1 if failures else 0)
