import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import sys

sys.stdout.reconfigure(encoding='utf-8')
ADB = r"C:\platform-tools\adb.exe"

# Wake up screen and launch app
subprocess.run([ADB, "shell", "input keyevent KEYCODE_WAKEUP"])
subprocess.run([ADB, "shell", "am", "start", "-n", "com.entitykart.app.debug/com.example.entitykart.MainActivity"])
time.sleep(1)

async def test():
    req = urllib.request.urlopen("http://127.0.0.1:9223/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    ws_url = tabs[0]["webSocketDebuggerUrl"]
    print("Connecting to WebView tab:", tabs[0]["title"], "url:", tabs[0]["url"])

    async with websockets.connect(ws_url) as ws:
        msg_id = 0
        async def call(expr, await_promise=False):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({
                "id": msg_id,
                "method": "Runtime.evaluate",
                "params": {"expression": expr, "returnByValue": True, "awaitPromise": await_promise}
            }))
            while True:
                res = json.loads(await ws.recv())
                if res.get("id") == msg_id:
                    return res.get("result", {}).get("result", {}).get("value")

        # Reload the page to ensure freshest Angular bundle is active
        print("Reloading page with new bundle...")
        await call("window.location.reload()")
        await asyncio.sleep(4)

        # Re-check page state
        cur_url = await call("window.location.href")
        print("Current URL:", cur_url)

        # Check badge
        badge = await call("document.querySelector('.notif-badge')?.innerText || 'NO_BADGE'")
        print("Initial Bell Badge:", badge)

        # Check if bell button exists
        bell_exists = await call("!!document.querySelector('.notif-bell-btn')")
        print("Bell button exists:", bell_exists)

        # Click bell
        print("Clicking notification bell...")
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(1)

        # Check dropdown items
        notif_items = await call("""
        Array.from(document.querySelectorAll('.notif-item')).map(el => ({
            title: el.querySelector('.notif-item-title')?.innerText?.trim() || el.innerText.split('\\n')[0],
            time: el.querySelector('.notif-item-time')?.innerText?.trim() || '',
            text: el.innerText.trim().substring(0, 80)
        }))
        """)
        print("Notifications in bell dropdown:", len(notif_items) if notif_items else 0)
        if notif_items:
            for i, n in enumerate(notif_items[:6]):
                print(f"  [{i+1}] {n['title']} | {n['time']}")

asyncio.run(test())
