import asyncio
import json
import urllib.request
import websockets

async def inspect_all():
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    print(f"Total tabs: {len(tabs)}")
    for t in tabs:
        ws_url = t.get("webSocketDebuggerUrl")
        if not ws_url:
            print(f"Tab {t.get('id')} has no ws_url")
            continue
        try:
            async with websockets.connect(ws_url, close_timeout=2) as ws:
                await ws.send(json.dumps({"id": 1, "method": "Runtime.evaluate", "params": {"expression": "JSON.stringify({url: window.location.href, visibility: document.visibilityState, title: document.title})"}}))
                res = json.loads(await asyncio.wait_for(ws.recv(), timeout=2))
                val = json.loads(res.get("result", {}).get("result", {}).get("value", "{}"))
                print(f"Tab {t['id']} ({t.get('type')}) -> {val.get('url')} | visibility: {val.get('visibility')}")
        except Exception as e:
            print(f"Tab {t['id']} error: {e}")

if __name__ == "__main__":
    asyncio.run(inspect_all())
