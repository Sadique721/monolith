import asyncio
import websockets
import json

async def run():
    async with websockets.connect('ws://127.0.0.1:9223/devtools/page/90F6F5602EC10588F5BE19D43D1BD3C2') as ws:
        code = """
        Array.from(document.querySelectorAll('button, a')).map(el => ({
            tag: el.tagName,
            text: el.innerText.trim(),
            className: el.className,
            offsetParent: el.offsetParent !== null
        })).filter(x => x.text)
        """
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': code, 'returnByValue': True}}))
        res = json.loads(await ws.recv())
        items = res.get('result', {}).get('result', {}).get('value', [])
        print("Total buttons/links:", len(items))
        for item in items:
            if 'return' in item['text'].lower() or 'cancel' in item['text'].lower() or 'order' in item['text'].lower():
                print(item)

asyncio.run(run())
