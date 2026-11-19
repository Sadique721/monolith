import asyncio
import json
import urllib.request
import websockets

async def check():
    req = urllib.request.Request('http://127.0.0.1:9223/json', headers={'Host': 'localhost'})
    with urllib.request.urlopen(req) as r:
        tabs = json.loads(r.read().decode())
    async with websockets.connect(tabs[0]['webSocketDebuggerUrl'].replace('ws://localhost/', 'ws://127.0.0.1:9223/')) as ws:
        expr = """
        (() => {
            const path = window.location.pathname;
            const radios = Array.from(document.querySelectorAll('input[type="radio"]')).map(r => ({
                name: r.name, value: r.value, checked: r.checked
            }));
            const paymentLabels = Array.from(document.querySelectorAll('.payment-card')).map(l => l.innerText.split('\\n')[0]);
            return { path, radios, paymentLabels };
        })()
        """
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
        resp = json.loads(await ws.recv())
        print(json.dumps(resp['result']['result']['value'], indent=2))

if __name__ == '__main__':
    asyncio.run(check())
