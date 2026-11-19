import asyncio
import json
import urllib.request
import websockets
import sys

sys.stdout.reconfigure(encoding='utf-8')

async def inspect():
    tabs = json.loads(urllib.request.urlopen('http://127.0.0.1:9224/json').read())
    async with websockets.connect(tabs[0]['webSocketDebuggerUrl']) as ws:
        expr = """
        (() => {
            const container = document.querySelector('.razorpay-container');
            const iframe = document.querySelector('.razorpay-checkout-frame');
            const backdrop = document.querySelector('.razorpay-backdrop');
            const getDetail = (el) => {
                if (!el) return null;
                const cs = window.getComputedStyle(el);
                const rect = el.getBoundingClientRect();
                return {
                    tag: el.tagName,
                    display: cs.display,
                    visibility: cs.visibility,
                    opacity: cs.opacity,
                    zIndex: cs.zIndex,
                    position: cs.position,
                    top: cs.top,
                    left: cs.left,
                    width: cs.width,
                    height: cs.height,
                    rect: { width: rect.width, height: rect.height, top: rect.top, left: rect.left, bottom: rect.bottom, right: rect.right },
                    innerHTMLSnippet: el.innerHTML ? el.innerHTML.substring(0, 200) : ''
                };
            };
            return {
                container: getDetail(container),
                iframe: getDetail(iframe),
                backdrop: getDetail(backdrop),
                windowSize: { w: window.innerWidth, h: window.innerHeight }
            };
        })()
        """
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
        while True:
            msg = json.loads(await ws.recv())
            if msg.get('id') == 1:
                print(json.dumps(msg['result']['result']['value'], indent=2))
                break

if __name__ == '__main__':
    asyncio.run(inspect())
