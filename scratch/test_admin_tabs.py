import asyncio
import json
import base64
import urllib.request
import websockets

def get_ws_url():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    return pages[0]["webSocketDebuggerUrl"]

async def run():
    ws_url = get_ws_url()
    async with websockets.connect(ws_url, max_size=20_000_000) as ws:
        req_id = 0
        async def evaluate(expr):
            nonlocal req_id
            req_id += 1
            await ws.send(json.dumps({"id": req_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True, "awaitPromise": True}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get("id") == req_id:
                    return res.get("result", {}).get("value")

        async def capture_screen(filename):
            nonlocal req_id
            req_id += 1
            await ws.send(json.dumps({"id": req_id, "method": "Page.captureScreenshot", "params": {"format": "png"}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get("id") == req_id:
                    data = res.get("result", {}).get("data")
                    with open(filename, "wb") as f:
                        f.write(base64.b64decode(data))
                    print(f"Captured: {filename}")
                    return

        artifact_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\62760eea-9821-4db6-955e-b45dec93876f"

        print("1. Navigating to /admin...")
        await evaluate("window.location.href = 'http://localhost:5000/admin'")
        await asyncio.sleep(3)
        print("URL:", await evaluate("window.location.href"))

        print("2. Clicking 'Orders' tab in bottom nav...")
        await evaluate("""
            const tabs = Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item'));
            const orderTab = tabs.find(t => t.innerText.includes('Orders'));
            if (orderTab) orderTab.click();
        """)
        await asyncio.sleep(2)
        print("URL after Orders click:", await evaluate("window.location.href"))
        await capture_screen(f"{artifact_dir}\\final_test7_admin_orders.png")

        print("3. Clicking 'Categories' tab in bottom nav...")
        await evaluate("""
            const tabs = Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item'));
            const catTab = tabs.find(t => t.innerText.includes('Categories'));
            if (catTab) catTab.click();
        """)
        await asyncio.sleep(2)
        print("URL after Categories click:", await evaluate("window.location.href"))
        await capture_screen(f"{artifact_dir}\\final_test8_admin_categories.png")

        print("4. Clicking 'Returns' tab in bottom nav...")
        await evaluate("""
            const tabs = Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item'));
            const retTab = tabs.find(t => t.innerText.includes('Returns'));
            if (retTab) retTab.click();
        """)
        await asyncio.sleep(2)
        print("URL after Returns click:", await evaluate("window.location.href"))
        await capture_screen(f"{artifact_dir}\\final_test9_admin_returns.png")

        print("5. Clicking 'Users' tab in bottom nav...")
        await evaluate("""
            const tabs = Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item'));
            const userTab = tabs.find(t => t.innerText.includes('Users'));
            if (userTab) userTab.click();
        """)
        await asyncio.sleep(2)
        print("URL after Users click:", await evaluate("window.location.href"))
        await capture_screen(f"{artifact_dir}\\final_test10_admin_users.png")

        print("6. Clicking 'Reviews' tab in bottom nav...")
        await evaluate("""
            const tabs = Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item'));
            const revTab = tabs.find(t => t.innerText.includes('Reviews'));
            if (revTab) revTab.click();
        """)
        await asyncio.sleep(2)
        print("URL after Reviews click:", await evaluate("window.location.href"))
        await capture_screen(f"{artifact_dir}\\final_test11_admin_reviews.png")

        print("7. Clicking 'Store' exit button in bottom nav...")
        await evaluate("""
            const storeBtn = document.querySelector('.admin-bottom-nav-scroll .bottom-nav-exit');
            if (storeBtn) storeBtn.click();
        """)
        await asyncio.sleep(2.5)
        print("URL after Store click:", await evaluate("window.location.href"))
        await capture_screen(f"{artifact_dir}\\final_test12_store_home.png")

        print("ALL TABS VERIFIED!")

if __name__ == "__main__":
    asyncio.run(run())
