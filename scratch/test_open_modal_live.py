import asyncio
import json
import urllib.request
import websockets
import subprocess

def get_ws_url():
    with urllib.request.urlopen("http://localhost:9223/json") as resp:
        return json.loads(resp.read().decode('utf-8'))[0]['webSocketDebuggerUrl']

async def main():
    ws_url = get_ws_url()
    async with websockets.connect(ws_url) as ws:
        # First ensure we are on checkout
        msg_nav = {"id": 1, "method": "Runtime.evaluate", "params": {"expression": """
        (() => {
            // First log in if needed or set token
            return window.location.href;
        })()
        """, "returnByValue": True}}
        await ws.send(json.dumps(msg_nav))
        res = json.loads(await ws.recv())
        print("URL:", res["result"]["result"].get("value"))

if __name__ == "__main__":
    asyncio.run(main())
