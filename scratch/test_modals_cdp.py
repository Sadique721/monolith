import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"
out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

async def run_modal_tests():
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

        # Click address card if needed
        js_select_addr = """
        (() => {
            const addrCard = document.querySelector('.address-option-card');
            if (addrCard) addrCard.click();
            return { addrClicked: !!addrCard };
        })()
        """
        await send("Runtime.evaluate", {"expression": js_select_addr, "returnByValue": True})
        await asyncio.sleep(0.5)

        # 1. Click CARD label (index 1) and click checkout action button
        print("1. Clicking Card option and Checkout button...")
        js_open_card = """
        (() => {
            const cardLabel = document.querySelectorAll('.payment-card')[1];
            if (cardLabel) cardLabel.click();
            
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            
            return {
                cardLabelClicked: !!cardLabel,
                btnClicked: !!btn
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_open_card, "returnByValue": True})
        print("Trigger Card:", res["result"]["result"].get("value"))
        await asyncio.sleep(1.5)
        
        # Check if modal is present
        js_check_card_modal = """
        (() => {
            const modal = document.querySelector('.modal-card-holo-container');
            const cardStage = document.querySelector('.holo-credit-card');
            const kicker = document.querySelector('.modal-kicker')?.innerText;
            return {
                modalPresent: !!modal,
                cardStage: !!cardStage,
                kicker: kicker
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_check_card_modal, "returnByValue": True})
        print("Card Modal State:", json.dumps(res["result"]["result"].get("value"), indent=2))
        
        # Capture screen of Holographic Card Modal
        card_screen = os.path.join(out_dir, "screen_holographic_card_modal.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/card_modal.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/card_modal.png", card_screen])
        print("Saved Holographic Card modal screenshot to:", card_screen)
        
        # 2. Click Quick Autofill test card inside modal
        print("2. Clicking Autofill Sandbox Card...")
        js_autofill = """
        (() => {
            const autofillBtn = document.querySelector('.btn-quick-fill');
            if (autofillBtn) autofillBtn.click();
            return {
                autofillClicked: !!autofillBtn,
                cardNum: document.querySelector('.holo-card-number')?.innerText
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_autofill, "returnByValue": True})
        print("Autofill result:", json.dumps(res["result"]["result"].get("value"), indent=2))
        await asyncio.sleep(1.0)
        
        card_filled_screen = os.path.join(out_dir, "screen_holographic_card_filled.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/card_filled.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/card_filled.png", card_filled_screen])
        print("Saved Filled Holographic Card modal screenshot to:", card_filled_screen)

        # 3. Close Card modal and open UPI QR modal
        print("3. Closing Card modal and Opening Instant UPI modal...")
        js_open_upi = """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
            
            // UPI is 3rd label (index 2)
            const upiLabel = document.querySelectorAll('.payment-card')[2];
            if (upiLabel) upiLabel.click();
            
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            
            return {
                upiLabelClicked: !!upiLabel,
                btnClicked: !!btn
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_open_upi, "returnByValue": True})
        print("Trigger UPI:", res["result"]["result"].get("value"))
        await asyncio.sleep(1.5)
        
        js_check_upi = """
        (() => {
            const modal = document.querySelector('.modal-upi-popup-container');
            const qrImg = document.querySelector('.upi-modal-qr-image');
            const kicker = document.querySelector('.modal-kicker-upi')?.innerText;
            return {
                upiModalPresent: !!modal,
                qrImgPresent: !!qrImg,
                kicker: kicker
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_check_upi, "returnByValue": True})
        print("UPI Modal State:", json.dumps(res["result"]["result"].get("value"), indent=2))
        
        upi_screen = os.path.join(out_dir, "screen_instant_upi_modal.png")
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/upi_modal.png"])
        subprocess.run([ADB, "pull", "/data/local/tmp/upi_modal.png", upi_screen])
        print("Saved Instant UPI QR modal screenshot to:", upi_screen)

if __name__ == "__main__":
    asyncio.run(run_modal_tests())
