import asyncio
import websockets
import json
import sys

async def run():
    async with websockets.connect('ws://127.0.0.1:9223/devtools/page/90F6F5602EC10588F5BE19D43D1BD3C2') as ws:
        code = """
        ({
            user: localStorage.getItem('currentUser') || localStorage.getItem('auth_user'),
            token: !!localStorage.getItem('auth_token'),
            orders: Array.from(document.querySelectorAll('.order-card')).map(card => {
                const title = card.querySelector('.order-meta-title')?.innerText;
                const status = card.querySelector('.order-status-badge')?.innerText;
                const buttons = Array.from(card.querySelectorAll('button')).map(b => b.innerText.trim());
                return { title, status, buttons };
            })
        })
        """
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': code, 'returnByValue': True}}))
        res = json.loads(await ws.recv())
        val = res.get('result', {}).get('result', {}).get('value', {})
        print("Logged in user:", val.get('user'))
        print("Has auth token:", val.get('token'))
        print("Orders count:", len(val.get('orders', [])))
        for o in val.get('orders', []):
            sys.stdout.buffer.write(f"Order: {json.dumps(o, ensure_ascii=False)}\n".encode('utf-8'))

asyncio.run(run())
