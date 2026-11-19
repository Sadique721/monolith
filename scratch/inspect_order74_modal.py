import asyncio
import json
import urllib.request
import websockets
import sys

sys.stdout.reconfigure(encoding='utf-8')

async def check():
    req = urllib.request.urlopen('http://127.0.0.1:9223/json/list')
    tabs = json.loads(req.read().decode('utf-8'))
    async with websockets.connect(tabs[0]['webSocketDebuggerUrl']) as ws:
        msg_id = 0
        async def call(expr):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({'id': msg_id, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get('id') == msg_id:
                    return res.get('result', {}).get('result', {}).get('value')
        
        # Click bell button
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(0.5)

        # Click second item (Order 74)
        await call("document.querySelectorAll('.notif-item')[1]?.click()")
        await asyncio.sleep(1)
        
        info = await call('''
        (() => {
            const dossier = document.querySelector('.order-specs-dossier-card');
            const inv = document.querySelector('.invoice-link');
            const allHeadings = Array.from(document.querySelectorAll('.notif-modal-card h3, .notif-modal-card h4, .notif-modal-card .dossier-title, .notif-modal-card .point-title')).map(h => h.innerText);
            return {
                modalOpen: !!document.querySelector('.notif-modal-card'),
                dossierExists: !!dossier,
                invExists: !!inv,
                invText: inv?.innerText,
                invHref: inv?.querySelector('a')?.href,
                headings: allHeadings
            };
        })()
        ''')
        print('Order 74 modal info:', json.dumps(info, indent=2))

asyncio.run(check())
