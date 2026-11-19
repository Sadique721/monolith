import asyncio
import json
import websockets
import urllib.request

async def run():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url) as ws:
        click_sub = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const submitBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Submit Return Request'));
                    if (submitBtn) {
                        submitBtn.click();
                        return 'Clicked Submit Return Request';
                    }
                    return 'Submit button not found';
                })()
                """
            }
        }
        await ws.send(json.dumps(click_sub))
        print("Submit click:", json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value"))
        await asyncio.sleep(2)
        
        # Check toast or error message or if modal closed
        check_toast = {
            "id": 2,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    return {
                        toast: document.querySelector('.toast, .toast-container')?.innerText,
                        modalStillOpen: !!document.querySelector('.modal-backdrop'),
                        bodySnippet: document.body.innerText.slice(0, 150)
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(check_cmd if 'check_cmd' in locals() else check_toast))
        print("After submit:", json.dumps(json.loads(await ws.recv()).get("result", {}).get("result", {}).get("value"), indent=2))

asyncio.run(run())
