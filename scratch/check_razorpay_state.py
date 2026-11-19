import asyncio
import json
import urllib.request
import websockets
import sys

sys.stdout.reconfigure(encoding='utf-8')

async def check():
    tabs = json.loads(urllib.request.urlopen('http://127.0.0.1:9224/json').read())
    async with websockets.connect(tabs[0]['webSocketDebuggerUrl']) as ws:
        expr = """
        (() => {
            const iframes = Array.from(document.querySelectorAll('iframe')).map(f => ({
                src: f.src,
                className: f.className,
                style: f.getAttribute('style'),
                rect: f.getBoundingClientRect()
            }));
            const rzpContainers = Array.from(document.querySelectorAll('[class*="razorpay"], [id*="razorpay"]')).map(el => ({
                tag: el.tagName,
                className: el.className,
                id: el.id,
                style: el.getAttribute('style'),
                rect: el.getBoundingClientRect()
            }));
            return { iframes, rzpContainers, hasRzpGlobal: typeof window.Razorpay !== 'undefined' };
        })()
        """
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
        while True:
            msg = json.loads(await ws.recv())
            if msg.get('id') == 1:
                print(json.dumps(msg['result']['result']['value'], indent=2))
                break

if __name__ == '__main__':
    asyncio.run(check())
