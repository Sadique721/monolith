import asyncio
import json
import websockets
import urllib.request

async def run():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url) as ws:
        click_cmd = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const btn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Request Return'));
                    if (btn) {
                        btn.click();
                        return 'Clicked Request Return button';
                    }
                    return 'Not found';
                })()
                """
            }
        }
        await ws.send(json.dumps(click_cmd))
        print("Click result:", json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value"))
        await asyncio.sleep(1)
        
        inspect_cmd = {
            "id": 2,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const backdrop = document.querySelector('.modal-backdrop');
                    const content = document.querySelector('.modal-content');
                    if (!backdrop || !content) return { open: false };
                    const bRect = backdrop.getBoundingClientRect();
                    const cRect = content.getBoundingClientRect();
                    return {
                        open: true,
                        title: content.querySelector('h2')?.innerText,
                        backdropRect: { top: bRect.top, bottom: bRect.bottom, width: bRect.width, height: bRect.height },
                        contentRect: { top: cRect.top, bottom: cRect.bottom, width: cRect.width, height: cRect.height },
                        backdropZ: window.getComputedStyle(backdrop).zIndex,
                        contentDisplay: window.getComputedStyle(content).display,
                        contentHeight: window.getComputedStyle(content).height,
                        contentMaxHeight: window.getComputedStyle(content).maxHeight
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(inspect_cmd))
        print("Return modal inspect:", json.dumps(json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value"), indent=2))

asyncio.run(run())
