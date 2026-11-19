import asyncio
import json
import urllib.request
import websockets
import sys

def get_ws_url():
    req = urllib.request.urlopen("http://127.0.0.1:9223/json")
    targets = json.loads(req.read().decode('utf-8'))
    print("Found targets:", len(targets), file=sys.stderr)
    for t in targets:
        print(" Target:", t.get('title'), t.get('url'), file=sys.stderr)
        return t['webSocketDebuggerUrl']

async def evaluate(ws, expr):
    msg_id = 100
    msg = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await asyncio.wait_for(ws.recv(), timeout=5.0)
        data = json.loads(res)
        if data.get("id") == msg_id:
            return data.get("result", {}).get("result", {}).get("value")

async def main():
    ws_url = get_ws_url()
    print(f"Connecting to {ws_url}...", flush=True)
    async with websockets.connect(ws_url) as ws:
        print("Connected!", flush=True)
        url = await evaluate(ws, "window.location.href")
        print(f"Current URL in Android App: {url}", flush=True)
        
        # Navigate to profile to see updated avatar
        nav_res = await evaluate(ws, "window.location.href = '/profile'")
        print(f"Navigated to /profile", flush=True)

if __name__ == "__main__":
    asyncio.run(main())
