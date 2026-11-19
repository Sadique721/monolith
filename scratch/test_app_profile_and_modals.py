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

async def eval_js(ws, expr):
    msg_id = int(time.time() * 1000) % 1000000
    msg = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await asyncio.wait_for(ws.recv(), timeout=10.0)
        data = json.loads(res)
        if data.get("id") == msg_id:
            return data.get("result", {}).get("result", {}).get("value")

async def main():
    ws_url = get_ws_url()
    print(f"Connecting to Android App WebView: {ws_url}", flush=True)
    async with websockets.connect(ws_url) as ws:
        print("Connected to com.entitykart.app.debug WebView!", flush=True)

        # 1. Navigate to /profile and reload
        await eval_js(ws, "window.location.href = '/profile'")
        await asyncio.sleep(2)

        # Verify profile image is loaded
        img_info = await eval_js(ws, """
        (() => {
            const img = document.querySelector('.profile-avatar-img');
            const previewImg = document.querySelector('.preview-img');
            const navAvatar = document.querySelector('.bottom-nav-avatar');
            return {
                heroImgSrc: img ? img.src : null,
                heroImgComplete: img ? img.complete : null,
                previewImgSrc: previewImg ? previewImg.src : null,
                navAvatarSrc: navAvatar ? navAvatar.src : null,
                navAvatarComplete: navAvatar ? navAvatar.complete : null
            };
        })()
        """)
        print(f"Profile Images in App: {json.dumps(img_info, indent=2)}", flush=True)
        capture_screen("app_profile_verified")

        # 2. Test navigation to Checkout
        print("Navigating to Checkout in Android App...", flush=True)
        await eval_js(ws, "window.location.href = '/checkout?buyNowProductId=1&qty=1'")
        await asyncio.sleep(2.5)

        # Ensure an address is selected
        await eval_js(ws, """
        (() => {
            const firstAddr = document.querySelector('.address-option-card input[type="radio"]');
            if (firstAddr && !firstAddr.checked) {
                firstAddr.click();
            }
        })()
        """)
        await asyncio.sleep(0.5)

        # 3. Select CARD method
        await eval_js(ws, """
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
        })()
        """)
        await asyncio.sleep(0.5)

        # Click action button
        await eval_js(ws, """
        (() => {
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
        })()
        """)
        await asyncio.sleep(1.5)

        # Check modal dimensions and compact styling
        card_modal_stats = await eval_js(ws, """
        (() => {
            const backdrop = document.querySelector('.modal-backdrop');
            const container = document.querySelector('.modal-card-holo-container');
            const card = document.querySelector('.holo-credit-card');
            const buttons = document.querySelectorAll('.modal-footer-flex .btn, .modal-card-holo-container .btn');
            return {
                backdropVisible: !!backdrop,
                containerRect: container ? {
                    width: container.offsetWidth,
                    height: container.offsetHeight,
                    maxHeight: window.getComputedStyle(container).maxHeight
                } : null,
                cardRect: card ? {
                    width: card.offsetWidth,
                    height: card.offsetHeight
                } : null,
                buttonCount: buttons.length
            };
        })()
        """)
        print(f"Holo Card Modal Dimensions in App: {json.dumps(card_modal_stats, indent=2)}", flush=True)
        capture_screen("app_card_modal_compact")

        # Autofill test card data
        await eval_js(ws, """
        (() => {
            const fillBtn = document.querySelector('.btn-autofill-test');
            if (fillBtn) fillBtn.click();
        })()
        """)
        await asyncio.sleep(0.5)
        capture_screen("app_card_modal_filled")

        # Close card modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1)

        # 4. Switch to UPI and test Instant UPI Modal
        print("Opening Instant UPI Modal in Android App...", flush=True)
        await eval_js(ws, """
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
        """)
        await asyncio.sleep(0.5)

        await eval_js(ws, """
        (() => {
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
        })()
        """)
        await asyncio.sleep(1.5)

        upi_modal_stats = await eval_js(ws, """
        (() => {
            const backdrop = document.querySelector('.modal-backdrop');
            const container = document.querySelector('.modal-upi-popup-container');
            const qr = document.querySelector('.upi-modal-qr-image');
            return {
                backdropVisible: !!backdrop,
                containerRect: container ? {
                    width: container.offsetWidth,
                    height: container.offsetHeight,
                    maxHeight: window.getComputedStyle(container).maxHeight
                } : null,
                qrRect: qr ? {
                    width: qr.offsetWidth,
                    height: qr.offsetHeight
                } : null
            };
        })()
        """)
        print(f"Instant UPI Modal Dimensions in App: {json.dumps(upi_modal_stats, indent=2)}", flush=True)
        capture_screen("app_upi_modal_compact")

        # Close UPI modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1)

        print("=== TEST COMPLETED SUCCESSFULLY ===", flush=True)

if __name__ == "__main__":
    asyncio.run(main())
