import sys
from playwright.sync_api import sync_playwright

try:
    with sync_playwright() as p:
        # Try launching system Chrome executable
        browser = p.chromium.launch(
            executable_path=r"C:\Program Files\Google\Chrome\Application\chrome.exe",
            headless=True,
            args=["--no-sandbox", "--disable-setuid-sandbox", "--disable-dev-shm-usage"]
        )
        page = browser.new_page()
        page.goto("data:text/html,<h1>EntityKart E2E Engine Ready</h1>")
        content = page.content()
        print("PLAYWRIGHT CHROME LAUNCH SUCCESS! Page content:", content)
        browser.close()
except Exception as e:
    print("PLAYWRIGHT LAUNCH FAILED:", e)
