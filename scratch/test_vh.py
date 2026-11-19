import asyncio
import json
import websockets
import urllib.request

async def run():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url) as ws:
        cmd = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const backdrop = document.querySelector('.modal-backdrop');
                    const content = document.querySelector('.modal-content');
                    const bRect = backdrop ? backdrop.getBoundingClientRect() : null;
                    const cRect = content ? content.getBoundingClientRect() : null;
                    return {
                        backdropRect: bRect ? { top: bRect.top, left: bRect.left, width: bRect.width, height: bRect.height } : null,
                        contentRect: cRect ? { top: cRect.top, left: cRect.left, width: cRect.width, height: cRect.height } : null
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(cmd))
        print("Explicit Rects:", json.dumps(json.loads(await ws.recv()), indent=2))

asyncio.run(run())
