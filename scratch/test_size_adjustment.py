import asyncio
import json
import websockets
import urllib.request

async def run():
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url) as ws:
        style_cmd = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const backdrop = document.querySelector('.modal-backdrop');
                    const content = document.querySelector('.modal-content');
                    if (backdrop && content) {
                        content.style.cssText = `
                            position: fixed !important;
                            top: 65px !important;
                            bottom: 85px !important;
                            left: 12px !important;
                            right: 12px !important;
                            margin: 0 auto !important;
                            max-width: 600px !important;
                            width: auto !important;
                            height: auto !important;
                            max-height: none !important;
                            background: #ffffff !important;
                            border-radius: 20px !important;
                            box-shadow: 0 12px 48px rgba(0,0,0,0.35) !important;
                            padding: 1.25rem 1rem !important;
                            display: flex !important;
                            flex-direction: column !important;
                            overflow-y: auto !important;
                            -webkit-overflow-scrolling: touch !important;
                            box-sizing: border-box !important;
                            z-index: 1000000 !important;
                        `;
                        
                        const cRect = content.getBoundingClientRect();
                        return {
                            top: cRect.top,
                            bottom: cRect.bottom,
                            height: cRect.height,
                            windowHeight: window.innerHeight
                        };
                    }
                    return 'Not found';
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(style_cmd))
        print("Fixed Top/Bottom Inset Result:", json.dumps(json.loads(await ws.recv()), indent=2))

asyncio.run(run())
