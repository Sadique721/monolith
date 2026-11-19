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

async def verify():
    req = urllib.request.urlopen('http://127.0.0.1:9223/json/list')
    tabs = json.loads(req.read().decode('utf-8'))
    async with websockets.connect(tabs[0]['webSocketDebuggerUrl']) as ws:
        msg_id = 0
        async def call(expr, await_promise=False):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({'id': msg_id, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True, 'awaitPromise': await_promise}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get('id') == msg_id:
                    return res.get('result', {}).get('result', {}).get('value')
        
        # 1. Open bell panel
        print("Opening bell panel...")
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(1)

        items = await call("""
        Array.from(document.querySelectorAll('.notif-item')).map(el => ({
            title: el.querySelector('.notif-item-title')?.innerText?.trim() || '',
            time: el.querySelector('.notif-item-time')?.innerText?.trim() || ''
        }))
        """)
        print("Notifs listed in bell panel:", json.dumps(items[:5], indent=2))
        cap("evidence_bell_panel_live.png")

        # 2. Click first item (Order #75 - Multi-Item)
        print("Clicking top notif (Multi-item Order #75)...")
        await call("document.querySelectorAll('.notif-item')[0]?.click()")
        await asyncio.sleep(1.5)

        # Scroll modal down to reveal package items and bottom single invoice link
        await call("document.querySelector('.notif-modal-card').scrollTop = 450")
        await asyncio.sleep(0.5)
        cap("evidence_order75_multi_items.png")

        await call("document.querySelector('.notif-modal-card').scrollTop = 9999")
        await asyncio.sleep(0.5)
        cap("evidence_order75_bottom_invoice.png")

        # Close modal
        await call("document.querySelector('.btn-close-modal')?.click() || document.querySelector('.notif-modal-backdrop')?.click()")
        await asyncio.sleep(1)

        # 3. Open bell panel again
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(1)

        # Click second item (Order #74 - Single Item)
        print("Clicking second notif (Single-item Order #74)...")
        await call("document.querySelectorAll('.notif-item')[1]?.click()")
        await asyncio.sleep(1.5)

        await call("document.querySelector('.notif-modal-card').scrollTop = 9999")
        await asyncio.sleep(0.5)
        cap("evidence_order74_single_bottom_invoice.png")

        await call("document.querySelector('.btn-close-modal')?.click() || document.querySelector('.notif-modal-backdrop')?.click()")

asyncio.run(verify())
