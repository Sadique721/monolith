import asyncio
import json
import urllib.request
import websockets
import sys
import io

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

async def check_returns():
    with urllib.request.urlopen("http://127.0.0.1:9223/json", timeout=5) as r:
        targets = json.loads(r.read().decode('utf-8'))
        tab = next((t for t in targets if '5000' in t.get('url', '')), targets[0])
        ws_url = tab['webSocketDebuggerUrl']
        print("Connecting to tab:", tab.get('url'), ws_url)
        
    async with websockets.connect(ws_url) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp.get("result", {}).get("result", {}).get("value")

        curr = await send("Runtime.evaluate", {"expression": "window.location.href", "returnByValue": True})
        print("Current URL:", curr)

        # Inspect returns table and cards
        res = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const approveBtns = Array.from(document.querySelectorAll('button'))
                    .filter(b => b.innerText.toLowerCase().includes('approve'));
                
                const buttons = approveBtns.map(b => ({
                    text: b.innerText.trim(),
                    disabled: b.disabled,
                    visible: b.offsetParent !== null,
                    className: b.className,
                    parentClass: b.parentElement ? b.parentElement.className : ''
                }));

                const returnCards = Array.from(document.querySelectorAll('.admin-mobile-card')).map(card => ({
                    header: card.querySelector('.card-header-flex') ? card.querySelector('.card-header-flex').innerText.replace(/\\s+/g, ' ').trim() : '',
                    meta: card.querySelector('.mobile-card-body') ? card.querySelector('.mobile-card-body').innerText.replace(/\\s+/g, ' ').trim() : '',
                    hasActions: !!card.querySelector('.card-actions-row'),
                    actionsText: card.querySelector('.card-actions-row') ? card.querySelector('.card-actions-row').innerText.replace(/\\s+/g, ' ').trim() : 'NO ACTIONS'
                }));

                const tableRows = Array.from(document.querySelectorAll('tbody tr')).map(row => ({
                    text: row.innerText.replace(/\\s+/g, ' ').trim(),
                    btnDisabled: Array.from(row.querySelectorAll('button')).map(b => ({ text: b.innerText.trim(), disabled: b.disabled }))
                }));

                return {
                    approveButtons: buttons,
                    returnCardsCount: returnCards.length,
                    returnCards: returnCards,
                    tableRows: tableRows
                };
            })()
            """,
            "returnByValue": True
        })
        print("DOM Inspection Result:")
        print(json.dumps(res, indent=2, ensure_ascii=False))

if __name__ == '__main__':
    asyncio.run(check_returns())
