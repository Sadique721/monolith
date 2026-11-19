import asyncio
import json
import base64
import websockets
import urllib.request
import os

ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\62760eea-9821-4db6-955e-b45dec93876f"

async def send_cdp(ws, method, params=None, msg_id=1):
    req = {"id": msg_id, "method": method}
    if params:
        req["params"] = params
    await ws.send(json.dumps(req))
    while True:
        raw = await ws.recv()
        msg = json.loads(raw)
        if msg.get("id") == msg_id:
            return msg

async def eval_js(ws, expr, msg_id=1):
    res = await send_cdp(ws, "Runtime.evaluate", {"expression": expr, "returnByValue": True}, msg_id)
    return res.get("result", {}).get("result", {}).get("value")

async def capture(ws, filename, msg_id=999):
    res = await send_cdp(ws, "Page.captureScreenshot", {"format": "png"}, msg_id)
    data = res.get("result", {}).get("data")
    if data:
        p = os.path.join(ARTIFACTS_DIR, filename)
        with open(p, "wb") as f:
            f.write(base64.b64decode(data))
        print(f"Captured: {filename}")

async def run():
    BASE_URL = "http://127.0.0.1:5000"
    
    # 1. Login via backend to get authenticated JWT
    login_req = urllib.request.Request(
        f"{BASE_URL}/api/users/login",
        data=json.dumps({"email": "entitykart@gmail.com", "password": "Amin@123"}).encode("utf-8"),
        headers={"Content-Type": "application/json"}
    )
    login_data = json.loads(urllib.request.urlopen(login_req).read().decode("utf-8"))
    token = login_data["token"]
    user_info = {
        "id": login_data.get("userId", 1),
        "userId": login_data.get("userId", 1),
        "email": login_data.get("email", "entitykart@gmail.com"),
        "name": login_data.get("name", "Admin User"),
        "role": login_data.get("role", "ADMIN")
    }
    print("Backend Login Success! Got JWT Token.")

    # 2. Connect to WebView
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    print("Connecting to WebView...")
    
    async with websockets.connect(ws_url) as ws:
        await send_cdp(ws, "Page.enable", msg_id=10)
        
        # Inject Auth into localStorage
        set_auth_code = f"""
        localStorage.setItem('token', '{token}');
        localStorage.setItem('user', JSON.stringify({json.dumps(user_info)}));
        localStorage.setItem('API_PORT', '5000');
        """
        await eval_js(ws, set_auth_code, msg_id=11)
        
        # --- TEST 1: ORDERS PAGE ---
        print("\n1. Navigating to /orders...")
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/orders';", msg_id=20)
        await asyncio.sleep(3)
        await capture(ws, "v1_orders_page.png", msg_id=21)
        
        # Check Cancel and Return buttons
        btn_stats = await eval_js(ws, """
        (function() {
            const btns = Array.from(document.querySelectorAll('button'));
            const cancelBtns = btns.filter(b => b.innerText.includes('Cancel Order'));
            const returnBtns = btns.filter(b => b.innerText.includes('Return'));
            return {
                totalOrders: document.querySelectorAll('.order-card').length,
                cancelButtons: cancelBtns.length,
                returnButtons: returnBtns.length
            };
        })()
        """, msg_id=22)
        print("Orders Page Stats:", btn_stats)
        
        # Open Return Modal from delivered order
        print("\nOpening Return Modal on /orders...")
        open_res = await eval_js(ws, """
        (function() {
            const returnBtn = Array.from(document.querySelectorAll('button')).find(b => b.innerText.includes('Return'));
            if (returnBtn) {
                returnBtn.click();
                return 'CLICKED_RETURN';
            }
            return 'NO_BTN';
        })()
        """, msg_id=23)
        print("Open Return Modal Res:", open_res)
        await asyncio.sleep(1.5)
        await capture(ws, "v2_order_return_modal.png", msg_id=24)
        
        # Close Return Modal
        await eval_js(ws, """
        (function() {
            const close = document.querySelector('.modal-close-btn, .modal-backdrop button, [aria-label=\"Close\"]');
            if (close) close.click();
            const cancel = Array.from(document.querySelectorAll('.modal-backdrop button')).find(b => b.innerText.includes('Cancel'));
            if (cancel) cancel.click();
        })()
        """, msg_id=25)
        await asyncio.sleep(1)

        # --- TEST 2: RETURNS PAGE (/returns) ---
        print("\n2. Navigating to /returns...")
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/returns';", msg_id=30)
        await asyncio.sleep(3)
        await capture(ws, "v3_returns_page.png", msg_id=31)
        
        # Click "Request Return" on /returns page
        print("Clicking Request Return on /returns page...")
        click_req = await eval_js(ws, """
        (function() {
            const reqBtn = Array.from(document.querySelectorAll('button')).find(b => b.innerText.includes('Request Return'));
            if (reqBtn) {
                reqBtn.click();
                return 'CLICKED_REQUEST_RETURN';
            }
            return 'NO_REQ_BTN';
        })()
        """, msg_id=32)
        print("Request Return Button Res:", click_req)
        await asyncio.sleep(1.5)
        await capture(ws, "v4_returns_page_modal.png", msg_id=33)
        
        # Close modal
        await eval_js(ws, """
        (function() {
            const cancel = Array.from(document.querySelectorAll('.modal-backdrop button')).find(b => b.innerText.includes('Cancel'));
            if (cancel) cancel.click();
        })()
        """, msg_id=34)
        await asyncio.sleep(1)

        # --- TEST 3: PROFILE PAGE (/profile) ---
        print("\n3. Navigating to /profile...")
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/profile';", msg_id=40)
        await asyncio.sleep(3)
        await capture(ws, "v5_profile_page.png", msg_id=41)

        # --- TEST 4: CART PAGE (/cart) ---
        print("\n4. Navigating to /cart...")
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/cart';", msg_id=50)
        await asyncio.sleep(3)
        await capture(ws, "v6_cart_page.png", msg_id=51)

        # --- TEST 5: HOME PAGE (/home) ---
        print("\n5. Navigating to /home...")
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/home';", msg_id=60)
        await asyncio.sleep(3)
        await capture(ws, "v7_final_home_page.png", msg_id=61)
        print("\n>>> ALL TESTS COMPLETE AND RECORDED! <<<")

if __name__ == "__main__":
    asyncio.run(run())
