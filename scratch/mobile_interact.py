import asyncio
import json
import websockets
import urllib.request

async def run():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    print(f"Connecting to {ws_url}")
    
    async with websockets.connect(ws_url) as ws:
        # Navigate to Admin products search=512
        cmd = {
            "id": 1,
            "method": "Page.navigate",
            "params": {"url": "http://127.0.0.1:5000/admin?tab=products&search=512"}
        }
        await ws.send(json.dumps(cmd))
        await asyncio.sleep(2)
        
        # Wait 3 seconds for Angular to load admin products
        await asyncio.sleep(3)
        
        # Click on the Edit button for the searched product
        eval_cmd = {
            "id": 3,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const btns = Array.from(document.querySelectorAll('button'));
                    const editBtn = btns.find(b => b.textContent.trim().includes('Edit'));
                    if (editBtn) {
                        editBtn.click();
                        return 'SUCCESS: Clicked Edit button on ' + editBtn.closest('.product-card, tr, div')?.innerText?.slice(0, 50);
                    }
                    return 'Edit button not found yet. Visible text: ' + document.body.innerText.slice(0, 150);
                })()
                """
            }
        }
        await ws.send(json.dumps(eval_cmd))
        res = await ws.recv()
        print("Click result:", res)
        await asyncio.sleep(1)

asyncio.run(run())
