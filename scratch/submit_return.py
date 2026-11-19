import asyncio
import websockets
import json

async def run():
    async with websockets.connect('ws://127.0.0.1:9223/devtools/page/90F6F5602EC10588F5BE19D43D1BD3C2') as ws:
        code = """
        (() => {
            const btn = Array.from(document.querySelectorAll('button')).find(b => b.innerText.includes('Submit Return Request'));
            if (!btn) return 'Submit button not found';
            btn.click();
            return 'Submit clicked';
        })()
        """
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': code}}))
        print(await ws.recv())
        await asyncio.sleep(1)
        # Check toast or alerts
        code2 = """
        (() => {
            const toast = document.querySelector('.toast, .alert, .toast-container');
            return {
                modalStillOpen: !!document.querySelector('.modal-backdrop'),
                toastText: toast ? toast.innerText : null
            };
        })()
        """
        await ws.send(json.dumps({'id': 2, 'method': 'Runtime.evaluate', 'params': {'expression': code2, 'returnByValue': True}}))
        res = json.loads(await ws.recv())
        print(json.dumps(res.get('result', {}).get('result', {}).get('value', {}), indent=2))

asyncio.run(run())
