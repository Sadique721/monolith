import asyncio
import json
import urllib.request
import websockets
import base64
import os
import sys
import time

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
    except Exception:
        pass

ARTIFACT_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\a25d3e9f-8050-497a-8086-3b58b7d21386"

async def main():
    print("Connecting to CDP...")
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read())
    ws_url = tabs[0]["webSocketDebuggerUrl"]
    print("Target:", tabs[0]["title"], "URL:", tabs[0]["url"])

    async with websockets.connect(ws_url) as ws:
        msg_id = 0
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            payload = {"id": msg_id, "method": method}
            if params: payload["params"] = params
            await ws.send(json.dumps(payload))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp.get("result", {})

        # Navigate to product 1
        print("Navigating to product 1...")
        await send("Runtime.evaluate", {"expression": "window.location.href = '/product/1';"})
        await asyncio.sleep(4.0)

        # Evaluate DOM
        check_script = """
        (() => {
            const thumbs = Array.from(document.querySelectorAll('.thumb-box')).map(el => el.querySelector('img')?.src);
            const variantBtns = Array.from(document.querySelectorAll('.variant-btn')).map(b => b.innerText.trim());
            const price = document.querySelector('.current-price')?.innerText.trim();
            const pinCard = document.querySelector('.pincode-card') !== null;
            return { thumbsCount: thumbs.length, thumbs, variantBtns, price, hasPincodeCard: pinCard };
        })()
        """
        eval_res = await send("Runtime.evaluate", {"expression": check_script, "returnByValue": True})
        print("Product Page DOM Evaluation:")
        print(json.dumps(eval_res.get("result", {}).get("value", {}), indent=2))

        # Test Pincode verification live on mobile screen
        print("Testing Pincode entry: 560001...")
        pin_test_script = """
        (() => {
            const input = document.querySelector('.pincode-card input');
            const btn = document.querySelector('.pincode-card button');
            if (input && btn) {
                input.value = '560001';
                input.dispatchEvent(new Event('input'));
                btn.click();
                return 'CLICKED_PINCODE_CHECK';
            }
            return 'PIN_ELEMENTS_NOT_FOUND';
        })()
        """
        pin_res = await send("Runtime.evaluate", {"expression": pin_test_script, "returnByValue": True})
        print("Pincode check trigger:", pin_res.get("result", {}).get("value"))
        await asyncio.sleep(1.5)

        # Inspect Pincode result in DOM
        pin_result_script = """
        (() => {
            const card = document.querySelector('.pincode-card');
            return card ? card.innerText.trim().replace(/\\n/g, ' | ') : 'NO_CARD';
        })()
        """
        pin_text = await send("Runtime.evaluate", {"expression": pin_result_script, "returnByValue": True})
        print("Pincode Card Text:", pin_text.get("result", {}).get("value"))

        # Take screenshot of product detail with gallery, variants & pincode
        ss1 = await send("Page.captureScreenshot", {"format": "png"})
        if "data" in ss1:
            out1 = os.path.join(ARTIFACT_DIR, "live_product_variants_gallery_pincode.png")
            with open(out1, "wb") as f:
                f.write(base64.b64decode(ss1["data"]))
            print("[+] Saved screenshot to:", out1)

        # Click the 3rd variant (MOB-PRO-512GB) to verify dynamic price change
        click_variant_script = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.variant-btn'));
            if (btns.length >= 3) {
                btns[2].click();
                return 'CLICKED_512GB_VARIANT';
            }
            return 'NO_3RD_VARIANT';
        })()
        """
        var_click_res = await send("Runtime.evaluate", {"expression": click_variant_script, "returnByValue": True})
        print("Variant Click:", var_click_res.get("result", {}).get("value"))
        await asyncio.sleep(1.0)

        price_after = await send("Runtime.evaluate", {"expression": "document.querySelector('.current-price')?.innerText.trim()", "returnByValue": True})
        print("Price after selecting 512GB variant:", price_after.get("result", {}).get("value"))

        # Take screenshot of updated price
        ss2 = await send("Page.captureScreenshot", {"format": "png"})
        if "data" in ss2:
            out2 = os.path.join(ARTIFACT_DIR, "live_variant_price_updated.png")
            with open(out2, "wb") as f:
                f.write(base64.b64decode(ss2["data"]))
            print("[+] Saved screenshot to:", out2)

if __name__ == '__main__':
    asyncio.run(main())
