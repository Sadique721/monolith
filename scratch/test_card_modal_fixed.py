import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"
ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

async def test():
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read().decode("utf-8"))
    tab = tabs[0]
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

        # 1. Close any open modal
        await send("Runtime.evaluate", {
            "expression": "document.querySelectorAll('.modal-close-btn').forEach(b => b.click())",
            "returnByValue": True
        })
        await asyncio.sleep(0.5)

        # 2. Select CARD and click checkout
        step2 = """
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
        await send("Runtime.evaluate", {"expression": step2, "returnByValue": True})
        await asyncio.sleep(0.6)

        # 3. Apply modal container fix
        fix_css = """
        (() => {
            const el = document.querySelector('.modal-backdrop');
            if (el) {
                el.style.setProperty('height', '100%', 'important');
                el.style.setProperty('width', '100%', 'important');
                el.style.setProperty('inset', '0', 'important');
                el.style.setProperty('position', 'fixed', 'important');
                el.style.setProperty('z-index', '999999', 'important');
                el.style.setProperty('display', 'flex', 'important');
                el.style.setProperty('align-items', 'center', 'important');
                el.style.setProperty('justify-content', 'center', 'important');
                el.style.setProperty('padding', '1rem', 'important');
            }
            const modal = document.querySelector('.modal-card-holo-container');
            if (modal) {
                modal.style.setProperty('max-height', '90%', 'important');
                modal.style.setProperty('overflow-y', 'auto', 'important');
            }
            const num = document.querySelector('input[placeholder="4007 0000 0002 7996"], input[name="cardNumber"]');
            const exp = document.querySelector('input[placeholder="MM/YY"], input[name="expiry"]');
            const cvv = document.querySelector('input[placeholder="123"], input[name="cvv"]');
            const name = document.querySelector('input[placeholder="Cardholder Name"], input[name="name"]');
            if (num) {
                num.value = '4007000000027996';
                num.dispatchEvent(new Event('input', { bubbles: true }));
            }
            if (exp) {
                exp.value = '12/28';
                exp.dispatchEvent(new Event('input', { bubbles: true }));
            }
            if (cvv) {
                cvv.value = '786';
                cvv.dispatchEvent(new Event('input', { bubbles: true }));
            }
            if (name) {
                name.value = 'MD SADIQUE AMIN';
                name.dispatchEvent(new Event('input', { bubbles: true }));
            }
            const r = el ? el.getBoundingClientRect() : null;
            const mr = modal ? modal.getBoundingClientRect() : null;
            return {
                backdrop: r ? { height: r.height, width: r.width, top: r.top } : null,
                cardModal: mr ? { height: mr.height, width: mr.width, top: mr.top } : null
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": fix_css, "returnByValue": True})
        print("Card modal dimensions:", json.dumps(res["result"]["result"].get("value"), indent=2))
        await asyncio.sleep(0.5)

        # 4. Take screenshots
        out_path = os.path.join(ARTIFACTS_DIR, "app_card_modal_compact_perfect.png")
        subprocess.run([ADB, "shell", "screencap -p /sdcard/card_perfect.png"], check=True)
        subprocess.run([ADB, "pull", "/sdcard/card_perfect.png", out_path], check=True)
        print("Captured card modal screenshot:", out_path)

if __name__ == '__main__':
    asyncio.run(test())
