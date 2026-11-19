import asyncio
import json
import websockets
import urllib.request

async def run():
    BASE_URL = "http://127.0.0.1:5000"
    
    # 1. Admin login
    req = urllib.request.Request(
        f"{BASE_URL}/api/users/login",
        data=json.dumps({"email": "entitykart@gmail.com", "password": "Amin@123"}).encode("utf-8"),
        headers={"Content-Type": "application/json"}
    )
    admin_res = json.loads(urllib.request.urlopen(req).read().decode("utf-8"))
    admin_tok = admin_res["token"]
    
    cust = {
        "id": admin_res.get("userId", 1),
        "userId": admin_res.get("userId", 1),
        "email": admin_res.get("email", "entitykart@gmail.com"),
        "name": admin_res.get("name", "Admin User"),
        "role": admin_res.get("role", "ADMIN")
    }
    
    pages = json.loads(urllib.request.urlopen("http://localhost:9223/json").read().decode())
    active_page = [p for p in pages if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)][0]
    ws_url = active_page["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url) as ws:
        inject_cmd = {
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": f"""
                (function() {{
                    localStorage.setItem('token', '{admin_tok}');
                    localStorage.setItem('user', JSON.stringify({json.dumps(cust)}));
                    window.location.href = 'http://127.0.0.1:5000/orders';
                    return 'Injected';
                }})()
                """
            }
        }
        await ws.send(json.dumps(inject_cmd))
        print("Inject res:", await ws.recv())
        await asyncio.sleep(4)
        
        # Check return buttons on /orders
        check_cmd = {
            "id": 2,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (function() {
                    const btns = Array.from(document.querySelectorAll('button'));
                    const returnBtns = btns.filter(b => b.textContent.includes('Return') || b.textContent.includes('Request Return'));
                    return {
                        totalButtons: btns.length,
                        returnButtonCount: returnBtns.length,
                        returnButtonTexts: returnBtns.map(b => b.innerText),
                        ordersCards: document.querySelectorAll('.order-card').length,
                        firstOrderSnippet: document.querySelector('.order-card')?.innerText?.slice(0, 200)
                    };
                })()
                """,
                "returnByValue": True
            }
        }
        await ws.send(json.dumps(check_cmd))
        print("Orders page state:", json.dumps(json.loads(await ws.recv()), indent=2))

asyncio.run(run())
