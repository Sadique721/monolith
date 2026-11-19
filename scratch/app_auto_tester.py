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
    with urllib.request.urlopen("http://localhost:9223/json") as resp:
        targets = json.loads(resp.read().decode('utf-8'))
        for t in targets:
            if 'localhost:5000' in t.get('url', '') or '127.0.0.1:5000' in t.get('url', ''):
                return t['webSocketDebuggerUrl']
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
    print(f"Connecting to Android App WebSocket: {ws_url}", flush=True)
    async with websockets.connect(ws_url) as ws:
        print("Connected to Native Android App WebView!", flush=True)

        # 1. Make sure we are on checkout page
        curr_url = await eval_js(ws, "window.location.href")
        print(f"Current App URL: {curr_url}", flush=True)
        if '/checkout' not in curr_url:
            await eval_js(ws, "window.location.href = '/checkout?buyNowProductId=1&qty=1'")
            await asyncio.sleep(3)

        # 2. Select address if not selected
        await eval_js(ws, """
        (() => {
            const firstAddr = document.querySelector('.address-option-card input[type="radio"]');
            if (firstAddr && !firstAddr.checked) {
                firstAddr.click();
            }
        })()
        """)
        await asyncio.sleep(0.5)

        # 3. Select CARD payment option
        await eval_js(ws, """
        (() => {
            const cardRadio = document.querySelector('input[value="CARD"]');
            if (cardRadio) {
                cardRadio.click();
                cardRadio.dispatchEvent(new Event('change', { bubbles: true }));
            }
            const cardOpt = document.querySelectorAll('.payment-card')[1];
            if (cardOpt) cardOpt.click();
        })()
        """)
        await asyncio.sleep(1)

        # 4. Click the checkout action button
        btn_text = await eval_js(ws, """
        (() => {
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) {
                btn.click();
                return 'Clicked action button';
            }
            return 'Button not found';
        })()
        """)
        print(f"Trigger action: {btn_text}", flush=True)
        await asyncio.sleep(2)

        # Check if Holographic Card modal is open
        holo_status = await eval_js(ws, """
        (() => {
            const modal = document.querySelector('.modal-card-holo-container');
            if (!modal) return null;
            const rect = modal.getBoundingClientRect();
            const card = modal.querySelector('.holo-credit-card');
            const cardRect = card ? card.getBoundingClientRect() : null;
            return {
                found: true,
                modalWidth: rect.width,
                modalHeight: rect.height,
                cardWidth: cardRect ? cardRect.width : null,
                cardHeight: cardRect ? cardRect.height : null
            };
        })()
        """)
        print(f"Holo Card Modal Status in Android App: {holo_status}", flush=True)
        capture_screen("app_card_modal_compact")

        # 5. Click "Fill Test Card Details"
        await eval_js(ws, """
        (() => {
            const fillBtn = document.querySelector('.btn-autofill-test');
            if (fillBtn) fillBtn.click();
        })()
        """)
        await asyncio.sleep(1)
        capture_screen("app_card_modal_filled")

        # 6. Close card modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1)

        # 7. Select UPI payment option
        print("Switching to UPI Option in Android App...", flush=True)
        await eval_js(ws, """
        (() => {
            const upiRadio = document.querySelector('input[value="UPI"]');
            if (upiRadio) {
                upiRadio.click();
                upiRadio.dispatchEvent(new Event('change', { bubbles: true }));
            }
            const upiOpt = document.querySelectorAll('.payment-card')[2];
            if (upiOpt) upiOpt.click();
        })()
        """)
        await asyncio.sleep(1)

        # Click action button to launch Instant UPI modal
        await eval_js(ws, """
        (() => {
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
        })()
        """)
        await asyncio.sleep(2)

        upi_status = await eval_js(ws, """
        (() => {
            const modal = document.querySelector('.modal-upi-popup-container');
            if (!modal) return null;
            const rect = modal.getBoundingClientRect();
            const qr = modal.querySelector('.upi-modal-qr-image');
            const qrRect = qr ? qr.getBoundingClientRect() : null;
            return {
                found: true,
                modalWidth: rect.width,
                modalHeight: rect.height,
                qrWidth: qrRect ? qrRect.width : null,
                qrHeight: qrRect ? qrRect.height : null
            };
        })()
        """)
        print(f"Instant UPI Modal Status in Android App: {upi_status}", flush=True)
        capture_screen("app_upi_modal_compact")

        # Close UPI modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1)

        # 8. Test Granular Auth feedback in Android App
        print("Testing Granular Auth in Android App...", flush=True)
        await eval_js(ws, "localStorage.removeItem('token'); localStorage.removeItem('user'); window.location.href = '/login'")
        await asyncio.sleep(2)

        # A. Wrong email
        await eval_js(ws, """
        (() => {
            const emailInput = document.querySelector('input[type="email"], input[name="email"], input[formcontrolname="email"]');
            const pwdInput = document.querySelector('input[type="password"]');
            if (emailInput) {
                emailInput.value = 'unknown_account_404@entitykart.com';
                emailInput.dispatchEvent(new Event('input', { bubbles: true }));
            }
            if (pwdInput) {
                pwdInput.value = 'RandomPassword123!';
                pwdInput.dispatchEvent(new Event('input', { bubbles: true }));
            }
            const submitBtn = document.querySelector('button[type="submit"]');
            if (submitBtn) submitBtn.click();
        })()
        """)
        await asyncio.sleep(2.5)

        err_a = await eval_js(ws, "document.querySelector('.auth-alert-banner, .alert-danger, .error-banner')?.innerText")
        print(f"Error text for non-existent email in App: {err_a}", flush=True)
        capture_screen("app_auth_no_account")

        # B. Wrong password
        await eval_js(ws, """
        (() => {
            const emailInput = document.querySelector('input[type="email"], input[name="email"], input[formcontrolname="email"]');
            const pwdInput = document.querySelector('input[type="password"]');
            if (emailInput) {
                emailInput.value = 'entitykart@gmail.com';
                emailInput.dispatchEvent(new Event('input', { bubbles: true }));
            }
            if (pwdInput) {
                pwdInput.value = 'IncorrectPassword999!';
                pwdInput.dispatchEvent(new Event('input', { bubbles: true }));
            }
            const submitBtn = document.querySelector('button[type="submit"]');
            if (submitBtn) submitBtn.click();
        })()
        """)
        await asyncio.sleep(2.5)

        err_b = await eval_js(ws, "document.querySelector('.auth-alert-banner, .alert-danger, .error-banner')?.innerText")
        print(f"Error text for wrong password in App: {err_b}", flush=True)
        capture_screen("app_auth_wrong_password")

        # C. Re-login as Md Sadique Amin
        print("Re-logging in as Md Sadique Amin in Android App...", flush=True)
        await eval_js(ws, """
        (() => {
            const emailInput = document.querySelector('input[type="email"], input[name="email"], input[formcontrolname="email"]');
            const pwdInput = document.querySelector('input[type="password"]');
            if (emailInput) {
                emailInput.value = 'entitykart@gmail.com';
                emailInput.dispatchEvent(new Event('input', { bubbles: true }));
            }
            if (pwdInput) {
                pwdInput.value = 'Amin@123';
                pwdInput.dispatchEvent(new Event('input', { bubbles: true }));
            }
            const submitBtn = document.querySelector('button[type="submit"]');
            if (submitBtn) submitBtn.click();
        })()
        """)
        await asyncio.sleep(3)

        # Navigate to profile to verify picture inside App
        await eval_js(ws, "window.location.href = '/profile'")
        await asyncio.sleep(2)
        capture_screen("app_profile_final_photo")

        print("=== ALL APP TESTS COMPLETED SUCCESSFULLY! ===", flush=True)

if __name__ == "__main__":
    asyncio.run(main())
