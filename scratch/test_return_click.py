import asyncio
import websockets
import json

async def run():
    async with websockets.connect('ws://127.0.0.1:9223/devtools/page/90F6F5602EC10588F5BE19D43D1BD3C2') as ws:
        code = """
        (() => {
            const btn = Array.from(document.querySelectorAll('button')).find(b => b.innerText.includes('Request Return'));
            if (!btn) return { error: 'No Request Return button found' };
            btn.click();
            const modal = document.querySelector('.modal-backdrop');
            return {
                clicked: true,
                btnText: btn.innerText,
                modalFound: !!modal,
                modalZIndex: modal ? window.getComputedStyle(modal).zIndex : null,
                modalDisplay: modal ? window.getComputedStyle(modal).display : null,
                modalHeight: modal ? modal.offsetHeight : null
            };
        })()
        """
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': code, 'returnByValue': True}}))
        res = json.loads(await ws.recv())
        print(json.dumps(res.get('result', {}).get('result', {}).get('value', {}), indent=2))

asyncio.run(run())
