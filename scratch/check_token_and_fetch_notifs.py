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
        async def call(expr, await_promise=False):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({'id': msg_id, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True, 'awaitPromise': await_promise}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get('id') == msg_id:
                    return res.get('result', {}).get('result', {}).get('value')
        
        token = await call("""localStorage.getItem('token') || localStorage.getItem('jwt') || localStorage.getItem('auth_token')""")
        print('Token in localStorage:', token[:30] if token else 'None')

        fetch_res = await call("""
        (async () => {
            try {
                const token = localStorage.getItem('token') || localStorage.getItem('jwt') || localStorage.getItem('auth_token');
                const headers = token ? { 'Authorization': 'Bearer ' + token } : {};
                const r = await fetch('/api/notifications?userId=1', { headers });
                const data = await r.json();
                return {
                    status: r.status,
                    length: data.length,
                    first5: data.slice(0, 5).map(n => ({
                        id: n.notificationId,
                        title: n.title,
                        isRead: n.isRead,
                        orderId: n.orderId,
                        itemsCount: (n.items || []).length
                    }))
                };
            } catch(e) {
                return { error: e.toString() };
            }
        })()
        """, await_promise=True)
        print('Fetch inside WebView result:', json.dumps(fetch_res, indent=2))

asyncio.run(check())
