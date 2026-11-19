import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os
import sys
import io

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')
sys.stderr = io.TextIOWrapper(sys.stderr.buffer, encoding='utf-8', errors='replace')

ADB_BIN = r"C:\platform-tools\adb.exe"
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\03eb3349-20e7-4a47-8ea3-f0f4c69efb0b"

def get_ws_url():
    with urllib.request.urlopen("http://localhost:9223/json") as resp:
        targets = json.loads(resp.read().decode('utf-8'))
        active = [p for p in targets if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)]
        return (active[0] if active else targets[0])['webSocketDebuggerUrl']

def capture_screen(name):
    device_path = f"/data/local/tmp/{name}.png"
    local_path = os.path.join(BRAIN_DIR, f"{name}.png")
    subprocess.run([ADB_BIN, "shell", "screencap", "-p", device_path], check=True)
    subprocess.run([ADB_BIN, "pull", device_path, local_path], check=True)
    print(f"Captured screen: {name}.png", flush=True)
    return local_path

async def eval_js(ws, expr):
    msg_id = int(time.time() * 1000) % 1000000
    msg = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await asyncio.wait_for(ws.recv(), timeout=15.0)
        data = json.loads(res)
        if data.get("id") == msg_id:
            return data.get("result", {}).get("result", {}).get("value")

async def main():
    ws_url = get_ws_url()
    async with websockets.connect(ws_url) as ws:
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/orders'")
        await asyncio.sleep(2.0)
        
        # Click Cancel Order on first card (Order #52)
        click_cancel = await eval_js(ws, """
        (() => {
            // override window.confirm to return true automatically
            window.confirm = () => true;
            const cancelBtn = Array.from(document.querySelectorAll('.order-card button')).find(b => b.textContent.includes('Cancel Order'));
            if (cancelBtn) {
                cancelBtn.scrollIntoView({ behavior: 'instant', block: 'center' });
                cancelBtn.click();
                return 'Clicked Cancel Order';
            }
            return 'Cancel button not found';
        })()
        """)
        print(f"Click Cancel Result: {click_cancel}", flush=True)
        await asyncio.sleep(2.5)
        
        # Check order #52 status
        order_status = await eval_js(ws, """
        (() => {
            const firstCard = document.querySelector('.order-card');
            return {
                header: firstCard?.querySelector('.order-header, h3')?.innerText?.trim(),
                status: firstCard?.querySelector('.order-status, .status-badge')?.innerText?.trim(),
                buttons: Array.from(firstCard?.querySelectorAll('button') || []).map(b => b.innerText.trim())
            };
        })()
        """)
        print(f"Order #52 after Cancel: {json.dumps(order_status, indent=2)}", flush=True)
        capture_screen("11_order_cancelled_verified")

asyncio.run(main())
