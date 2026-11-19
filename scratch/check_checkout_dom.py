import asyncio
import json
import urllib.request
import websockets

async def check():
    tabs = json.loads(urllib.request.urlopen('http://127.0.0.1:9224/json').read())
    async with websockets.connect(tabs[0]['webSocketDebuggerUrl']) as ws:
        expr = """
        (() => {
            const buttons = Array.from(document.querySelectorAll('button')).map(b => ({
                text: b.innerText.trim().replace(/\\n/g, ' '),
                className: b.className
            }));
            const paymentCards = Array.from(document.querySelectorAll('.payment-card, .payment-method, .payment-option, input[type="radio"]')).map(el => ({
                tag: el.tagName,
                className: el.className,
                text: el.innerText ? el.innerText.trim().replace(/\\n/g, ' ') : el.value
            }));
            return { buttons, paymentCards };
        })()
        """
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
        resp = json.loads(await ws.recv())
        print(json.dumps(resp['result']['result']['value'], indent=2))

if __name__ == '__main__':
    asyncio.run(check())
