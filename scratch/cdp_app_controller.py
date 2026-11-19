import asyncio
import json
import urllib.request
import websockets
import subprocess
import time

def get_ws_url():
    with urllib.request.urlopen("http://localhost:9223/json") as resp:
        targets = json.loads(resp.read().decode('utf-8'))
        for t in targets:
            if 'localhost:5000' in t.get('url', '') or '127.0.0.1:5000' in t.get('url', ''):
                return t['webSocketDebuggerUrl']
        return targets[0]['webSocketDebuggerUrl']

async def evaluate(ws, expr):
    msg = {"id": 1, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await ws.recv()
        data = json.loads(res)
        if data.get("id") == 1:
            return data.get("result", {}).get("result", {}).get("value")

async def reload_page(ws):
    msg = {"id": 3, "method": "Page.reload", "params": {"ignoreCache": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await ws.recv()
        data = json.loads(res)
        if data.get("id") == 3:
            return data

async def main():
    ws_url = get_ws_url()
    print(f"Connecting to App WebView: {ws_url}")
    async with websockets.connect(ws_url) as ws:
        print("Connected!")
        await reload_page(ws)
        await asyncio.sleep(2)
        
        curr_url = await evaluate(ws, "window.location.href")
        title = await evaluate(ws, "document.title")
        print(f"Current URL: {curr_url}")
        print(f"Page Title: {title}")
        
        user_raw = await evaluate(ws, "localStorage.getItem('user')")
        print(f"User in localStorage: {user_raw}")

if __name__ == "__main__":
    asyncio.run(main())
