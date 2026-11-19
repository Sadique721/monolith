import asyncio
import json
import urllib.request
import websockets

async def check():
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    for t in tabs:
        if t.get("type") != "page":
            continue
        ws = t.get("webSocketDebuggerUrl")
        if not ws:
            continue
        try:
            async with websockets.connect(ws, close_timeout=1) as conn:
                await conn.send(json.dumps({"id": 1, "method": "Runtime.evaluate", "params": {"expression": "JSON.stringify({url: window.location.href, vis: document.visibilityState, title: document.title})"}}))
                res = json.loads(await asyncio.wait_for(conn.recv(), timeout=1))
                val = json.loads(res.get("result", {}).get("result", {}).get("value", "{}"))
                print(f"Tab {t['id']}: vis={val.get('vis')} | url={val.get('url')}")
        except Exception as e:
            pass

if __name__ == "__main__":
    asyncio.run(check())
