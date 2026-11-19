import asyncio
import json
import urllib.request
import websockets
import sys
import io

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

async def test_click():
    with urllib.request.urlopen("http://127.0.0.1:9223/json", timeout=5) as r:
        targets = json.loads(r.read().decode('utf-8'))
        tab = next((t for t in targets if '5000' in t.get('url', '')), targets[0])
        ws_url = tab['webSocketDebuggerUrl']
        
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

        await ws.send(json.dumps({"id": 999, "method": "Console.enable"}))
        await ws.send(json.dumps({"id": 998, "method": "Network.enable"}))

        # Test clicking the button in the browser
        click_res = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const visibleApprove = Array.from(document.querySelectorAll('button'))
                    .filter(b => b.innerText.includes('Approve') && b.offsetParent !== null && !b.disabled);
                
                if (visibleApprove.length === 0) {
                    return { error: 'No visible enabled approve button found!' };
                }

                const btn = visibleApprove[0];
                const before = {
                    text: btn.innerText,
                    card: btn.closest('.admin-mobile-card') ? btn.closest('.admin-mobile-card').innerText.replace(/\\s+/g, ' ') : null
                };

                // Spy on console.error and window.onerror
                window.__lastErrors = [];
                window.addEventListener('error', e => window.__lastErrors.push(e.message));

                // Dispatch click
                btn.click();

                return {
                    clicked: true,
                    target: before
                };
            })()
            """,
            "returnByValue": True
        })
        print("Click result:", json.dumps(click_res, indent=2))

        await asyncio.sleep(2)

        # Check errors or toasts
        after_state = await send("Runtime.evaluate", {
            "expression": """
            (() => {
                const toasts = Array.from(document.querySelectorAll('.toast, .notification, .alert, [class*="toast"]')).map(t => t.innerText);
                const errors = window.__lastErrors || [];
                return { toasts, errors };
            })()
            """,
            "returnByValue": True
        })
        print("After click state:", json.dumps(after_state, indent=2))

if __name__ == '__main__':
    asyncio.run(test_click())
