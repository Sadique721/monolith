import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os
import sys

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"
ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04"

def take_device_screenshot(filename):
    out_path = os.path.join(ARTIFACTS_DIR, filename)
    tmp_device = f"/data/local/tmp/{filename}"
    subprocess.run([ADB, "shell", "screencap", "-p", tmp_device], check=True)
    subprocess.run([ADB, "pull", tmp_device, out_path], check=True)
    subprocess.run([ADB, "shell", "rm", "-f", tmp_device], check=True)
    print(f"[+] Device Screenshot captured: {out_path} ({os.path.getsize(out_path)} bytes)")
    return out_path

def get_ws_url():
    req = urllib.request.Request("http://127.0.0.1:9222/json", headers={"Host": "localhost"})
    res = urllib.request.urlopen(req, timeout=3)
    tabs = json.loads(res.read().decode("utf-8"))
    tab = tabs[0]
    return tab["webSocketDebuggerUrl"].replace("ws://localhost/", "ws://127.0.0.1:9222/")

async def run():
    ws_url = get_ws_url()
    async with websockets.connect(ws_url) as ws:
        msg_id = 0
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp

        # Navigate to profile
        print("Navigating to profile...")
        await send("Runtime.evaluate", {"expression": "window.location.href = 'http://127.0.0.1:5000/profile';"})
        await asyncio.sleep(3.0)

        # 1. Click Cyber Gamer avatar (index 2) + 24K Gold Royale frame
        js_apply_gamer_gold = """
        (() => {
            const avatarBtns = document.querySelectorAll('.preset-avatar-btn');
            if (avatarBtns.length > 2) {
                avatarBtns[2].click();
            }
            const frameBtns = Array.from(document.querySelectorAll('.frame-choice-btn'));
            const goldBtn = frameBtns.find(b => b.innerText.includes('Gold'));
            if (goldBtn) goldBtn.click();

            window.scrollTo({ top: 0, behavior: 'instant' });
            return {
                avatarCount: avatarBtns.length,
                frameCount: frameBtns.length,
                avatarSelected: document.querySelector('.avatar-preview-box img')?.src.substring(0, 50),
                frameClass: document.querySelector('.avatar-preview-box')?.className
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_apply_gamer_gold, "returnByValue": True})
        print("Gamer + Gold Result:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_gamer_avatar_gold_frame.png")

        # 2. Click Lion King avatar (index 5) + Cyberpunk Neon frame
        js_apply_lion_cyber = """
        (() => {
            const avatarBtns = document.querySelectorAll('.preset-avatar-btn');
            if (avatarBtns.length > 5) {
                avatarBtns[5].click();
            }
            const frameBtns = Array.from(document.querySelectorAll('.frame-choice-btn'));
            const cyberBtn = frameBtns.find(b => b.innerText.includes('Cyberpunk'));
            if (cyberBtn) cyberBtn.click();

            window.scrollTo({ top: 0, behavior: 'instant' });
            return {
                avatarSelected: document.querySelector('.avatar-preview-box img')?.src.substring(0, 50),
                frameClass: document.querySelector('.avatar-preview-box')?.className
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_apply_lion_cyber, "returnByValue": True})
        print("Lion + Cyber Result:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_lion_avatar_cyber_frame.png")

        print("[+] Done!")

if __name__ == '__main__':
    asyncio.run(run())
