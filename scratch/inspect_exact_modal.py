import asyncio
import json
import urllib.request
import websockets

def get_ws_url():
    with urllib.request.urlopen("http://localhost:9224/json") as resp:
        tabs = json.loads(resp.read().decode('utf-8'))
        return tabs[0]['webSocketDebuggerUrl']

async def run():
    ws_url = get_ws_url()
    async with websockets.connect(ws_url) as ws:
        # Open modal directly via Angular
        open_script = """
        (() => {
            const bell = document.querySelector('.notif-bell-btn');
            if (bell) bell.click();
            setTimeout(() => {
                const item = document.querySelector('.notif-item');
                if (item) item.click();
            }, 300);
            return true;
        })()
        """
        await ws.send(json.dumps({"id": 1, "method": "Runtime.evaluate", "params": {"expression": open_script}}))
        await ws.recv()
        await asyncio.sleep(1)

        inspect_script = """
        (() => {
            const backdrop = document.querySelector('.notif-modal-backdrop');
            const card = document.querySelector('.notif-modal-card');
            const header = document.querySelector('.modal-card-header');
            const body = document.querySelector('.modal-card-body');
            const footer = document.querySelector('.modal-card-footer');
            const structuredContainer = document.querySelector('.notif-structured-container');
            const cardsList = document.querySelector('.structured-cards-list');

            const dump = (el, name) => {
                if (!el) return { name, exists: false };
                const r = el.getBoundingClientRect();
                const cs = window.getComputedStyle(el);
                return {
                    name,
                    exists: true,
                    rect: { top: r.top, bottom: r.bottom, height: r.height, width: r.width },
                    clientHeight: el.clientHeight,
                    scrollHeight: el.scrollHeight,
                    offsetHeight: el.offsetHeight,
                    overflowY: cs.overflowY,
                    flex: cs.flex,
                    maxHeight: cs.maxHeight,
                    height: cs.height
                };
            };

            return {
                windowH: window.innerHeight,
                backdrop: dump(backdrop, 'backdrop'),
                card: dump(card, 'card'),
                header: dump(header, 'header'),
                body: dump(body, 'body'),
                footer: dump(footer, 'footer'),
                structuredContainer: dump(structuredContainer, 'structuredContainer'),
                cardsList: dump(cardsList, 'cardsList')
            };
        })()
        """
        await ws.send(json.dumps({"id": 2, "method": "Runtime.evaluate", "params": {"expression": inspect_script, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print(json.dumps(res["result"]["result"].get("value"), indent=2))

if __name__ == "__main__":
    asyncio.run(run())
