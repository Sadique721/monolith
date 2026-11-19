import asyncio
import json
import urllib.request
import websockets
import sys

sys.stdout.reconfigure(encoding='utf-8')

async def check():
    req = urllib.request.urlopen('http://127.0.0.1:9223/json/list')
    tabs = json.loads(req.read().decode('utf-8'))
    ws_url = tabs[0]['webSocketDebuggerUrl']
    async with websockets.connect(ws_url) as ws:
        msg_id = 0
        async def call(expr):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({'id': msg_id, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get('id') == msg_id:
                    return res.get('result', {}).get('result', {}).get('value')
        
        info = await call("""
        (() => {
            const bell = document.querySelector('.notif-bell-btn');
            const panel = document.querySelector('.notif-panel');
            return {
                bellExists: !!bell,
                panelExists: !!panel,
                panelDisplay: panel ? window.getComputedStyle(panel).display : null,
                bodyText: document.body.innerText.substring(0, 200)
            };
        })()
        """)
        print('Initial state:', info)
        
        # Click bell
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(0.5)
        
        info2 = await call("""
        (() => {
            const panel = document.querySelector('.notif-panel');
            const items = Array.from(document.querySelectorAll('.notif-item, .notif-row, [class*=\"notif\"]')).map(el => el.className + ' : ' + el.innerText.trim().substring(0, 60));
            return {
                panelExists: !!panel,
                itemsCount: items.length,
                sampleItems: items.slice(0, 10)
            };
        })()
        """)
        print('After bell click:', info2)

asyncio.run(check())
