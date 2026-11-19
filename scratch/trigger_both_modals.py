import asyncio
import json
import urllib.request
import websockets
import subprocess
import os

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

        print("[1] Navigating to Checkout with BuyNow...")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/checkout?buyNowProductId=1&qty=1';")
        await asyncio.sleep(3.5)

        print("[2] Selecting Card option and clicking Checkout...")
        card_res = await eval_js("""
        (() => {
            const cards = document.querySelectorAll('.payment-card');
            // Index 1 is CARD
            if (cards.length > 1) {
                cards[1].click();
            }
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) {
                btn.click();
                return 'checkout_clicked';
            }
            return 'btn_not_found';
        })()
        """)
        print("Card Click Result:", card_res)
        await asyncio.sleep(2.5)
        take_shot("verify_modal_card_live")

        print("[3] Closing Card modal...")
        await eval_js("""
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1.0)

        print("[4] Selecting Razorpay option and clicking Checkout...")
        rzp_res = await eval_js("""
        (() => {
            const cards = document.querySelectorAll('.payment-card');
            // Index 3 is RAZORPAY
            if (cards.length > 3) {
                cards[3].click();
            }
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) {
                btn.click();
                return 'rzp_checkout_clicked';
            }
            return 'btn_not_found';
        })()
        """)
        print("Razorpay Click Result:", rzp_res)
        await asyncio.sleep(3.0)
        take_shot("verify_modal_razorpay_live")

if __name__ == "__main__":
    asyncio.run(run())
