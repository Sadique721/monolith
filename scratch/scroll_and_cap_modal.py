import asyncio
import json
import urllib.request
import websockets
import subprocess
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')
ADB = r'C:\platform-tools\adb.exe'
artifact_dir = r'C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04'

async def scroll_modal():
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
        
        # Scroll modal to bottom
        await call("document.querySelector('.notif-modal-card').scrollTop = 9999")
        await asyncio.sleep(1)
        
        dev = '/sdcard/modal_scrolled_invoice.png'
        loc = os.path.join(artifact_dir, 'modal_scrolled_invoice.png')
        subprocess.run([ADB, 'shell', f'screencap -p {dev}'], check=True)
        subprocess.run([ADB, 'pull', dev, loc], check=True)
        subprocess.run([ADB, 'shell', f'rm {dev}'], check=True)
        print('Captured modal bottom screenshot!')

asyncio.run(scroll_modal())
