import asyncio
import json
import urllib.request
import websockets
import subprocess

def get_ws_url():
    with urllib.request.urlopen("http://localhost:9224/json") as resp:
        tabs = json.loads(resp.read().decode('utf-8'))
        return tabs[0]['webSocketDebuggerUrl']

def capture_screen(name):
    cmd = f'powershell -Command "C:\\platform-tools\\adb.exe shell screencap -p /sdcard/{name}; C:\\platform-tools\\adb.exe pull /sdcard/{name} scratch/{name}"'
    subprocess.run(cmd, shell=True, check=True)
    print(f"Captured {name}")

async def run():
    ws_url = get_ws_url()
    async with websockets.connect(ws_url) as ws:
        test_script = """
        (() => {
            const body = document.querySelector('.modal-card-body');
            const structured = document.querySelector('.notif-structured-container');
            if (!body || !structured) return { error: 'elements not found' };

            // Apply flex-shrink: 0 to all children of body
            Array.from(body.children).forEach(child => {
                child.style.flexShrink = '0';
            });
            structured.style.overflow = 'visible';

            return {
                newBodyScrollHeight: body.scrollHeight,
                newBodyClientHeight: body.clientHeight,
                structuredClientH: structured.clientHeight,
                structuredScrollH: structured.scrollHeight
            };
        })()
        """
        await ws.send(json.dumps({"id": 1, "method": "Runtime.evaluate", "params": {"expression": test_script, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print("After applying flex-shrink: 0:")
        print(json.dumps(res["result"]["result"].get("value"), indent=2))

        # Now scroll down inside body!
        scroll_down = """
        (() => {
            const body = document.querySelector('.modal-card-body');
            body.scrollTop = body.scrollHeight;
            return { scrollTop: body.scrollTop, maxScroll: body.scrollHeight - body.clientHeight };
        })()
        """
        await ws.send(json.dumps({"id": 2, "method": "Runtime.evaluate", "params": {"expression": scroll_down, "returnByValue": True}}))
        res2 = json.loads(await ws.recv())
        print("Scroll down result:", res2["result"]["result"].get("value"))

        await asyncio.sleep(1)
        capture_screen("test_flex_shrink_scrolled.png")

if __name__ == "__main__":
    asyncio.run(run())
