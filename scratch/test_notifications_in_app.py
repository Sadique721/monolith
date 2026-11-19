import asyncio
import json
import urllib.request
import websockets
import subprocess
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')
ADB = r"C:\platform-tools\adb.exe"

def take_screenshot(name):
    out = os.path.join("scratch", name)
    subprocess.run([ADB, "shell", "screencap -p /sdcard/scr.png"], check=True)
    subprocess.run([ADB, "pull", "/sdcard/scr.png", out], check=True)
    subprocess.run([ADB, "shell", "rm /sdcard/scr.png"], check=True)
    print(f"Captured: {out} ({os.path.getsize(out)} bytes)")
    return out

async def test_notifications():
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read().decode())
    ws_url = tabs[0]["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url, max_size=50*1024*1024) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            cur = msg_id
            await ws.send(json.dumps({"id": cur, "method": method, "params": params or {}}))
            while True:
                r = json.loads(await ws.recv())
                if r.get("id") == cur:
                    return r.get("result", {})

        print("1. Clicking the Notification Bell Icon in mobile header...")
        click_bell_js = """
        (() => {
            const bell = document.querySelector('.notif-bell-btn');
            if (bell) {
                bell.click();
                return { clicked: true };
            }
            return { error: 'bell not found' };
        })()
        """
        b_res = await send("Runtime.evaluate", {"expression": click_bell_js, "returnByValue": True})
        print("Bell Click:", json.dumps(b_res.get("result", {}).get("value")))
        await asyncio.sleep(1.5)
        take_screenshot("app_notif_panel_open.png")

        # Inspect panel DOM & items
        check_panel_js = """
        (() => {
            const panel = document.querySelector('.notif-panel');
            const items = document.querySelectorAll('.notif-item');
            return {
                panelVisible: !!panel && getComputedStyle(panel).display !== 'none',
                itemCount: items.length,
                titles: Array.from(items).map(i => i.querySelector('.notif-title')?.textContent?.trim())
            };
        })()
        """
        p_res = await send("Runtime.evaluate", {"expression": check_panel_js, "returnByValue": True})
        panel_data = p_res.get("result", {}).get("value", {})
        print("Panel Data:", json.dumps(panel_data, indent=2, ensure_ascii=False))

        # 2. Click the first notification item to open the detailed modal
        print("2. Clicking first notification item to open Details Modal...")
        click_item_js = """
        (() => {
            const item = document.querySelector('.notif-item');
            if (item) {
                item.click();
                return { clicked: true };
            }
            return { error: 'no item' };
        })()
        """
        i_res = await send("Runtime.evaluate", {"expression": click_item_js, "returnByValue": True})
        print("Item Click:", json.dumps(i_res.get("result", {}).get("value")))
        await asyncio.sleep(1.5)
        take_screenshot("app_notif_modal_detail.png")

        # Check modal DOM
        check_modal_js = """
        (() => {
            const modal = document.querySelector('.notif-modal-card');
            const banner = document.querySelector('.notif-alert-banner');
            const title = document.querySelector('.modal-title');
            const category = document.querySelector('.modal-kicker-tag');
            const actionBtn = document.querySelector('.modal-action-btn');
            return {
                modalFound: !!modal,
                bannerText: banner ? banner.textContent.trim() : null,
                bannerClass: banner ? banner.className : null,
                modalTitle: title ? title.textContent.trim() : null,
                modalCategory: category ? category.textContent.trim() : null,
                hasActionBtn: !!actionBtn
            };
        })()
        """
        m_res = await send("Runtime.evaluate", {"expression": check_modal_js, "returnByValue": True})
        print("Modal Detail:", json.dumps(m_res.get("result", {}).get("value"), indent=2, ensure_ascii=False))

if __name__ == "__main__":
    asyncio.run(test_notifications())
