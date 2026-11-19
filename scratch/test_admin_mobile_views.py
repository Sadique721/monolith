import asyncio
import json
import urllib.request
import websockets
import subprocess
import os

ADB = r"C:\platform-tools\adb.exe"
out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

async def test_admin_views():
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    tab = next(t for t in tabs if t["id"] == "8467")
    
    async with websockets.connect(tab["webSocketDebuggerUrl"]) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp

        # 1. Navigate to /admin
        print("1. Navigating to /admin...")
        await send("Runtime.evaluate", {"expression": "window.location.href = 'http://localhost:5000/admin';"})
        await asyncio.sleep(3.5)

        # Helper to capture screen
        def capture(name):
            path = os.path.join(out_dir, name)
            subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/" + name])
            subprocess.run([ADB, "pull", "/data/local/tmp/" + name, path])
            print(f"Captured {name}")

        # Capture Dashboard Overview
        capture("screen_admin_overview.png")

        # 2. Click Products Tab
        print("2. Clicking Products tab...")
        js_products = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const pBtn = btns.find(b => b.innerText.includes('Products'));
            if (pBtn) pBtn.click();
            return !!pBtn;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_products})
        await asyncio.sleep(1.5)
        capture("screen_admin_products.png")

        # 3. Click Orders Tab
        print("3. Clicking Orders tab...")
        js_orders = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const oBtn = btns.find(b => b.innerText.includes('Orders'));
            if (oBtn) oBtn.click();
            return !!oBtn;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_orders})
        await asyncio.sleep(1.5)
        capture("screen_admin_orders.png")

        # 4. Click Payments Tab
        print("4. Clicking Payments tab...")
        js_payments = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const payBtn = btns.find(b => b.innerText.includes('Payments'));
            if (payBtn) payBtn.click();
            return !!payBtn;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_payments})
        await asyncio.sleep(1.5)
        capture("screen_admin_payments.png")

if __name__ == "__main__":
    asyncio.run(test_admin_views())
