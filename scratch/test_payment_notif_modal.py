import asyncio
import json
import urllib.request
import websockets
import subprocess
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')
ADB = r"C:\platform-tools\adb.exe"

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

        print("1. Closing current modal...")
        await send("Runtime.evaluate", {"expression": "document.querySelector('.modal-close-btn').click()"})
        await asyncio.sleep(1)

        print("2. Opening bell dropdown...")
        await send("Runtime.evaluate", {"expression": "document.querySelector('.notif-bell-btn').click()"})
        await asyncio.sleep(1)

        print("3. Clicking Payment notification...")
        res = await send("Runtime.evaluate", {"expression": """(() => {
            const items = document.querySelectorAll('.notif-item');
            const target = Array.from(items).find(i => i.textContent.includes('Payment Failed') || i.textContent.includes('Payment Confirmed'));
            if (target) {
                target.click();
                return { clicked: target.querySelector('.notif-title').textContent.trim() };
            }
            return { error: 'not found' };
        })()""", "returnByValue": True})
        print("Target clicked:", json.dumps(res.get("result", {}).get("value"), indent=2, ensure_ascii=False))
        await asyncio.sleep(1.5)

        out = r"scratch\app_notif_modal_payment.png"
        subprocess.run([ADB, "shell", "screencap -p /sdcard/scr.png"], check=True)
        subprocess.run([ADB, "pull", "/sdcard/scr.png", out], check=True)
        subprocess.run([ADB, "shell", "rm /sdcard/scr.png"], check=True)
        print("Captured payment modal:", out)

if __name__ == "__main__":
    asyncio.run(run())
