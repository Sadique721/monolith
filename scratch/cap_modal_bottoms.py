import asyncio
import json
import urllib.request
import websockets
import subprocess
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')
ADB = r'C:\platform-tools\adb.exe'
artifact_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04"

def cap(name):
    dev = f"/sdcard/{name}"
    loc = os.path.join(artifact_dir, name)
    subprocess.run([ADB, "shell", f"screencap -p {dev}"], check=True)
    subprocess.run([ADB, "pull", dev, loc], check=True)
    subprocess.run([ADB, "shell", f"rm {dev}"], check=True)
    print(f"[SCREENSHOT] Saved: {loc}")

async def run():
    req = urllib.request.urlopen('http://127.0.0.1:9223/json/list')
    tabs = json.loads(req.read().decode('utf-8'))
    async with websockets.connect(tabs[0]['webSocketDebuggerUrl']) as ws:
        msg_id = 0
        async def call(expr):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({'id': msg_id, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get('id') == msg_id:
                    return res.get('result', {}).get('result', {}).get('value')

        # 1. Open bell panel
        print("Opening bell panel...")
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(1)

        # 2. Open Order #75 (Multi-Item Order)
        print("Opening Order #75...")
        await call("document.querySelectorAll('.notif-item')[0]?.click()")
        await asyncio.sleep(1)

        # Scroll .modal-card-body to bottom
        await call("document.querySelector('.modal-card-body').scrollTop = 9999")
        await asyncio.sleep(1)
        cap("multi_item_order75_scrolled_bottom.png")

        # Close modal
        await call("document.querySelector('.btn-close-modal')?.click() || document.querySelector('.notif-modal-backdrop')?.click()")
        await asyncio.sleep(1)

        # 3. Open bell panel again
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(1)

        # 4. Open Order #74 (Single-Item Order)
        print("Opening Order #74...")
        await call("document.querySelectorAll('.notif-item')[1]?.click()")
        await asyncio.sleep(1)

        # Scroll .modal-card-body to bottom
        await call("document.querySelector('.modal-card-body').scrollTop = 9999")
        await asyncio.sleep(1)
        cap("single_item_order74_scrolled_bottom.png")

        await call("document.querySelector('.btn-close-modal')?.click() || document.querySelector('.notif-modal-backdrop')?.click()")

asyncio.run(run())
