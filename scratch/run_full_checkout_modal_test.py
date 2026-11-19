import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"
out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

async def run_test():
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

        # Step 1: Ensure session & add item to cart
        print("1. Preparing cart and session...")
        js_prep = """
        (async () => {
            const token = localStorage.getItem('token');
            if (!token) return 'NO_TOKEN';
            
            // Add product 1 to cart
            try {
                await fetch('http://localhost:5000/api/cart/add?productId=1&quantity=1', {
                    method: 'POST',
                    headers: { 'Authorization': 'Bearer ' + token }
                });
            } catch(e) {}
            
            // Navigate to checkout
            window.location.href = 'http://localhost:5000/checkout';
            return 'NAVIGATED';
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_prep, "returnByValue": True, "awaitPromise": True})
        print("Prep result:", res["result"]["result"].get("value"))
        
        # Wait 3 seconds for checkout page to load
        await asyncio.sleep(3.5)
        
        # Step 2: Verify addresses and items loaded
        js_inspect = """
        (() => {
            const addrCards = document.querySelectorAll('.address-option-card');
            const total = document.querySelector('.summary-total .text-primary')?.innerText;
            const radios = Array.from(document.querySelectorAll('input[type="radio"]')).length;
            return {
                addressCount: addrCards.length,
                total: total,
                radioCount: radios,
                url: window.location.href
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_inspect, "returnByValue": True})
        print("Checkout state:", json.dumps(res["result"]["result"].get("value"), indent=2))
        
        # Step 3: Select Card payment option and trigger modal
        print("2. Opening 3D Holographic Card Modal...")
        js_trigger_card = """
        (() => {
            // Select CARD radio (2nd radio)
            const cardRadio = Array.from(document.querySelectorAll('input[type="radio"]'))[1];
            if (cardRadio) {
                cardRadio.click();
                cardRadio.dispatchEvent(new Event('change', { bubbles: true }));
            }
            
            // Ensure first address is selected if not already
            const addrRadio = document.querySelector('.address-option-card input[type="radio"]');
            if (addrRadio && !addrRadio.checked) {
                addrRadio.click();
            }
            
            // Click checkout action button
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            
            return {
                modalPresent: !!document.querySelector('.modal-card-holo-container'),
                cardVisible: !!document.querySelector('.holo-credit-card')
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_trigger_card, "returnByValue": True})
        print("Card modal open result:", json.dumps(res["result"]["result"].get("value"), indent=2))
        await asyncio.sleep(1.5)
        
        # Capture screen of Holographic Card Modal
        card_screen = os.path.join(out_dir, "screen_holographic_card_modal.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/card_modal.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/card_modal.png", card_screen])
        print("Captured Holographic Card modal to:", card_screen)
        
        # Step 4: Click Autofill Test Card inside modal
        print("3. Clicking Autofill Test Card...")
        js_autofill = """
        (() => {
            const autofillBtn = document.querySelector('.btn-quick-fill');
            if (autofillBtn) autofillBtn.click();
            return {
                cardNum: document.querySelector('.holo-card-number')?.innerText,
                holder: document.querySelector('.holo-meta .holo-value')?.innerText
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_autofill, "returnByValue": True})
        print("Autofill result:", json.dumps(res["result"]["result"].get("value"), indent=2))
        await asyncio.sleep(1.0)
        
        card_filled_screen = os.path.join(out_dir, "screen_holographic_card_filled.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/card_filled.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/card_filled.png", card_filled_screen])
        print("Captured Filled Card modal to:", card_filled_screen)
        
        # Step 5: Close card modal and open Instant UPI QR Modal
        print("4. Closing Card Modal and Opening Instant UPI QR Modal...")
        js_trigger_upi = """
        (() => {
            // Close card modal
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
            
            // Select UPI radio (3rd radio in payment methods)
            const radios = Array.from(document.querySelectorAll('.payment-card input[type="radio"]'));
            const upiRadio = radios[1]; // Index 1 is UPI (COD=0, UPI=1, etc. in payment-card list)
            if (upiRadio) {
                upiRadio.click();
                upiRadio.dispatchEvent(new Event('change', { bubbles: true }));
            }
            
            // Click checkout action button
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            
            return {
                upiModalPresent: !!document.querySelector('.modal-upi-popup-container'),
                qrImagePresent: !!document.querySelector('.upi-modal-qr-image')
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_trigger_upi, "returnByValue": True})
        print("UPI modal open result:", json.dumps(res["result"]["result"].get("value"), indent=2))
        await asyncio.sleep(1.5)
        
        upi_screen = os.path.join(out_dir, "screen_instant_upi_modal.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/upi_modal.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/upi_modal.png", upi_screen])
        print("Captured Instant UPI QR modal to:", upi_screen)

if __name__ == "__main__":
    asyncio.run(run_test())
