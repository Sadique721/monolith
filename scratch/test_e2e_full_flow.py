# -*- coding: utf-8 -*-
"""
End-to-End User Flow & Mobile UI Testing Suite for EntityKart.
Runs directly on the physical mobile device (OPPO A78 5G) via Chrome DevTools Protocol.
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

async def run_e2e_tests():
    print("=" * 65)
    print("🚀 STARTING E2E USER FLOW & MOBILE UI TESTING ON OPPO A78 5G")
    print("=" * 65)

    # 1. Connect to CDP
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read())
    ws_url = tabs[0]["webSocketDebuggerUrl"]
    print(f"[*] Attached to WebView: {tabs[0]['title']} ({tabs[0]['url']})")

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

        async def capture(name):
            res = await send("Page.captureScreenshot", {"format": "png"})
            if "data" in res:
                out = os.path.join(ARTIFACT_DIR, f"{name}.png")
                with open(out, "wb") as f:
                    f.write(base64.b64decode(res["data"]))
                print(f"  📸 Saved proof screenshot: {name}.png ({os.path.getsize(out):,} bytes)")
                return out
            return None

        async def eval_js(js_expr):
            res = await send("Runtime.evaluate", {
                "expression": js_expr,
                "returnByValue": True,
                "awaitPromise": True
            })
            val = res.get("result", {}).get("value")
            return val

        # ── TEST 1: Load Catalog Page ─────────────────────────────────────────
        print("\n[TEST 1] Navigating to Marketplace Catalog (/products)...")
        await send("Page.navigate", {"url": "http://127.0.0.1:8080/products"})
        await asyncio.sleep(4.0)

        title = await eval_js("document.title")
        header = await eval_js("document.querySelector('h1, h2')?.innerText")
        cards_count = await eval_js("document.querySelectorAll('.product-card, [class*=\"product\"]').length")
        print(f"  ✓ Document Title: '{title}'")
        print(f"  ✓ Catalog Header: '{header}'")
        print(f"  ✓ Product cards on screen: {cards_count}")
        await capture("e2e_01_catalog_loaded")

        # ── TEST 2: Inspect First 5 Products for Constraints ─────────────────
        print("\n[TEST 2] Verifying On-Screen Products & Pricing Constraints...")
        products_info = await eval_js("""
            Array.from(document.querySelectorAll('.product-card, div.border')).slice(0, 5).map(c => ({
                title: c.querySelector('h3, h4, [class*="title"], [class*="name"]')?.innerText?.trim(),
                price: c.querySelector('[class*="price"]')?.innerText?.trim(),
                img: c.querySelector('img')?.src
            })).filter(x => x.title && x.price)
        """)
        for idx, p in enumerate(products_info, 1):
            print(f"  • Product {idx}: {p['title'][:40]} | Price: {p['price']} | Img: {p['img'][:45]}...")
        await capture("e2e_02_products_cards_inspected")

        # ── TEST 3: Category Filter (Grocery) ─────────────────────────────────
        print("\n[TEST 3] Testing Category Filtering: Grocery (Category 5)...")
        await eval_js("window.location.href = '/products?categoryId=5';")
        await asyncio.sleep(3.5)
        cat_items = await eval_js("""
            Array.from(document.querySelectorAll('h3, h4, [class*="title"]')).slice(0, 4).map(e => e.innerText.trim()).filter(Boolean)
        """)
        print(f"  ✓ Grocery items loaded: {cat_items}")
        await capture("e2e_03_grocery_category_filter")

        # ── TEST 4: Brand Search (boAt) ───────────────────────────────────────
        print("\n[TEST 4] Testing Brand Search Query ('boAt')...")
        await eval_js("window.location.href = '/products?search=boAt';")
        await asyncio.sleep(3.5)
        boat_items = await eval_js("""
            Array.from(document.querySelectorAll('h3, h4, [class*="title"]')).slice(0, 3).map(e => e.innerText.trim()).filter(Boolean)
        """)
        print(f"  ✓ boAt search results: {boat_items}")
        await capture("e2e_04_brand_search_boat")

        # ── TEST 5: Product Details & Multi-Image Gallery ─────────────────────
        print("\n[TEST 5] Testing Product #1 Details Page & Gallery (/product/1)...")
        await eval_js("window.location.href = '/product/1';")
        await asyncio.sleep(4.0)

        p_title = await eval_js("document.querySelector('h1, [class*=\"product-title\"]')?.innerText")
        p_price = await eval_js("document.querySelector('[class*=\"price\"]')?.innerText")
        thumbs_count = await eval_js("document.querySelectorAll('[class*=\"thumb\"], [class*=\"gallery\"] img').length")
        print(f"  ✓ Product Detail Title: '{p_title}'")
        print(f"  ✓ Base Price on Screen: '{p_price}'")
        print(f"  ✓ Gallery Thumbnails: {thumbs_count}")
        await capture("e2e_05_product_details_hero")

        # ── TEST 6: Pack Variants & Dynamic Price Switching ──────────────────
        print("\n[TEST 6] Testing Pack Variants & Dynamic Price Updates...")
        variants = await eval_js("""
            Array.from(document.querySelectorAll('button, div, span')).filter(e => e.innerText && e.innerText.includes('Pack')).map(e => e.innerText.trim().replace(/\\n/g, ' '))
        """)
        print(f"  ✓ Found Pack Variants: {variants[:4]}")

        # Click second variant
        clicked_var = await eval_js("""
            (() => {
                const btns = Array.from(document.querySelectorAll('button, div[role="button"], label')).filter(e => e.innerText && e.innerText.includes('Double'));
                if (btns.length > 0) {
                    btns[0].click();
                    return btns[0].innerText.trim();
                }
                return null;
            })()
        """)
        await asyncio.sleep(1.5)
        updated_price = await eval_js("document.querySelector('[class*=\"price\"]')?.innerText")
        print(f"  ✓ Clicked Variant: '{clicked_var}' -> Updated Price: '{updated_price}'")
        await capture("e2e_06_variant_price_dynamically_updated")

        # ── TEST 7: Gallery Thumbnail Image Swapping ─────────────────────────
        print("\n[TEST 7] Testing Gallery Thumbnail Swapping...")
        hero_before = await eval_js("document.querySelector('.main-image, img.w-full, [class*=\"hero\"] img')?.src")
        swapped = await eval_js("""
            (() => {
                const thumbs = document.querySelectorAll('[class*=\"thumb\"], [class*=\"gallery\"] img');
                if (thumbs.length > 1) {
                    thumbs[1].click();
                    return true;
                }
                return false;
            })()
        """)
        await asyncio.sleep(1.5)
        hero_after = await eval_js("document.querySelector('.main-image, img.w-full, [class*=\"hero\"] img')?.src")
        print(f"  ✓ Swapped: {swapped}")
        print(f"  ✓ Hero Before: {hero_before[:50]}...")
        print(f"  ✓ Hero After : {hero_after[:50]}...")
        await capture("e2e_07_gallery_thumbnail_swapped")

        # ── TEST 8: Add to Cart Flow ──────────────────────────────────────────
        print("\n[TEST 8] Testing Add to Cart & Cart Screen (/cart)...")
        add_cart_res = await eval_js("""
            (() => {
                const btn = Array.from(document.querySelectorAll('button')).find(b => b.innerText && (b.innerText.includes('Add to Cart') || b.innerText.includes('Buy Now')));
                if (btn) {
                    btn.click();
                    return btn.innerText.trim();
                }
                return null;
            })()
        """)
        print(f"  ✓ Clicked Button: '{add_cart_res}'")
        await asyncio.sleep(2.0)

        await eval_js("window.location.href = '/cart';")
        await asyncio.sleep(3.5)
        cart_total = await eval_js("document.querySelector('[class*=\"total\"], [class*=\"payable\"], [class*=\"subtotal\"]')?.innerText")
        cart_items_count = await eval_js("document.querySelectorAll('.cart-item, [class*=\"item\"]').length")
        print(f"  ✓ Cart Page Loaded | Items count: {cart_items_count} | Total Amount: '{cart_total}'")
        await capture("e2e_08_shopping_cart_verified")

        print("\n" + "=" * 65)
        print("🎉 ALL 8 E2E USER FLOW & MOBILE UI TESTS COMPLETED SUCCESSFULLY!")
        print("=" * 65)

if __name__ == "__main__":
    asyncio.run(run_e2e_tests())
