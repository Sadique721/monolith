import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')

ADB = r"C:\platform-tools\adb.exe"
ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

def take_device_screenshot(filename):
    out_path = os.path.join(ARTIFACTS_DIR, filename)
    tmp_device = f"/sdcard/{filename}"
    subprocess.run([ADB, "shell", f"screencap -p {tmp_device}"], check=True)
    subprocess.run([ADB, "pull", tmp_device, out_path], check=True)
    subprocess.run([ADB, "shell", f"rm {tmp_device}"], check=True)
    print(f"Captured: {out_path} ({os.path.getsize(out_path)} bytes)")
    return out_path

async def main():
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read().decode("utf-8"))
    tab = tabs[0]
    ws_url = tab["webSocketDebuggerUrl"]
    print("Connecting to WebView DevTools:", ws_url)

    async with websockets.connect(ws_url) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp

        # Reload the page to ensure the new CSS/JS is active
        print("Reloading page with ignoreCache...")
        await send("Page.reload", {"ignoreCache": True})
        await asyncio.sleep(2.5)

        # 1. Select CARD payment method and click checkout
        print("Selecting CARD payment method...")
        step1 = """
        (() => {
            const cardRadio = document.querySelector('input[type="radio"][value="CARD"]');
            if (cardRadio) {
                cardRadio.click();
                cardRadio.dispatchEvent(new Event('change', { bubbles: true }));
            }
            const btn = document.querySelector('.checkout-action-btn');
            if (btn) btn.click();
            return { clicked: true };
        })()
        """
        await send("Runtime.evaluate", {"expression": step1, "returnByValue": True})
        await asyncio.sleep(0.8)

        # Autofill card details
        step1_fill = """
        (() => {
            const num = document.querySelector('input[placeholder="4007 0000 0002 7996"], input[name="cardNumber"]');
            const exp = document.querySelector('input[placeholder="MM/YY"], input[name="expiry"]');
            const cvv = document.querySelector('input[placeholder="123"], input[name="cvv"]');
            const name = document.querySelector('input[placeholder="Cardholder Name"], input[name="name"]');
            if (num) { num.value = '4007000000027996'; num.dispatchEvent(new Event('input', { bubbles: true })); }
            if (exp) { exp.value = '12/28'; exp.dispatchEvent(new Event('input', { bubbles: true })); }
            if (cvv) { cvv.value = '786'; cvv.dispatchEvent(new Event('input', { bubbles: true })); }
            if (name) { name.value = 'MD SADIQUE AMIN'; name.dispatchEvent(new Event('input', { bubbles: true })); }
            const modal = document.querySelector('.modal-card-holo-container');
            const r = modal ? modal.getBoundingClientRect() : null;
            return {
                modalFound: !!modal,
                height: r ? r.height : 0,
                width: r ? r.width : 0,
                top: r ? r.top : 0
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": step1_fill, "returnByValue": True})
        print("Native Card Modal Status:", json.dumps(res["result"]["result"].get("value"), indent=2))
        await asyncio.sleep(0.5)

        take_device_screenshot("app_card_modal_native_deployed.png")

        # 2. Close Card Modal and Select UPI
        print("Closing Card Modal and opening UPI Modal...")
        step2 = """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn');
            if (closeBtn) closeBtn.click();
            
            setTimeout(() => {
                const upiRadio = document.querySelector('input[type="radio"][value="UPI"]');
                if (upiRadio) {
                    upiRadio.click();
                    upiRadio.dispatchEvent(new Event('change', { bubbles: true }));
                }
                const btn = document.querySelector('.checkout-action-btn');
                if (btn) btn.click();
            }, 300);
            return { initiated: true };
        })()
        """
        await send("Runtime.evaluate", {"expression": step2, "returnByValue": True})
        await asyncio.sleep(1.2)

        check_upi = """
        (() => {
            const modal = document.querySelector('.modal-upi-popup-container');
            const r = modal ? modal.getBoundingClientRect() : null;
            return {
                modalFound: !!modal,
                height: r ? r.height : 0,
                width: r ? r.width : 0,
                top: r ? r.top : 0
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": check_upi, "returnByValue": True})
        print("Native UPI Modal Status:", json.dumps(res["result"]["result"].get("value"), indent=2))
        await asyncio.sleep(0.5)

        take_device_screenshot("app_upi_modal_native_deployed.png")

if __name__ == '__main__':
    asyncio.run(main())
