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
        # Step 1: Click "Reset Filters"
        cmd = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const btn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Reset Filters'));
                    if (btn) {
                        btn.click();
                        return 'Reset Filters clicked';
                    }
                    return 'Reset button not found';
                })()
                """
            }
        }
        await ws.send(json.dumps(cmd))
        print("Reset res:", await ws.recv())
        
        await asyncio.sleep(2)
        
        # Step 2: Click first "Edit" button
        cmd2 = {
            "id": 2,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const btns = Array.from(document.querySelectorAll('button'));
                    const editBtn = btns.find(b => b.textContent.includes('Edit'));
                    if (editBtn) {
                        editBtn.click();
                        return 'SUCCESS: Clicked Edit button on ' + editBtn.closest('.admin-mobile-card, tr')?.innerText?.slice(0, 50);
                    }
                    return 'Edit button not found';
                })()
                """
            }
        }
        await ws.send(json.dumps(cmd2))
        print("Edit click res:", await ws.recv())
        await asyncio.sleep(1)

asyncio.run(run())
