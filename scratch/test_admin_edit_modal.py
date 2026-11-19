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
        
        # Step 3: Find and click the Edit button on the first product card
        print("Clicking Edit button...")
        click_cmd = {
            "id": 3,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const editBtns = Array.from(document.querySelectorAll('button')).filter(b => b.textContent.trim().includes('Edit'));
                    if (editBtns.length > 0) {
                        const btn = editBtns[0];
                        btn.click();
                        return 'Clicked Edit button on ' + (btn.closest('.admin-mobile-card')?.innerText?.slice(0, 50) || 'card');
                    }
                    return 'No edit button found. Body text: ' + document.body.innerText.slice(0, 120);
                })()
                """
            }
        }
        await ws.send(json.dumps(click_cmd))
        res = json.loads(await ws.recv())
        print("Click result:", res.get("result", {}).get("result", {}).get("value"))
        
        await asyncio.sleep(1)
        
        # Step 4: Check if modal is visible and get its geometry
        check_cmd = {
            "id": 4,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const backdrop = document.querySelector('.modal-backdrop');
                    const content = document.querySelector('.modal-content');
                    if (!backdrop || !content) {
                        return { open: false };
                    }
                    const bRect = backdrop.getBoundingClientRect();
                    const cRect = content.getBoundingClientRect();
                    return {
                        open: true,
                        title: content.querySelector('h2')?.innerText,
                        backdropRect: { top: bRect.top, bottom: bRect.bottom, width: bRect.width, height: bRect.height },
                        contentRect: { top: cRect.top, bottom: cRect.bottom, width: cRect.width, height: cRect.height },
                        productNameInput: content.querySelector('input')?.value
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(check_cmd))
        modal_info = json.loads(await ws.recv())
        print("Modal Status:", json.dumps(modal_info.get("result", {}).get("result", {}).get("value"), indent=2))

asyncio.run(run())
