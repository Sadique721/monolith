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
        # Step 1: click bell
        bell_script = """
        (() => {
            const bell = document.querySelector('.notif-bell-btn');
            if (bell) { bell.click(); return true; }
            return false;
        })()
        """
        await ws.send(json.dumps({"id": 1, "method": "Runtime.evaluate", "params": {"expression": bell_script, "returnByValue": True}}))
        await ws.recv()
        await asyncio.sleep(0.5)

        # Step 2: click first notif item
        item_script = """
        (() => {
            const item = document.querySelector('.notif-item');
            if (item) { item.click(); return true; }
            return false;
        })()
        """
        await ws.send(json.dumps({"id": 2, "method": "Runtime.evaluate", "params": {"expression": item_script, "returnByValue": True}}))
        await ws.recv()
        await asyncio.sleep(0.5)

        # Step 3: inspect
        inspect_script = """
        (() => {
            const modal = document.querySelector('.notif-modal-card');
            if (!modal) return { error: 'Modal not open' };
            
            const getInfo = (el) => {
                if (!el) return null;
                const style = window.getComputedStyle(el);
                const rect = el.getBoundingClientRect();
                return {
                    tag: el.tagName,
                    class: el.className,
                    clientHeight: el.clientHeight,
                    scrollHeight: el.scrollHeight,
                    offsetHeight: el.offsetHeight,
                    rectTop: rect.top,
                    rectBottom: rect.bottom,
                    rectHeight: rect.height,
                    overflowY: style.overflowY,
                    flex: style.flex,
                    maxHeight: style.maxHeight,
                    height: style.height
                };
            };
            
            const children = Array.from(modal.children).map(getInfo);
            
            const body = modal.querySelector('.modal-card-body');
            const bodyChildren = body ? Array.from(body.children).map(getInfo) : [];
            
            return {
                modal: getInfo(modal),
                modalChildren: children,
                bodyChildren: bodyChildren
            };
        })()
        """
        await ws.send(json.dumps({"id": 3, "method": "Runtime.evaluate", "params": {"expression": inspect_script, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print(json.dumps(res["result"]["result"].get("value"), indent=2))

if __name__ == "__main__":
    asyncio.run(run())
