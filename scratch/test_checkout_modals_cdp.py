import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os
import sys

ADB = r"C:\platform-tools\adb.exe"
DEVICE = "192.168.1.35:5555"
OUT_DIR = r"d:\current using file\Projects\entitykart-monolith\scratch"

def take_shot(name):
    dev = f"/data/local/tmp/{name}.png"
    loc = os.path.join(OUT_DIR, f"{name}.png")
    subprocess.run([ADB, "-s", DEVICE, "shell", "screencap", "-p", dev], capture_output=True)
    subprocess.run([ADB, "-s", DEVICE, "pull", dev, loc], capture_output=True)
    subprocess.run([ADB, "-s", DEVICE, "shell", "rm", "-f", dev], capture_output=True)
    print(f"Captured: {name}.png ({os.path.getsize(loc)} bytes)")
    return loc

async def run():
    req = urllib.request.Request("http://127.0.0.1:9223/json", headers={"Host": "localhost"})
    with urllib.request.urlopen(req) as r:
        targets = json.loads(r.read().decode())
        ws_url = targets[0]["webSocketDebuggerUrl"].replace("ws://localhost/", "ws://127.0.0.1:9223/")

    async with websockets.connect(ws_url, max_size=25_000_000) as ws:
        msg_id = 0
        async def eval_js(code):
            nonlocal msg_id
            msg_id += 1
            cmd = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": code, "returnByValue": True, "awaitPromise": True}}
            await ws.send(json.dumps(cmd))
            while True:
                resp = json.loads(await asyncio.wait_for(ws.recv(), timeout=15))
                if resp.get("id") == msg_id:
                    return resp.get("result", {}).get("result", {}).get("value")

        print("[*] Navigating to http://127.0.0.1:5000/checkout...")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/checkout';")
        await asyncio.sleep(3.5)
        take_shot("01_checkout_with_items")

        # 1. Trigger Card Modal
        print("[*] Clicking Card Payment Option...")
        await eval_js("""
        (() => {
            const cardRadio = Array.from(document.querySelectorAll('input[name="paymentMethod"]')).find(r => r.value === 'CARD')
                || Array.from(document.querySelectorAll('.payment-method-card')).find(c => c.innerText.includes('Card'));
            if (cardRadio) cardRadio.click();
            const btn = document.querySelector('.checkout-btn, button[class*="place-order"], button[class*="checkout"]');
            if (btn) btn.click();
        })()
        """)
        await asyncio.sleep(1.5)
        take_shot("02_card_payment_modal_live")

        # 2. Trigger Razorpay Modal with Official UPI Icons
        print("[*] Switching to Razorpay Option...")
        await eval_js("""
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn, .close-btn, button[aria-label="Close"]');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1.0)
        
        await eval_js("""
        (() => {
            const rzpRadio = Array.from(document.querySelectorAll('input[name="paymentMethod"]')).find(r => r.value === 'RAZORPAY')
                || Array.from(document.querySelectorAll('.payment-method-card')).find(c => c.innerText.includes('Razorpay'));
            if (rzpRadio) rzpRadio.click();
            const btn = document.querySelector('.checkout-btn, button[class*="place-order"], button[class*="checkout"]');
            if (btn) btn.click();
        })()
        """)
        await asyncio.sleep(2.0)
        take_shot("03_razorpay_upi_modal_live")

        # 3. Test Admin Stats Tab
        print("[*] Navigating to Admin Stats Dashboard...")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/admin?tab=stats';")
        await asyncio.sleep(3.0)
        take_shot("04_admin_stats_dashboard_live")

if __name__ == "__main__":
    asyncio.run(run())
