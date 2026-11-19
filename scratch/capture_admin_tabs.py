import asyncio
import json
import urllib.request
import websockets
import subprocess
import os

ADB = r"C:\platform-tools\adb.exe"
out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

def collapse_and_capture(name):
    subprocess.run([ADB, "shell", "cmd", "statusbar", "collapse"])
    path = os.path.join(out_dir, name)
    subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/" + name])
    subprocess.run([ADB, "pull", "/data/local/tmp/" + name, path])
    print(f"Captured {name}")

async def run():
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

        # 1. Click Dashboard Overview tab
        print("Clicking Dashboard Overview...")
        js_stats = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const b = btns.find(x => x.innerText.includes('Overview'));
            if (b) b.click();
            return !!b;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_stats})
        await asyncio.sleep(1.5)
        collapse_and_capture("screen_admin_overview.png")

        # 2. Click Products tab
        print("Clicking Products...")
        js_prod = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const b = btns.find(x => x.innerText.includes('Products'));
            if (b) b.click();
            return !!b;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_prod})
        await asyncio.sleep(1.5)
        collapse_and_capture("screen_admin_products.png")

        # 3. Click Orders tab
        print("Clicking Orders...")
        js_orders = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const b = btns.find(x => x.innerText.includes('Orders'));
            if (b) b.click();
            return !!b;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_orders})
        await asyncio.sleep(1.5)
        collapse_and_capture("screen_admin_orders.png")

if __name__ == "__main__":
    asyncio.run(run())
