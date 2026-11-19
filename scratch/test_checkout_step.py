import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"

async def test_checkout():
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    tab = next(t for t in tabs if "localhost:5000" in t.get("url", ""))
    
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

        # Step 1: Navigate to /checkout
        print("Navigating to /checkout...")
        await send("Runtime.evaluate", {
            "expression": "window.location.href = 'http://localhost:5000/checkout'",
            "returnByValue": True
        })
        
        await asyncio.sleep(3.0)
        
        # Step 2: Check page status
        js_status = """
        (() => {
            const heading = document.querySelector('h1')?.innerText;
            const methods = Array.from(document.querySelectorAll('.payment-card')).map(el => el.innerText.split('\\n')[0]);
            const total = document.querySelector('.total-amount-val')?.innerText;
            return { heading, methods, total, url: window.location.href };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_status, "returnByValue": True})
        print("Checkout state:", json.dumps(res["result"]["result"].get("value"), indent=2))

if __name__ == "__main__":
    asyncio.run(test_checkout())
    
    out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"
    out_file = os.path.join(out_dir, "screen_checkout_active.png")
    subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/screen_chk_active.png"])
    subprocess.run([ADB, "pull", "/data/local/tmp/screen_chk_active.png", out_file])
    print("Saved checkout active screen to:", out_file)
