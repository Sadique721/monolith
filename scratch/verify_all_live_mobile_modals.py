import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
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

        print("[1] Navigating to Checkout with BuyNow product #1...")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/checkout?buyNowProductId=1&qty=1';")
        await asyncio.sleep(3.5)
        take_shot("verify_01_checkout_page")

        print("[2] Opening Authorize.Net 3D Card Modal...")
        await eval_js("""
        (() => {
            const comp = ng.getComponent(document.querySelector('app-checkout'));
            if (comp) {
                comp.showCardModal = true;
                comp.cdr.detectChanges();
                return 'card_modal_opened';
            }
            return 'not_found';
        })()
        """)
        await asyncio.sleep(1.5)
        take_shot("verify_02_card_modal")

        print("[3] Opening UPI QR Modal...")
        await eval_js("""
        (() => {
            const comp = ng.getComponent(document.querySelector('app-checkout'));
            if (comp) {
                comp.showCardModal = false;
                comp.showUpiModal = true;
                comp.cdr.detectChanges();
                return 'upi_modal_opened';
            }
            return 'not_found';
        })()
        """)
        await asyncio.sleep(1.5)
        take_shot("verify_03_upi_qr_modal")

        print("[4] Opening Razorpay Gateway Modal with UPI vector icons...")
        await eval_js("""
        (() => {
            const comp = ng.getComponent(document.querySelector('app-checkout'));
            if (comp) {
                comp.showUpiModal = false;
                comp.openRazorpayModal(81, 'order_test_81', 17500);
                comp.cdr.detectChanges();
                return 'razorpay_modal_opened';
            }
            return 'not_found';
        })()
        """)
        await asyncio.sleep(1.5)
        take_shot("verify_04_razorpay_modal")

        print("[5] Navigating to Orders screen...")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/orders';")
        await asyncio.sleep(3.0)
        take_shot("verify_05_orders_screen")

        print("[6] Navigating to Cart screen...")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/cart';")
        await asyncio.sleep(3.0)
        take_shot("verify_06_cart_screen")

        print("[7] Navigating to Home screen...")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/';")
        await asyncio.sleep(2.5)
        take_shot("verify_07_home_final")

if __name__ == "__main__":
    asyncio.run(run())
