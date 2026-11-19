import asyncio
import websockets
import json

async def check():
    try:
        async with websockets.connect('ws://127.0.0.1:9223/devtools/page/90F6F5602EC10588F5BE19D43D1BD3C2') as ws:
            msg = {'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': 'window.location.href'}}
            await ws.send(json.dumps(msg))
            print(await ws.recv())
    except Exception as e:
        print("Error:", e)

asyncio.run(check())
