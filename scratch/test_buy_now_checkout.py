import urllib.request
import json
import websockets
import asyncio
import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"
out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

async def main():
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
                    
        print("1. Navigating to /checkout?buyNowProductId=1&qty=1...")
        await send("Runtime.evaluate", {
            "expression": "window.location.href = 'http://localhost:5000/checkout?buyNowProductId=1&qty=1'"
        })
        await asyncio.sleep(3.5)
        
        # Check checkout state
        res = await send("Runtime.evaluate", {
            "expression": """(() => ({
                url: window.location.href,
                heading: document.querySelector('h1')?.innerText,
                hasSelectedAddr: !!document.querySelector('.address-option-card.selected') || !!document.querySelector('.address-option-card'),
                payCards: document.querySelectorAll('.payment-card').length,
                total: document.querySelector('.summary-total .text-primary')?.innerText
            }))()""",
            "returnByValue": True
        })
        print("Checkout state:", json.dumps(res["result"]["result"]["value"], indent=2))
        
        # 2. Select CARD payment method and click checkout action button
        print("2. Selecting CARD and opening Holographic 3D Card modal...")
        js_card = """
        (() => {
            const comp = ng?.getComponent?.(document.querySelector('app-checkout'));
            if (comp) {
                comp.paymentMethod = 'CARD';
                comp.showCardModal = true;
                return 'Angular comp.showCardModal set directly';
            }
            // Otherwise click label and button
            const cardRadio = document.querySelectorAll('.payment-card')[1];
            if (cardRadio) cardRadio.click();
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            return 'Clicked DOM elements';
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_card, "returnByValue": True})
        print("Trigger Card:", res["result"]["result"].get("value"))
        await asyncio.sleep(1.5)
        
        # Capture screen of Card Modal
        card_file = os.path.join(out_dir, "screen_holographic_card_modal.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/card_modal.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/card_modal.png", card_file])
        print("Captured Holographic Card Modal to:", card_file)
        
        # 3. Autofill test card
        print("3. Autofilling test card...")
        js_autofill = """
        (() => {
            const comp = ng?.getComponent?.(document.querySelector('app-checkout'));
            if (comp) {
                comp.autofillTestCard();
                return 'Called comp.autofillTestCard()';
            }
            const autofillBtn = document.querySelector('.btn-quick-fill');
            if (autofillBtn) autofillBtn.click();
            return 'Clicked .btn-quick-fill';
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_autofill, "returnByValue": True})
        print("Autofill result:", res["result"]["result"].get("value"))
        await asyncio.sleep(1.0)
        
        card_filled_file = os.path.join(out_dir, "screen_holographic_card_filled.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/card_filled.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/card_filled.png", card_filled_file])
        print("Captured Filled Card Modal to:", card_filled_file)
        
        # 4. Close card modal and open Instant UPI modal
        print("4. Opening Instant UPI modal...")
        js_upi = """
        (() => {
            const comp = ng?.getComponent?.(document.querySelector('app-checkout'));
            if (comp) {
                comp.showCardModal = false;
                comp.paymentMethod = 'UPI';
                comp.showUpiModal = true;
                return 'Angular comp.showUpiModal set directly';
            }
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
            const upiRadio = document.querySelectorAll('.payment-card')[2];
            if (upiRadio) upiRadio.click();
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            return 'Clicked DOM elements';
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_upi, "returnByValue": True})
        print("Trigger UPI:", res["result"]["result"].get("value"))
        await asyncio.sleep(1.5)
        
        upi_file = os.path.join(out_dir, "screen_instant_upi_modal.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/upi_modal.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/upi_modal.png", upi_file])
        print("Captured Instant UPI Modal to:", upi_file)

if __name__ == "__main__":
    asyncio.run(main())
