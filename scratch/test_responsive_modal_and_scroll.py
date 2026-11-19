import asyncio
import json
import urllib.request
import websockets
import subprocess
import time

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
        # Step 1: Open bell dropdown
        print("Opening bell dropdown...")
        eval_script = """
        (() => {
            const bellBtn = document.querySelector('.notif-bell-btn');
            if (bellBtn) {
                bellBtn.click();
                return { success: true, count: document.querySelectorAll('.notif-item').length };
            }
            return { success: false, error: 'no bell btn' };
        })()
        """
        await ws.send(json.dumps({"id": 1, "method": "Runtime.evaluate", "params": {"expression": eval_script, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print("Bell click result:", res["result"]["result"].get("value"))
        
        await asyncio.sleep(1)
        capture_screen("test_live_bell_open.png")

        # Step 2: Click on the Wishlist notification (or the first notification) to open details modal
        print("Clicking notification item...")
        click_item_script = """
        (() => {
            // Find a wishlist notification or first item
            const items = Array.from(document.querySelectorAll('.notif-item'));
            const wishlist = items.find(el => el.textContent.includes('Wishlist')) || items[0];
            if (wishlist) {
                wishlist.click();
                return { clicked: true, title: wishlist.querySelector('.notif-title')?.textContent };
            }
            return { clicked: false, error: 'no item found' };
        })()
        """
        await ws.send(json.dumps({"id": 2, "method": "Runtime.evaluate", "params": {"expression": click_item_script, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print("Item click result:", res["result"]["result"].get("value"))

        await asyncio.sleep(1)
        capture_screen("test_live_modal_open.png")

        # Step 3: Inspect modal geometry and bottom nav visibility
        inspect_script = """
        (() => {
            const backdrop = document.querySelector('.notif-modal-backdrop');
            const card = document.querySelector('.notif-modal-card');
            const body = document.querySelector('.modal-card-body');
            const footer = document.querySelector('.modal-card-footer');
            const bottomBar = document.querySelector('.mobile-bottom-bar');
            
            return {
                windowH: window.innerHeight,
                windowW: window.innerWidth,
                backdropRect: backdrop ? backdrop.getBoundingClientRect() : null,
                cardRect: card ? card.getBoundingClientRect() : null,
                bodyScrollHeight: body ? body.scrollHeight : null,
                bodyClientHeight: body ? body.clientHeight : null,
                footerRect: footer ? footer.getBoundingClientRect() : null,
                bottomBarPresent: !!bottomBar,
                bottomBarDisplay: bottomBar ? window.getComputedStyle(bottomBar).display : 'none'
            };
        })()
        """
        await ws.send(json.dumps({"id": 3, "method": "Runtime.evaluate", "params": {"expression": inspect_script, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print("Modal Geometry:", json.dumps(res["result"]["result"].get("value"), indent=2))

        # Step 4: Scroll down inside modal to view point 02, point 03, footer
        scroll_script = """
        (() => {
            const body = document.querySelector('.modal-card-body');
            if (body) {
                body.scrollTop = body.scrollHeight;
                return { scrolled: true, scrollTop: body.scrollTop };
            }
            return { scrolled: false };
        })()
        """
        await ws.send(json.dumps({"id": 4, "method": "Runtime.evaluate", "params": {"expression": scroll_script, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print("Scroll result:", res["result"]["result"].get("value"))

        await asyncio.sleep(1)
        capture_screen("test_live_modal_scrolled.png")

        # Step 5: Close modal and verify bottom bar returns
        close_script = """
        (() => {
            const closeBtn = document.querySelector('.btn-modal-close') || document.querySelector('.modal-close-btn');
            if (closeBtn) {
                closeBtn.click();
                return { closed: true };
            }
            return { closed: false };
        })()
        """
        await ws.send(json.dumps({"id": 5, "method": "Runtime.evaluate", "params": {"expression": close_script, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print("Close result:", res["result"]["result"].get("value"))

        await asyncio.sleep(1)
        capture_screen("test_live_after_modal_closed.png")

        # Inspect bottom bar after close
        verify_bottom_bar = """
        (() => {
            const bottomBar = document.querySelector('.mobile-bottom-bar');
            return {
                bottomBarPresent: !!bottomBar,
                bottomBarDisplay: bottomBar ? window.getComputedStyle(bottomBar).display : 'none'
            };
        })()
        """
        await ws.send(json.dumps({"id": 6, "method": "Runtime.evaluate", "params": {"expression": verify_bottom_bar, "returnByValue": True}}))
        res = json.loads(await ws.recv())
        print("Bottom bar after close:", res["result"]["result"].get("value"))

if __name__ == "__main__":
    asyncio.run(run())
