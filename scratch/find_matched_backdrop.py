import asyncio, json, websockets, urllib.request, time

async def test():
    with urllib.request.urlopen('http://127.0.0.1:9224/json') as r:
        targets = json.loads(r.read())
        ws_url = [p for p in targets if p.get('type') == 'page'][0]['webSocketDebuggerUrl']
    async with websockets.connect(ws_url) as ws:
        async def eval_js(expr):
            msg_id = int(time.time() * 1000) % 1000000
            await ws.send(json.dumps({'id': msg_id, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get('id') == msg_id:
                    return res.get('result', {}).get('result', {}).get('value')

        info = await eval_js("""
        (() => {
            const backdrop = document.querySelector('.delete-modal-backdrop');
            if (!backdrop) return 'no backdrop';
            const matched = [];
            for (const sheet of Array.from(document.styleSheets)) {
                try {
                    for (const rule of Array.from(sheet.cssRules || [])) {
                        if (rule.selectorText && backdrop.matches(rule.selectorText)) {
                            matched.push({
                                selector: rule.selectorText,
                                cssText: rule.cssText
                            });
                        }
                    }
                } catch(e) {}
            }
            return {
                matched,
                csDisplay: window.getComputedStyle(backdrop).display,
                csAlignItems: window.getComputedStyle(backdrop).alignItems,
                csJustifyContent: window.getComputedStyle(backdrop).justifyContent,
                csHeight: window.getComputedStyle(backdrop).height,
                rect: backdrop.getBoundingClientRect()
            };
        })()
        """)
        print("BACKDROP INFO:\n", json.dumps(info, indent=2))

asyncio.run(test())
