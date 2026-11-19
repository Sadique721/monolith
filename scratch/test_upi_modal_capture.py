import asyncio
import json
import urllib.request
import websockets
import subprocess
import os

ADB = r"C:\platform-tools\adb.exe"
out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

async def test_upi():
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

        # 1. Inspect checkout page elements
        print("1. Checking page state...")
        js_inspect = """
        (() => {
            const addrs = document.querySelectorAll('.address-option-card');
            const pCards = document.querySelectorAll('.payment-card');
            return {
                url: window.location.href,
                addressCards: addrs.length,
                paymentCards: pCards.length,
                actionBtn: document.querySelector('.checkout-action-btn')?.innerText
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_inspect, "returnByValue": True})
        print("State:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))

        # 2. Click first address card
        print("2. Clicking address card...")
        js_addr = """
        (() => {
            const addr = document.querySelector('.address-option-card');
            if (addr) addr.click();
            return !!addr;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_addr})
        await asyncio.sleep(0.5)

        # 3. Click UPI payment card
        print("3. Clicking UPI payment card...")
        js_upi = """
        (() => {
            const cards = Array.from(document.querySelectorAll('.payment-card'));
            const upi = cards.find(c => c.innerText.includes('UPI'));
            if (upi) upi.click();
            return !!upi;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_upi})
        await asyncio.sleep(0.5)

        # 4. Check action button text
        js_check_btn = "document.querySelector('.checkout-action-btn')?.innerText"
        res = await send("Runtime.evaluate", {"expression": js_check_btn, "returnByValue": True})
        btn_text = res.get("result", {}).get("result", {}).get("value", "")
        print("Action button text is now:", btn_text.encode('ascii', errors='replace').decode('ascii'))

        # 5. Click action button to open UPI modal
        print("4. Clicking action button...")
        js_click = """
        (() => {
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            return true;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_click})
        await asyncio.sleep(1.5)

        # 6. Check if UPI modal is open
        js_modal = """
        (() => {
            return {
                modalPresent: !!document.querySelector('.modal-upi-popup-container'),
                qrImage: !!document.querySelector('.upi-modal-qr-image'),
                payee: document.querySelector('.payee-name')?.innerText,
                upiId: document.querySelector('.field-val')?.innerText
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_modal, "returnByValue": True})
        val = res.get("result", {}).get("result", {}).get("value")
        print("Modal state:", json.dumps(val, indent=2))

        # 7. Pull screencap
        upi_screen = os.path.join(out_dir, "screen_instant_upi_modal.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/sdcard/screen_temp.png"])
        subprocess.run([ADB, "pull", "/sdcard/screen_temp.png", upi_screen])
        print("Captured Instant UPI QR modal to:", upi_screen)

if __name__ == "__main__":
    asyncio.run(test_upi())
