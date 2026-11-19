import asyncio
import json
import urllib.request
import websockets
import subprocess
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')
ADB = r"C:\platform-tools\adb.exe"

def take_screenshot(name):
    out = os.path.join("scratch", name)
    subprocess.run([ADB, "shell", "screencap -p /sdcard/scr.png"], check=True)
    subprocess.run([ADB, "pull", "/sdcard/scr.png", out], check=True)
    subprocess.run([ADB, "shell", "rm /sdcard/scr.png"], check=True)
    print(f"Captured: {out} ({os.path.getsize(out)} bytes)")
    return out

async def run():
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read().decode())
    ws_url = tabs[0]["webSocketDebuggerUrl"]
    async with websockets.connect(ws_url) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            cur = msg_id
            await ws.send(json.dumps({"id": cur, "method": method, "params": params or {}}))
            while True:
                r = json.loads(await ws.recv())
                if r.get("id") == cur:
                    return r.get("result", {})

        print("1. Reloading page...")
        await send("Page.reload", {"ignoreCache": True})
        await asyncio.sleep(2.5)

        print("2. Opening bell dropdown...")
        await send("Runtime.evaluate", {"expression": "document.querySelector('.notif-bell-btn').click()"})
        await asyncio.sleep(1.0)

        # Inspect panel titles
        list_js = """(() => {
            const items = document.querySelectorAll('.notif-item');
            return Array.from(items).map(i => i.querySelector('.notif-title').textContent.trim());
        })()"""
        l_res = await send("Runtime.evaluate", {"expression": list_js, "returnByValue": True})
        print("Notif titles in panel:", json.dumps(l_res.get("result", {}).get("value"), indent=2, ensure_ascii=False))

        # 3. Click the CART notification
        print("3. Clicking CART notification...")
        click_cart_js = """(() => {
            const items = document.querySelectorAll('.notif-item');
            const cartItem = Array.from(items).find(i => i.textContent.includes('Cart'));
            if (cartItem) {
                cartItem.click();
                return { clicked: true, title: cartItem.querySelector('.notif-title').textContent.trim() };
            }
            return { error: 'cart not found' };
        })()"""
        c_res = await send("Runtime.evaluate", {"expression": click_cart_js, "returnByValue": True})
        print("Cart clicked:", json.dumps(c_res.get("result", {}).get("value"), indent=2, ensure_ascii=False))
        await asyncio.sleep(1.5)
        take_screenshot("app_notif_cart_modal.png")

        # 4. Close and click WISHLIST notification
        print("4. Closing and clicking WISHLIST notification...")
        await send("Runtime.evaluate", {"expression": "document.querySelector('.modal-close-btn').click()"})
        await asyncio.sleep(1.0)
        await send("Runtime.evaluate", {"expression": "document.querySelector('.notif-bell-btn').click()"})
        await asyncio.sleep(1.0)

        click_wish_js = """(() => {
            const items = document.querySelectorAll('.notif-item');
            const wishItem = Array.from(items).find(i => i.textContent.includes('Wishlist'));
            if (wishItem) {
                wishItem.click();
                return { clicked: true, title: wishItem.querySelector('.notif-title').textContent.trim() };
            }
            return { error: 'wishlist not found' };
        })()"""
        w_res = await send("Runtime.evaluate", {"expression": click_wish_js, "returnByValue": True})
        print("Wishlist clicked:", json.dumps(w_res.get("result", {}).get("value"), indent=2, ensure_ascii=False))
        await asyncio.sleep(1.5)
        take_screenshot("app_notif_wishlist_modal.png")

if __name__ == "__main__":
    asyncio.run(run())
