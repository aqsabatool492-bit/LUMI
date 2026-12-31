"""LUMI — responsive check at 390x844 (mobile)."""
import os
from playwright.sync_api import sync_playwright

BASE = os.environ.get("LUMI_WEB_URL", "http://localhost:5173")
OUT = os.environ.get("LUMI_SHOT_DIR", "../docs/phase7-screenshots")
USER_EMAIL = os.environ.get("LUMI_USER_EMAIL", "demo@lumi.local")
PASSWORD = os.environ.get("LUMI_PASSWORD", "Lumi@12345")

os.makedirs(OUT, exist_ok=True)

with sync_playwright() as p:
    browser = p.chromium.launch()
    ctx = browser.new_context(viewport={"width": 390, "height": 844})
    page = ctx.new_page()
    page.goto(BASE + "/login", wait_until="networkidle")
    page.fill("#login-email", USER_EMAIL)
    page.fill("#login-password", PASSWORD)
    page.click('button[type="submit"]')
    page.wait_for_url("**/app", timeout=15000)
    page.wait_for_timeout(1200)
    page.screenshot(path=os.path.join(OUT, "24_mobile_dashboard.png"))
    page.goto(BASE + "/app/services", wait_until="networkidle")
    page.wait_for_timeout(1200)
    page.screenshot(path=os.path.join(OUT, "25_mobile_services.png"))
    print("mobile ok")
    browser.close()
