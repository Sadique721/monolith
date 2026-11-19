import asyncio
import json
import urllib.request
import websockets
import subprocess
import time

def capture_screen(name):
    subprocess.run(["C:\\platform-tools\\adb.exe", "shell", "screencap", "-p", f"/sdcard/{name}"], check=True)
    subprocess.run(["C:\\platform-tools\\adb.exe", "pull", f"/sdcard/{name}", f"scratch/{name}"], check=True)
    print(f"Captured scratch/{name}")

async def run():
    with urllib.request.urlopen("http://localhost:9224/json") as resp:
        tabs = json.loads(resp.read().decode('utf-8'))
        ws_url = tabs[0]['webSocketDebuggerUrl']

    async with websockets.connect(ws_url) as ws:
        # Reload page
        print("Reloading page...")
        await ws.send(json.dumps({'id': 1, 'method': 'Page.reload', 'params': {'ignoreCache': True}}))
        await ws.recv()
        await asyncio.sleep(2.5)

        # Click bell
        print("Clicking bell...")
        await ws.send(json.dumps({'id': 2, 'method': 'Runtime.evaluate', 'params': {'expression': '''
        (() => {
            const bell = document.querySelector(".notif-bell-btn");
            if (bell) bell.click();
            return !!bell;
        })()
        ''', 'returnByValue': True}}))
        res_bell = json.loads(await ws.recv())
        print("Bell clicked:", res_bell["result"]["result"].get("value"))
        await asyncio.sleep(0.8)

        # Click notif item
        print("Clicking notif item...")
        await ws.send(json.dumps({'id': 3, 'method': 'Runtime.evaluate', 'params': {'expression': '''
        (() => {
            const item = document.querySelector(".notif-item");
            if (item) item.click();
            return !!item;
        })()
        ''', 'returnByValue': True}}))
        res_item = json.loads(await ws.recv())
        print("Item clicked:", res_item["result"]["result"].get("value"))
        await asyncio.sleep(1)

        # Check geometry
        await ws.send(json.dumps({'id': 4, 'method': 'Runtime.evaluate', 'params': {'expression': '''
        (() => {
            const card = document.querySelector(".notif-modal-card");
            if (!card) return null;
            const r = card.getBoundingClientRect();
            return { top: r.top, bottom: r.bottom, height: r.height, windowH: window.innerHeight };
        })()
        ''', 'returnByValue': True}}))
        res_geo = json.loads(await ws.recv())
        print("Geometry:", res_geo["result"]["result"].get("value"))

        capture_screen("modal_compact_top_bottom.png")

if __name__ == "__main__":
    asyncio.run(run())
