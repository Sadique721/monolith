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
        
        # Close current modal
        await call("document.querySelector('.btn-close-modal')?.click() || document.querySelector('.notif-modal-backdrop')?.click()")
        await asyncio.sleep(0.5)

        # Click bell button
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(0.5)

        # Click first item (Order 75)
        await call("document.querySelectorAll('.notif-item')[0]?.click()")
        await asyncio.sleep(1)
        
        info = await call('''
        (() => {
            const dossier = document.querySelector('.order-specs-dossier-card');
            const inv = document.querySelector('.invoice-link');
            const invLinks = Array.from(document.querySelectorAll('.invoice-link a')).map(a => a.href);
            const items = Array.from(document.querySelectorAll('.item-card-wrapper')).map(el => ({
                kicker: el.querySelector('.item-package-kicker')?.innerText?.trim() || '',
                name: el.querySelector('.item-card-name')?.innerText?.trim() || '',
                price: el.querySelector('.item-card-price')?.innerText?.trim() || ''
            }));
            return {
                modalOpen: !!document.querySelector('.notif-modal-card'),
                itemsCount: items.length,
                items: items,
                dossierExists: !!dossier,
                invLinksCount: invLinks.length,
                invHref: invLinks[0] || null
            };
        })()
        ''')
        print('Order 75 (Multi-item) modal info:', json.dumps(info, indent=2))

asyncio.run(check())
