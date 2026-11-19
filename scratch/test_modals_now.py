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
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

def get_ws_url():
    with urllib.request.urlopen("http://localhost:9224/json") as resp:
        targets = json.loads(resp.read().decode('utf-8'))
        return targets[0]['webSocketDebuggerUrl']

def capture_screen(name):
    device_path = f"/data/local/tmp/{name}.png"
    local_path = os.path.join(BRAIN_DIR, f"{name}.png")
    subprocess.run([ADB_BIN, "shell", "screencap", "-p", device_path], check=True)
    subprocess.run([ADB_BIN, "pull", device_path, local_path], check=True)
    print(f"Captured screen: {name}.png", flush=True)
    return local_path

async def send_cmd(ws, method, params=None):
    msg_id = int(time.time() * 1000) % 1000000
    msg = {"id": msg_id, "method": method}
    if params:
        msg["params"] = params
    await ws.send(json.dumps(msg))
    while True:
        res = await asyncio.wait_for(ws.recv(), timeout=8.0)
        data = json.loads(res)
        if data.get("id") == msg_id:
            return data.get("result", {}).get("result", {}).get("value")

async def main():
    ws_url = get_ws_url()
    print(f"Connecting to Android App WebView: {ws_url}", flush=True)
    async with websockets.connect(ws_url) as ws:
        # Check current URL
        curr_url = await send_cmd(ws, "Runtime.evaluate", {"expression": "window.location.href", "returnByValue": True})
        print(f"Current URL: {curr_url}", flush=True)

        if '/checkout' not in curr_url:
            print("Navigating to checkout...", flush=True)
            # Send navigation without waiting on destroyed context
            await ws.send(json.dumps({"id": 1, "method": "Page.navigate", "params": {"url": "http://127.0.0.1:5000/checkout?buyNowProductId=1&qty=1"}}))
            await asyncio.sleep(3)

        # Ensure address is selected
        await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const firstAddr = document.querySelector('.address-option-card input[type="radio"]');
            if (firstAddr && !firstAddr.checked) firstAddr.click();
            return 'Addr checked';
        })()
        """, "returnByValue": True})

        # Select CARD method
        await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const cardRadio = document.querySelector('input[value="CARD"]');
            if (cardRadio) {
                cardRadio.click();
                cardRadio.dispatchEvent(new Event('change', { bubbles: true }));
            }
            const cards = document.querySelectorAll('.payment-card');
            for (const c of cards) {
                if (c.innerText.includes('Credit') || c.innerText.includes('Authorize')) {
                    c.click();
                    break;
                }
            }
            return 'Card selected';
        })()
        """, "returnByValue": True})
        await asyncio.sleep(0.5)

        # Click the checkout button to open the Holographic Card modal
        await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            return 'Clicked';
        })()
        """, "returnByValue": True})
        await asyncio.sleep(1.5)

        # Measure modal and card
        dim = await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const modal = document.querySelector('.modal-card-holo-container');
            if (!modal) return 'MODAL_NOT_FOUND';
            const rect = modal.getBoundingClientRect();
            const card = modal.querySelector('.holo-credit-card');
            const cardRect = card ? card.getBoundingClientRect() : null;
            return {
                modalTop: rect.top,
                modalBottom: rect.bottom,
                modalWidth: rect.width,
                modalHeight: rect.height,
                windowH: window.innerHeight,
                cardWidth: cardRect ? cardRect.width : null,
                cardHeight: cardRect ? cardRect.height : null
            };
        })()
        """, "returnByValue": True})
        print(f"Holo Card Modal Dimensions: {json.dumps(dim, indent=2)}", flush=True)
        capture_screen("app_card_modal_fixed")

        # Autofill test card data
        await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const btn = document.querySelector('.btn-autofill-test');
            if (btn) btn.click();
        })()
        """, "returnByValue": True})
        await asyncio.sleep(0.5)
        capture_screen("app_card_modal_filled_fixed")

        # Close card modal
        await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const btn = document.querySelector('.modal-close-btn');
            if (btn) btn.click();
        })()
        """, "returnByValue": True})
        await asyncio.sleep(1)

        # Switch to UPI option
        print("Opening UPI Modal...", flush=True)
        await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const upiRadio = document.querySelector('input[value="UPI"]');
            if (upiRadio) {
                upiRadio.click();
                upiRadio.dispatchEvent(new Event('change', { bubbles: true }));
            }
            const cards = document.querySelectorAll('.payment-card');
            for (const c of cards) {
                if (c.innerText.includes('UPI')) {
                    c.click();
                    break;
                }
            }
        })()
        """, "returnByValue": True})
        await asyncio.sleep(0.5)

        await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
        })()
        """, "returnByValue": True})
        await asyncio.sleep(1.5)

        upi_dim = await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const modal = document.querySelector('.modal-upi-popup-container');
            if (!modal) return 'UPI_MODAL_NOT_FOUND';
            const rect = modal.getBoundingClientRect();
            const qr = modal.querySelector('.upi-modal-qr-image');
            const qrRect = qr ? qr.getBoundingClientRect() : null;
            return {
                modalTop: rect.top,
                modalBottom: rect.bottom,
                modalWidth: rect.width,
                modalHeight: rect.height,
                windowH: window.innerHeight,
                qrWidth: qrRect ? qrRect.width : null,
                qrHeight: qrRect ? qrRect.height : null
            };
        })()
        """, "returnByValue": True})
        print(f"UPI Modal Dimensions: {json.dumps(upi_dim, indent=2)}", flush=True)
        capture_screen("app_upi_modal_fixed")

        # Close UPI modal
        await send_cmd(ws, "Runtime.evaluate", {"expression": """
        (() => {
            const btn = document.querySelector('.modal-close-btn');
            if (btn) btn.click();
        })()
        """, "returnByValue": True})
        await asyncio.sleep(1)

        print("=== MODALS TEST FINISHED SUCCESSFULLY ===", flush=True)

if __name__ == "__main__":
    asyncio.run(main())
