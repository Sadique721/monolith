import asyncio
import json
import urllib.request
import websockets

async def check():
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    tab = next(t for t in tabs if t["id"] == "8467")
    print("Tab:", tab["id"], tab["url"])
    async with websockets.connect(tab["webSocketDebuggerUrl"]) as ws:
        msg = {"id": 1, "method": "Runtime.evaluate", "params": {"expression": "window.location.href"}}
        await ws.send(json.dumps(msg))
        res = json.loads(await ws.recv())
        print("Current evaluated location:", res["result"]["result"].get("value"))

if __name__ == "__main__":
    asyncio.run(check())
