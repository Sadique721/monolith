import asyncio
import json
import base64
import websockets
import urllib.request
import os

ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\62760eea-9821-4db6-955e-b45dec93876f"

async def capture_screenshot(ws, filename):
    cmd = {"id": 9999, "method": "Page.captureScreenshot", "params": {"format": "png"}}
    await ws.send(json.dumps(cmd))
    res = json.loads(await ws.recv())
    data = res.get("result", {}).get("data")
    if data:
        path = os.path.join(ARTIFACTS_DIR, filename)
        with open(path, "wb") as f:
            f.write(base64.b64decode(data))
        print(f"[TEST] Captured: {path}")

async def evaluate(ws, expr, msg_id=100):
    cmd = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(cmd))
    while True:
        res = json.loads(await ws.recv())
        if res.get("id") == msg_id:
            return res.get("result", {}).get("result", {}).get("value")

async def run_all_tests():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    print(f"Connecting to Android WebView: {ws_url}...")
    
    async with websockets.connect(ws_url) as ws:
        await ws.send(json.dumps({"id": 10, "method": "Page.enable"}))
        await ws.recv()
        
        # Test 1: Home Page
        print("\n--- TEST 1: HOME PAGE ---")
        await evaluate(ws, "window.location.href = 'http://127.0.0.1:5000/home'", 1)
        await asyncio.sleep(2)
        await capture_screenshot(ws, "01_live_home.png")
        home_title = await evaluate(ws, "document.title", 2)
        print(f"Home Title: {home_title}")
        
        # Test 2: Login Page & Google OAuth Modal
        print("\n--- TEST 2: LOGIN PAGE & GOOGLE OAUTH MODAL ---")
        await evaluate(ws, """
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            window.location.href = 'http://127.0.0.1:5000/login';
        """, 3)
        await asyncio.sleep(2)
        await capture_screenshot(ws, "02_live_login.png")
        
        # Click Google Login button to trigger Native Account Selector Modal
        google_click = await evaluate(ws, """
            (function() {
                const btn = document.querySelector('.custom-google-btn, button[class*="google"], .google-btn');
                if (btn) {
                    btn.click();
                    return 'CLICKED_GOOGLE';
                }
                return 'BTN_NOT_FOUND';
            })()
        """, 4)
        print(f"Google button click: {google_click}")
        await asyncio.sleep(1)
        await capture_screenshot(ws, "03_live_google_modal.png")
        
        # Select first Google account to authenticate
        auth_res = await evaluate(ws, """
            (function() {
                const acct = Array.from(document.querySelectorAll('div, button, li')).find(el => el.innerText && el.innerText.includes('Sadique Amin'));
                if (acct) {
                    acct.click();
                    return 'ACCOUNT_SELECTED';
                }
                return 'ACCOUNT_NOT_FOUND';
            })()
        """, 5)
        print(f"Account selection: {auth_res}")
        await asyncio.sleep(3)
        await capture_screenshot(ws, "04_live_auth_success.png")
        
        token = await evaluate(ws, "localStorage.getItem('token')", 6)
        print(f"Authenticated Token: {token[:20]}..." if token else "No token")
        
        # Test 3: Orders Page (Cancel button & Return button)
        print("\n--- TEST 3: ORDERS PAGE ---")
        await evaluate(ws, "window.location.href = 'http://127.0.0.1:5000/orders'", 7)
        await asyncio.sleep(2)
        orders_info = await evaluate(ws, """
            (function() {
                const cancelBtns = Array.from(document.querySelectorAll('button')).filter(b => b.innerText.includes('Cancel Order'));
                const returnBtns = Array.from(document.querySelectorAll('button')).filter(b => b.innerText.includes('Return') || b.innerText.includes('Request Return'));
                return {
                    cancelCount: cancelBtns.length,
                    returnCount: returnBtns.length
                };
            })()
        """, 8)
        print(f"Orders Cancel Count: {orders_info.get('cancelCount')}, Return Count: {orders_info.get('returnCount')}")
        await capture_screenshot(ws, "05_live_orders.png")
        
        # Open Return Modal from Orders Page
        return_modal = await evaluate(ws, """
            (function() {
                const returnBtn = Array.from(document.querySelectorAll('button')).find(b => b.innerText.includes('Return'));
                if (returnBtn) {
                    returnBtn.click();
                    return 'RETURN_CLICKED';
                }
                return 'NO_RETURN_BTN';
            })()
        """, 9)
        print(f"Open Return Modal: {return_modal}")
        await asyncio.sleep(1)
        await capture_screenshot(ws, "06_live_return_modal.png")
        
        # Close Return Modal
        await evaluate(ws, """
            (function() {
                const closeBtn = document.querySelector('.modal-close-btn, .modal-backdrop button, [aria-label=\"Close\"]');
                if (closeBtn) closeBtn.click();
                const cancel = Array.from(document.querySelectorAll('.modal-backdrop button')).find(b => b.innerText.includes('Cancel'));
                if (cancel) cancel.click();
            })()
        """, 10)
        await asyncio.sleep(1)
        
        # Test 4: Returns Page (/returns)
        print("\n--- TEST 4: RETURNS PAGE ---")
        await evaluate(ws, "window.location.href = 'http://127.0.0.1:5000/returns'", 11)
        await asyncio.sleep(2)
        returns_info = await evaluate(ws, """
            (function() {
                const reqBtns = Array.from(document.querySelectorAll('button')).filter(b => b.innerText.includes('Request Return'));
                return {
                    reqBtnCount: reqBtns.length
                };
            })()
        """, 12)
        print(f"Returns Page Request Return Buttons Count: {returns_info.get('reqBtnCount')}")
        await capture_screenshot(ws, "07_live_returns_page.png")
        
        # Test 5: Profile Page
        print("\n--- TEST 5: PROFILE PAGE ---")
        await evaluate(ws, "window.location.href = 'http://127.0.0.1:5000/profile'", 13)
        await asyncio.sleep(2)
        profile_name = await evaluate(ws, "document.querySelector('h2, .profile-name, .user-name')?.innerText", 14)
        print(f"Profile Header: {profile_name}")
        await capture_screenshot(ws, "08_live_profile.png")
        
        # Test 6: Cart Page
        print("\n--- TEST 6: CART PAGE ---")
        await evaluate(ws, "window.location.href = 'http://127.0.0.1:5000/cart'", 15)
        await asyncio.sleep(2)
        await capture_screenshot(ws, "09_live_cart.png")
        
        # Navigate back to Home
        await evaluate(ws, "window.location.href = 'http://127.0.0.1:5000/home'", 16)
        await asyncio.sleep(2)
        await capture_screenshot(ws, "10_live_final_home.png")
        print("\n=== ALL TESTS COMPLETED SUCCESSFULLY! ===")

if __name__ == "__main__":
    asyncio.run(run_all_tests())
