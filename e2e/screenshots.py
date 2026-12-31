"""LUMI — capture screenshots of all 12 modules (desktop 1440x900).

Requires a running backend + frontend (see e2e/README.md).
"""
import os
from playwright.sync_api import sync_playwright

BASE = os.environ.get("LUMI_WEB_URL", "http://localhost:5173")
OUT = os.environ.get("LUMI_SHOT_DIR", "../docs/phase7-screenshots")
USER_EMAIL = os.environ.get("LUMI_USER_EMAIL", "demo@lumi.local")
ADMIN_EMAIL = os.environ.get("LUMI_ADMIN_EMAIL", "admin@lumi.local")
PASSWORD = os.environ.get("LUMI_PASSWORD", "Lumi@12345")

os.makedirs(OUT, exist_ok=True)


def shot(page, name):
    page.wait_for_timeout(1200)
    page.screenshot(path=os.path.join(OUT, f"{name}.png"))
    print("shot", name)


def login(page, email, expect_url):
    page.goto(BASE + "/login", wait_until="networkidle")
    page.fill("#login-email", email)
    page.fill("#login-password", PASSWORD)
    page.click('button[type="submit"]')
    page.wait_for_url(expect_url, timeout=15000)
    page.wait_for_timeout(1500)


with sync_playwright() as p:
    browser = p.chromium.launch()
    ctx = browser.new_context(viewport={"width": 1440, "height": 900})
    page = ctx.new_page()

    page.goto(BASE + "/login", wait_until="networkidle")
    shot(page, "01_login")
    page.goto(BASE + "/register", wait_until="networkidle")
    shot(page, "02_register")

    login(page, USER_EMAIL, "**/app")
    shot(page, "03_user_dashboard")
    for path, name in [
        ("/app/assistant", "04_assistant"),
        ("/app/services", "05_services"),
        ("/app/tickets", "06_tickets"),
        ("/app/history", "07_history"),
        ("/app/feedback", "08_feedback"),
        ("/app/profile", "09_profile"),
    ]:
        page.goto(BASE + path, wait_until="networkidle")
        shot(page, name)

    page.evaluate("localStorage.clear()")
    login(page, ADMIN_EMAIL, "**/admin")
    shot(page, "10_admin_analytics")
    for path, name in [
        ("/admin/users", "11_admin_users"),
        ("/admin/content", "12_admin_content"),
        ("/admin/dialogflow", "13_admin_dialogflow"),
        ("/admin/tickets", "14_admin_tickets"),
        ("/admin/reports", "15_admin_reports"),
    ]:
        page.goto(BASE + path, wait_until="networkidle")
        shot(page, name)

    browser.close()
print("done")
