import asyncio
import json
import base64
import websockets
import urllib.request

ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\03eb3349-20e7-4a47-8ea3-f0f4c69efb0b"

async def capture_screenshot(ws, filename):
    cmd = {"id": 999, "method": "Page.captureScreenshot", "params": {"format": "png"}}
    await ws.send(json.dumps(cmd))
    res = json.loads(await ws.recv())
    data = res.get("result", {}).get("data")
    if data:
        path = f"{ARTIFACTS_DIR}\\{filename}"
        with open(path, "wb") as f:
            f.write(base64.b64decode(data))
        print(f"Captured: {path}")

async def run():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url) as ws:
        # Enable Page domain
        await ws.send(json.dumps({"id": 10, "method": "Page.enable"}))
        await ws.recv()
        
        # 1. Clear session and navigate to /login
        nav_cmd = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    localStorage.removeItem('token');
                    localStorage.removeItem('user');
                    window.location.href = 'http://127.0.0.1:5000/login';
                    return 'Navigating to login';
                })()
                """
            }
        }
        await ws.send(json.dumps(nav_cmd))
        print("Nav result:", await ws.recv())
        await asyncio.sleep(3)
        
        # 2. Check login page state
        check_login = {
            "id": 2,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const googleBtn = document.querySelector('.custom-google-btn, button[class*="google"], .google-btn');
                    const googleIframes = document.querySelectorAll('iframe[src*="accounts.google.com"]');
                    const allButtons = Array.from(document.querySelectorAll('button')).map(b => b.innerText.trim());
                    return {
                        url: window.location.href,
                        hasGoogleBtn: !!googleBtn,
                        googleBtnText: googleBtn ? googleBtn.innerText : null,
                        googleIframeBlockedCount: googleIframes.length,
                        allButtons: allButtons
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(check_login))
        login_state = json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value")
        print("Login page state:", json.dumps(login_state, indent=2))
        
        await capture_screenshot(ws, "google_login_page.png")
        
        # 3. Click Google Sign In button to open account picker modal
        click_google = {
            "id": 3,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const googleBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Google'));
                    if (googleBtn) {
                        googleBtn.click();
                        return 'Clicked Google Button';
                    }
                    return 'Google button not found';
                })()
                """
            }
        }
        await ws.send(json.dumps(click_google))
        print("Click Google:", json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value"))
        await asyncio.sleep(1)
        
        # 4. Verify Account Selector Modal opened
        check_modal = {
            "id": 4,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const modal = document.querySelector('.google-modal-backdrop, .google-modal');
                    const accounts = Array.from(document.querySelectorAll('.google-account-item, .account-select-card')).map(a => a.innerText.trim());
                    return {
                        modalOpen: !!modal,
                        accounts: accounts,
                        modalHTMLSnippet: modal ? modal.innerHTML.slice(0, 300) : null
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(check_modal))
        modal_state = json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value")
        print("Google Account Modal state:", json.dumps(modal_state, indent=2))
        
        await capture_screenshot(ws, "google_account_picker_modal.png")
        
        # 5. Click the first Google Account option (Sadique Amin)
        select_account = {
            "id": 5,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const firstAcc = document.querySelector('.google-account-item, .account-select-card, button[class*="account"]');
                    if (firstAcc) {
                        firstAcc.click();
                        return 'Selected first account';
                    }
                    return 'First account not found';
                })()
                """
            }
        }
        await ws.send(json.dumps(select_account))
        print("Select account result:", json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value"))
        await asyncio.sleep(3)
        
        # 6. Verify Auth Success & LocalStorage
        verify_auth = {
            "id": 6,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    return {
                        url: window.location.href,
                        token: localStorage.getItem('token') ? 'PRESENT (Length: ' + localStorage.getItem('token').length + ')' : 'MISSING',
                        user: localStorage.getItem('user') ? JSON.parse(localStorage.getItem('user')) : null
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(verify_auth))
        auth_state = json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value")
        print("Authenticated state after Google Login:", json.dumps(auth_state, indent=2))
        
        await capture_screenshot(ws, "google_login_success.png")

asyncio.run(run())
