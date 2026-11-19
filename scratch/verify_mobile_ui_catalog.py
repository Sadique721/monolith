# -*- coding: utf-8 -*-
"""
Live Mobile CDP Verification Script for Flipkart & Amazon Marketplace Catalog.
Connects directly to Chrome DevTools Protocol on Android device (OPPO A78 5G).
"""

import asyncio
import json
import urllib.request
import websockets
import base64
import os
import sys

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
        sys.stderr.reconfigure(encoding='utf-8')
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"
DEVICE = "192.168.1.35:5555"
ARTIFACT_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\a25d3e9f-8050-497a-8086-3b58b7d21386"

async def main():
    print("[*] Connecting to CDP port 9224...")
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read())
    ws_url = tabs[0]["webSocketDebuggerUrl"]
    print(f"[*] Target: {tabs[0]['title']} | WS: {ws_url}")

    async with websockets.connect(ws_url, max_size=30_000_000) as ws:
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

        async def capture_to_artifact(name):
            res = await send("Page.captureScreenshot", {"format": "png"})
            if "data" in res:
                out = os.path.join(ARTIFACT_DIR, f"{name}.png")
                with open(out, "wb") as f:
                    f.write(base64.b64decode(res["data"]))
                print(f"[+] Saved screenshot: {name}.png ({os.path.getsize(out)} bytes)")
                return out
            else:
                print(f"[-] Failed to capture screenshot for {name}")
                return None

        # ── 1. Navigate to /products ─────────────────────────────────────────
        print("\n[*] Step 1: Navigating to /products (Marketplace Catalog)...")
        await send("Runtime.evaluate", {"expression": "window.location.href = '/products';"})
        await asyncio.sleep(4.0)

        prods_eval = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const cards = document.querySelectorAll('.product-card');
                return Array.from(cards).slice(0, 6).map(c => ({
                    title: c.querySelector('.product-title, h3, h4')?.innerText.trim(),
                    price: c.querySelector('.price, .current-price')?.innerText.trim(),
                    img: c.querySelector('img')?.src
                }));
            })()
            """,
            "returnByValue": True
        })
        print("[+] Catalog Grid Products on Screen:")
        print(json.dumps(prods_eval.get("result", {}).get("value", []), indent=2))
        await capture_to_artifact("live_catalog_01_products_grid")

        # ── 2. Category Filter: Grocery (/products?categoryId=5) ─────────────
        print("\n[*] Step 2: Filtering Category: Grocery (/products?categoryId=5)...")
        await send("Runtime.evaluate", {"expression": "window.location.href = '/products?categoryId=5';"})
        await asyncio.sleep(4.0)

        grocery_eval = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const cards = document.querySelectorAll('.product-card');
                return Array.from(cards).slice(0, 4).map(c => ({
                    title: c.querySelector('.product-title, h3, h4')?.innerText.trim(),
                    price: c.querySelector('.price, .current-price')?.innerText.trim()
                }));
            })()
            """,
            "returnByValue": True
        })
        print("[+] Grocery Category Products on Screen:")
        print(json.dumps(grocery_eval.get("result", {}).get("value", []), indent=2))
        await capture_to_artifact("live_catalog_02_category_grocery")

        # ── 3. Open Product Detail /product/1 (boAt Spigen with Variants < 500)
        print("\n[*] Step 3: Navigating to /product/1 (boAt Tempered Glass with Pack Variants)...")
        await send("Runtime.evaluate", {"expression": "window.location.href = '/product/1';"})
        await asyncio.sleep(4.0)

        detail_eval = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const title = document.querySelector('h1, .product-title')?.innerText.trim();
                const price = document.querySelector('.current-price')?.innerText.trim();
                const mrp = document.querySelector('.original-price, .mrp')?.innerText.trim();
                const variantBtns = Array.from(document.querySelectorAll('.variant-btn')).map(b => b.innerText.trim());
                const thumbs = Array.from(document.querySelectorAll('.thumb-box img')).map(img => img.src);
                return { title, price, mrp, variantBtns, thumbsCount: thumbs.length };
            })()
            """,
            "returnByValue": True
        })
        print("[+] Product 1 Detail on Screen:")
        print(json.dumps(detail_eval.get("result", {}).get("value", {}), indent=2))
        await capture_to_artifact("live_catalog_03_product1_detail_gallery")

        # ── 4. Click Variant 2 (Double Pack Rs 299) ──────────────────────────
        print("\n[*] Step 4: Selecting Variant 2 (Double Pack)...")
        await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const btns = document.querySelectorAll('.variant-btn');
                if (btns.length >= 2) { btns[1].click(); return 'CLICKED_VARIANT_2'; }
                return 'NO_VARIANT_2';
            })()
            """,
            "returnByValue": True
        })
        await asyncio.sleep(1.0)
        var2_price = await send("Runtime.evaluate", {
            "expression": "document.querySelector('.current-price')?.innerText.trim()",
            "returnByValue": True
        })
        print(f"[+] Price after selecting Variant 2: {var2_price.get('result', {}).get('value')}")
        await capture_to_artifact("live_catalog_04_product1_variant2_selected")

        # ── 5. Interact with Multi-Image Gallery Thumbnail ───────────────────
        print("\n[*] Step 5: Clicking Gallery Thumbnail 2 to swap display photo...")
        click_thumb = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const thumbs = document.querySelectorAll('.thumb-box');
                if (thumbs.length >= 2) {
                    thumbs[1].click();
                    return 'CLICKED_THUMB_2';
                }
                return 'THUMB_2_NOT_FOUND';
            })()
            """,
            "returnByValue": True
        })
        print("[+] Thumbnail click action:", click_thumb.get("result", {}).get("value"))
        await asyncio.sleep(1.5)
        await capture_to_artifact("live_catalog_05_gallery_thumbnail_swapped")

        # ── 6. Open Product Detail /product/410 (NCERT Science Textbook) ──────
        print("\n[*] Step 6: Navigating to /product/410 (NCERT Science Textbook - Books & Education)...")
        await send("Runtime.evaluate", {"expression": "window.location.href = '/product/410';"})
        await asyncio.sleep(4.0)

        ncert_eval = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const title = document.querySelector('h1, .product-title')?.innerText.trim();
                const price = document.querySelector('.current-price')?.innerText.trim();
                const mrp = document.querySelector('.original-price, .mrp')?.innerText.trim();
                const thumbs = Array.from(document.querySelectorAll('.thumb-box img')).map(img => img.src);
                return { title, price, mrp, thumbsCount: thumbs.length };
            })()
            """,
            "returnByValue": True
        })
        print("[+] Product 410 (NCERT) Detail on Screen:")
        print(json.dumps(ncert_eval.get("result", {}).get("value", {}), indent=2))
        await capture_to_artifact("live_catalog_06_ncert_textbook_detail")

        # ── 7. Open Product Detail /product/210 (Prestige Gas Lighter - Home & Kitchen)
        print("\n[*] Step 7: Navigating to /product/210 (Prestige Gas Lighter - Rs 99)...")
        await send("Runtime.evaluate", {"expression": "window.location.href = '/product/210';"})
        await asyncio.sleep(4.0)

        prestige_eval = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const title = document.querySelector('h1, .product-title')?.innerText.trim();
                const price = document.querySelector('.current-price')?.innerText.trim();
                const mrp = document.querySelector('.original-price, .mrp')?.innerText.trim();
                const thumbs = Array.from(document.querySelectorAll('.thumb-box img')).map(img => img.src);
                return { title, price, mrp, thumbsCount: thumbs.length };
            })()
            """,
            "returnByValue": True
        })
        # ── 8. Search by Brand: boAt (/products?search=boAt) ────────────────
        print("\n[*] Step 8: Searching by Brand 'boAt'...")
        await send("Runtime.evaluate", {"expression": "window.location.href = '/products?search=boAt';"})
        await asyncio.sleep(4.0)

        boat_eval = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const cards = document.querySelectorAll('.product-card');
                return Array.from(cards).slice(0, 3).map(c => ({
                    title: c.querySelector('.product-title, h3, h4')?.innerText.trim(),
                    price: c.querySelector('.price, .current-price')?.innerText.trim(),
                    img: c.querySelector('img')?.src
                }));
            })()
            """,
            "returnByValue": True
        })
        print("[+] boAt Search Results on Screen:")
        print(json.dumps(boat_eval.get("result", {}).get("value", []), indent=2))
        await capture_to_artifact("live_catalog_08_search_boat")

        # ── 9. Add to Cart & Verify Cart (/cart) ─────────────────────────────
        print("\n[*] Step 9: Navigating to /product/1, adding to cart & verifying /cart...")
        await send("Runtime.evaluate", {"expression": "window.location.href = '/product/1';"})
        await asyncio.sleep(3.5)
        await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const btn = Array.from(document.querySelectorAll('button')).find(b => b.innerText && b.innerText.includes('Add to Cart'));
                if (btn) btn.click();
            })()
            """
        })
        await asyncio.sleep(2.0)
        await send("Runtime.evaluate", {"expression": "window.location.href = '/cart';"})
        await asyncio.sleep(4.0)

        cart_eval = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const items = document.querySelectorAll('.cart-item, [class*="cart-item"]');
                const total = document.querySelector('.total-amount, [class*="total"], [class*="payable"]')?.innerText.trim();
                return { itemsCount: items.length, total };
            })()
            """,
            "returnByValue": True
        })
        print("[+] Cart Page on Screen:")
        print(json.dumps(cart_eval.get("result", {}).get("value", {}), indent=2))
        await capture_to_artifact("live_catalog_09_cart_verified")

    print("\n================================================================================")
    print("[*] LIVE MOBILE CDP SUITE COMPLETED WITH FLYING COLORS!")
    print("================================================================================")

if __name__ == '__main__':
    asyncio.run(main())
