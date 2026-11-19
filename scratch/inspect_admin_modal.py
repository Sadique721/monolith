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

        await eval_js("window.location.href = 'http://127.0.0.1:5000/admin'")
        await asyncio.sleep(2.0)
        await eval_js("""
        (() => {
            const catTab = Array.from(document.querySelectorAll('.admin-tabs button, .tab-btn')).find(b => b.textContent.includes('Categories'));
            if (catTab) catTab.click();
        })()
        """)
        await asyncio.sleep(1.0)
        await eval_js("document.querySelector('.btn-icon.btn-edit').click()")
        await asyncio.sleep(1.0)

        info = await eval_js("""
        (() => {
            const card = document.querySelector('.delete-modal-card');
            if (!card) return 'no card found';
            const rect = card.getBoundingClientRect();
            const cs = window.getComputedStyle(card);
            return {
                rect: { top: rect.top, bottom: rect.bottom, height: rect.height, width: rect.width },
                csHeight: cs.height,
                csMaxHeight: cs.maxHeight,
                csOverflow: cs.overflow,
                csDisplay: cs.display,
                csFlexDirection: cs.flexDirection,
                innerHtmlSnippet: card.innerHTML.substring(0, 300),
                children: Array.from(card.children).map(c => ({
                    tag: c.tagName,
                    cls: c.className,
                    rect: c.getBoundingClientRect(),
                    csDisplay: window.getComputedStyle(c).display,
                    csHeight: window.getComputedStyle(c).height
                }))
            };
        })()
        """)
        print("DOM INFO:\n", json.dumps(info, indent=2))

asyncio.run(test())
