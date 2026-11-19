import asyncio
import json
import urllib.request
import websockets

async def inspect():
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    tab = next(t for t in tabs if t["id"] == "8467")
    async with websockets.connect(tab["webSocketDebuggerUrl"]) as ws:
        msg = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (() => {
                    return {
                        url: window.location.href,
                        hasCardModal: !!document.querySelector('.modal-card-holo-container'),
                        hasUpiModal: !!document.querySelector('.modal-upi-popup-container'),
                        bodyText: document.body.innerText.slice(0, 300)
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(msg))
        res = json.loads(await ws.recv())
        print(json.dumps(res["result"]["result"].get("value"), indent=2))

if __name__ == "__main__":
    asyncio.run(inspect())
