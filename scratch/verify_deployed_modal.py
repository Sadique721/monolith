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
        # Step 1: Reload page with ignoreCache
        print("Reloading page with ignoreCache...")
        await ws.send(json.dumps({"id": 1, "method": "Page.reload", "params": {"ignoreCache": True}}))
        await ws.recv()
        await asyncio.sleep(3)
        
        # Step 2: Navigate to Admin Products
        print("Navigating to /admin?tab=products...")
        await ws.send(json.dumps({"id": 2, "method": "Page.navigate", "params": {"url": "http://127.0.0.1:5000/admin?tab=products"}}))
        await ws.recv()
        await asyncio.sleep(3)
        
        # Step 3: Find and click Edit button
        print("Clicking Edit button on first product...")
        click_cmd = {
            "id": 3,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const editBtns = Array.from(document.querySelectorAll('button')).filter(b => b.textContent.trim().includes('Edit'));
                    if (editBtns.length > 0) {
                        editBtns[0].click();
                        return 'Clicked Edit button';
                    }
                    return 'No edit button found';
                })()
                """
            }
        }
        await ws.send(json.dumps(click_cmd))
        print("Click result:", json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value"))
        
        await asyncio.sleep(1)
        
        # Step 4: Verify modal geometry from build
        check_cmd = {
            "id": 4,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const content = document.querySelector('.modal-content');
                    if (!content) return { open: false };
                    const cRect = content.getBoundingClientRect();
                    return {
                        open: true,
                        top: cRect.top,
                        bottom: cRect.bottom,
                        height: cRect.height,
                        windowHeight: window.innerHeight
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(check_cmd))
        modal_info = json.loads(await ws.recv())
        print("Live Build Modal Status:", json.dumps(modal_info.get("result", {}).get("result", {}).get("value"), indent=2))

asyncio.run(run())
