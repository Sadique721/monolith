import asyncio
import websockets
import json
import base64

async def run():
    async with websockets.connect('ws://127.0.0.1:9223/devtools/page/90F6F5602EC10588F5BE19D43D1BD3C2') as ws:
        # Scroll down 500px
        await ws.send(json.dumps({'id': 1, 'method': 'Runtime.evaluate', 'params': {'expression': 'window.scrollBy(0, 500)'}}))
        await ws.recv()
        await asyncio.sleep(0.5)
        await ws.send(json.dumps({'id': 2, 'method': 'Page.captureScreenshot', 'params': {'format': 'png'}}))
        res = json.loads(await ws.recv())
        img_b64 = res['result']['data']
        with open('C:/Users/MD SADIQUE AMIN/.gemini/antigravity-ide/brain/03eb3349-20e7-4a47-8ea3-f0f4c69efb0b/orders_scrolled_screen.png', 'wb') as f:
            f.write(base64.b64decode(img_b64))
        print("Screenshot saved to orders_scrolled_screen.png")

asyncio.run(run())
