import urllib.request
import websockets
import asyncio
import json

async def dump():
    r = urllib.request.urlopen('http://127.0.0.1:9223/json')
    targets = json.loads(r.read().decode())
    ws_url = targets[0]['webSocketDebuggerUrl']
    async with websockets.connect(ws_url) as ws:
        msg = {
            'id': 1,
            'method': 'Runtime.evaluate',
            'params': {
                'expression': 'document.querySelector(".notif-modal-card") ? document.querySelector(".notif-modal-card").outerHTML : "NONE"',
                'returnByValue': True
            }
        }
        await ws.send(json.dumps(msg))
        res = await ws.recv()
        val = json.loads(res).get('result', {}).get('result', {}).get('value', '')
        with open('scratch/modal_dump.html', 'w', encoding='utf-8') as f:
            f.write(val)
        print('Wrote', len(val), 'characters to scratch/modal_dump.html')

if __name__ == '__main__':
    asyncio.run(dump())
