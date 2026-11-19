import asyncio
import json
import urllib.request
import websockets
import subprocess
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')
ADB = r"C:\platform-tools\adb.exe"

def take_screenshot(name):
    out = os.path.join("scratch", name)
    subprocess.run([ADB, "shell", "screencap -p /sdcard/scr.png"], check=True)
    subprocess.run([ADB, "pull", "/sdcard/scr.png", out], check=True)
    subprocess.run([ADB, "shell", "rm /sdcard/scr.png"], check=True)
    print(f"Captured: {out} ({os.path.getsize(out)} bytes)")
    return out

async def run():
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read().decode())
    ws_url = tabs[0]["webSocketDebuggerUrl"]
    async with websockets.connect(ws_url) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            cur = msg_id
            await ws.send(json.dumps({"id": cur, "method": method, "params": params or {}}))
            while True:
                r = json.loads(await ws.recv())
                if r.get("id") == cur:
                    return r.get("result", {})

        print("1. Reloading page...")
        await send("Page.reload", {"ignoreCache": True})
        await asyncio.sleep(2.5)

        print("2. Opening bell dropdown...")
        await send("Runtime.evaluate", {"expression": "document.querySelector('.notif-bell-btn').click()"})
        await asyncio.sleep(1.0)

        print("3. Clicking first notification item...")
        await send("Runtime.evaluate", {"expression": "document.querySelector('.notif-item').click()"})
        await asyncio.sleep(1.5)

        # Inspect dimensions
        dim_res = await send("Runtime.evaluate", {"expression": """(() => {
            const card = document.querySelector('.notif-modal-card');
            const body = document.querySelector('.modal-card-body');
            return {
                cardH: card ? card.offsetHeight : null,
                bodyH: body ? body.offsetHeight : null,
                cardMaxH: card ? getComputedStyle(card).maxHeight : null
            };
        })()""", "returnByValue": True})
        print("Dimensions:", json.dumps(dim_res.get("result", {}).get("value"), indent=2))

        take_screenshot("app_notif_modal_fixed.png")

if __name__ == "__main__":
    asyncio.run(run())
