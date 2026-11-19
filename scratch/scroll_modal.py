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
                    const content = document.querySelector('.modal-content');
                    if (content) {
                        content.scrollTop = 0;
                        return 'Scrolled to top. scrollTop=' + content.scrollTop;
                    }
                    return 'No content';
                })()
                """
            }
        }
        await ws.send(json.dumps(cmd))
        print(await ws.recv())

asyncio.run(run())
