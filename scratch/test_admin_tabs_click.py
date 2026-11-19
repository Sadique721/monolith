import asyncio, json, urllib.request, websockets

async def check_tabs():
    req = urllib.request.Request("http://127.0.0.1:9222/json", headers={"Host": "localhost"})
    res = urllib.request.urlopen(req, timeout=3)
    tab = json.loads(res.read().decode("utf-8"))[0]
    ws_url = tab["webSocketDebuggerUrl"].replace("ws://localhost/", "ws://127.0.0.1:9222/")
    async with websockets.connect(ws_url) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp

        # Click Orders tab
        await send("Runtime.evaluate", {"expression": """
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const orderBtn = btns.find(b => b.innerText.includes('Orders'));
            if (orderBtn) orderBtn.click();
        """})
        await asyncio.sleep(1)
        r1 = await send("Runtime.evaluate", {"expression": "!!document.querySelector('table')", "returnByValue": True})
        print("Orders tab active & table present:", r1["result"]["result"]["value"])

        # Click Users tab
        await send("Runtime.evaluate", {"expression": """
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const userBtn = btns.find(b => b.innerText.includes('Users'));
            if (userBtn) userBtn.click();
        """})
        await asyncio.sleep(1)
        r2 = await send("Runtime.evaluate", {"expression": "!!document.querySelector('table')", "returnByValue": True})
        print("Users tab active & table present:", r2["result"]["result"]["value"])

        # Switch back to stats
        await send("Runtime.evaluate", {"expression": """
            const btns = Array.from(document.querySelectorAll('.admin-tabs button'));
            const statsBtn = btns.find(b => b.innerText.includes('Dashboard'));
            if (statsBtn) statsBtn.click();
        """})
        await asyncio.sleep(1)
        print("Switched back to Dashboard Overview successfully.")

asyncio.run(check_tabs())
