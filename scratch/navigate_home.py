import asyncio, json, websockets, urllib.request

async def main():
    with urllib.request.urlopen('http://127.0.0.1:9224/json') as r:
        targets = json.loads(r.read())
        ws_url = [p for p in targets if p.get('type') == 'page'][0]['webSocketDebuggerUrl']
    async with websockets.connect(ws_url) as ws:
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': 'window.location.href = "http://127.0.0.1:5000/"'}}))
        await ws.recv()

if __name__ == '__main__':
    asyncio.run(main())
