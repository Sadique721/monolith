import asyncio
import json
import urllib.request
import websockets
import subprocess
import time

def capture_screen(name):
    subprocess.run(["C:\\platform-tools\\adb.exe", "shell", "screencap", "-p", f"/data/local/tmp/{name}"], check=True)
    subprocess.run(["C:\\platform-tools\\adb.exe", "pull", f"/data/local/tmp/{name}", f"scratch/{name}"], check=True)
    print(f"Captured scratch/{name}")

async def run():
    with urllib.request.urlopen("http://localhost:9224/json") as resp:
        tabs = json.loads(resp.read().decode('utf-8'))
        ws_url = tabs[0]['webSocketDebuggerUrl']

    async with websockets.connect(ws_url) as ws:
        # Step 1: Open bell
        print("1. Opening bell dropdown...")
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': '''
        (() => {
            const bell = document.querySelector(".notif-bell-btn");
            if (bell) bell.click();
            return !!bell;
        })()
        ''', 'returnByValue': True}}))
        await ws.recv()
        await asyncio.sleep(0.6)

        # Step 2: Click notif item
        print("2. Clicking notification item...")
        await ws.send(json.dumps({'id': 2, 'method': 'Runtime.evaluate', 'params': {'expression': '''
        (() => {
            const item = document.querySelector(".notif-item");
            if (item) item.click();
            return !!item;
        })()
        ''', 'returnByValue': True}}))
        await ws.recv()
        await asyncio.sleep(0.8)
        capture_screen("modal_compact_top.png")

        # Step 3: Scroll body to bottom
        print("3. Scrolling body to bottom...")
        await ws.send(json.dumps({'id': 3, 'method': 'Runtime.evaluate', 'params': {'expression': '''
        (() => {
            const body = document.querySelector(".modal-card-body");
            if (body) {
                body.scrollTop = body.scrollHeight;
                return {
                    scrollTop: body.scrollTop,
                    scrollHeight: body.scrollHeight,
                    clientHeight: body.clientHeight
                };
            }
            return null;
        })()
        ''', 'returnByValue': True}}))
        res_scroll = json.loads(await ws.recv())
        print("Scroll info:", res_scroll["result"]["result"].get("value"))
        await asyncio.sleep(0.8)
        capture_screen("modal_compact_bottom.png")

        # Step 4: Click close button
        print("4. Clicking close button...")
        await ws.send(json.dumps({'id': 4, 'method': 'Runtime.evaluate', 'params': {'expression': '''
        (() => {
            const btn = document.querySelector(".btn-modal-close");
            if (btn) btn.click();
            return !!btn;
        })()
        ''', 'returnByValue': True}}))
        await ws.recv()
        await asyncio.sleep(0.8)
        capture_screen("modal_compact_after_close.png")

if __name__ == "__main__":
    asyncio.run(run())
