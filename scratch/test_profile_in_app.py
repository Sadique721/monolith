import asyncio
import json
import urllib.request
import websockets
import subprocess
import os

ADB = r"C:\platform-tools\adb.exe"

def take_screenshot(name):
    out = os.path.join("scratch", name)
    subprocess.run([ADB, "shell", "screencap -p /sdcard/temp_scr.png"], check=True)
    subprocess.run([ADB, "pull", "/sdcard/temp_scr.png", out], check=True)
    subprocess.run([ADB, "shell", "rm /sdcard/temp_scr.png"], check=True)
    print(f"Captured: {out} ({os.path.getsize(out)} bytes)")
    return out

async def main():
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read().decode())
    tab = tabs[0]
    ws_url = tab["webSocketDebuggerUrl"]
    print("Connecting to:", ws_url)
    
    async with websockets.connect(ws_url) as ws:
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

        # Navigate to /profile
        print("Navigating to /profile...")
        await send("Page.navigate", {"url": "http://127.0.0.1:5000/profile"})
        await asyncio.sleep(2.5)

        take_screenshot("app_profile_live.png")

        # Inspect the Upload Photo label and input
        check_js = """
        (() => {
            const label = document.querySelector('.upload-btn');
            const input = document.querySelector('.upload-btn input[type=file]');
            return {
                labelTag: label ? label.tagName : null,
                labelText: label ? label.textContent.trim() : null,
                inputExists: !!input,
                inputAccept: input ? input.getAttribute('accept') : null,
                inputCapture: input ? input.getAttribute('capture') : null,
                inputClasses: input ? input.className : null
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": check_js, "returnByValue": True})
        print("DOM State:", json.dumps(res.get("result", {}).get("value"), indent=2))

if __name__ == "__main__":
    asyncio.run(main())
