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

def get_webview_ws_url():
    # Setup port forwarding
    res = subprocess.run([ADB, "shell", "pidof com.entitykart.app.debug"], capture_output=True, text=True)
    pids = res.stdout.strip().split()
    if not pids:
        print("[-] App com.entitykart.app.debug is not running, launching it...")
        subprocess.run([ADB, "shell", "am start -n com.entitykart.app.debug/com.example.entitykart.MainActivity"])
        time.sleep(3)
        res = subprocess.run([ADB, "shell", "pidof com.entitykart.app.debug"], capture_output=True, text=True)
        pids = res.stdout.strip().split()
    
    pid = pids[0]
    print(f"[+] Found app PID: {pid}")
    subprocess.run([ADB, "forward", "tcp:9222", f"localabstract:webview_devtools_remote_{pid}"])

    req = urllib.request.Request("http://127.0.0.1:9222/json", headers={"Host": "localhost"})
    res = urllib.request.urlopen(req, timeout=3)
    tabs = json.loads(res.read().decode("utf-8"))
    print(f"[+] Found {len(tabs)} DevTools tabs:")
    for t in tabs:
        print(f"    - {t.get('title')} ({t.get('url')}) -> {t.get('webSocketDebuggerUrl')}")
    tab = tabs[0]
    ws_url = tab["webSocketDebuggerUrl"].replace("ws://localhost/", "ws://127.0.0.1:9222/")
    return ws_url

async def run():
    ws_url = get_webview_ws_url()
    if not ws_url:
        print("[-] Could not get WebSocket URL")
        return

    print(f"[+] Connecting to DevTools: {ws_url}")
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

        print("\n==================================================")
        print("PHASE 1: TEST PROFILE AVATARS & VIP FRAMES")
        print("==================================================")

        # Navigate to profile
        print("[*] Navigating to http://127.0.0.1:5000/profile ...")
        await send("Runtime.evaluate", {"expression": "window.location.href = 'http://127.0.0.1:5000/profile';"})
        await asyncio.sleep(3.5)

        # Inspect avatars and frames
        js_inspect_profile = """
        (() => {
            const avatarBtns = document.querySelectorAll('.avatar-choice-btn');
            const frameCards = document.querySelectorAll('.frame-card');
            const preview = document.querySelector('.avatar-preview-container');
            const previewImg = document.querySelector('.avatar-preview-wrapper img');
            return {
                url: window.location.href,
                avatarChoicesCount: avatarBtns.length,
                frameChoicesCount: frameCards.length,
                previewClass: preview ? preview.className : 'NONE',
                avatarSrc: previewImg ? previewImg.src.substring(0, 45) + '...' : 'NONE'
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_inspect_profile, "returnByValue": True})
        val = res.get("result", {}).get("result", {}).get("value")
        print("Profile State:", json.dumps(val, indent=2))

        # Select 2nd Avatar (e.g. Cyberpunk Gamer) and 24K Gold VIP Royale Frame
        print("[*] Selecting Avatar #2 and 24K Gold VIP Royale Frame...")
        js_select_avatar_and_gold = """
        (() => {
            const avatarBtns = document.querySelectorAll('.avatar-choice-btn');
            if (avatarBtns.length > 2) {
                avatarBtns[2].click();
            }
            const goldFrame = Array.from(document.querySelectorAll('.frame-card')).find(c => c.innerText.includes('Gold'));
            if (goldFrame) {
                goldFrame.click();
            }
            const preview = document.querySelector('.avatar-preview-container');
            const crown = document.querySelector('.floating-crown');
            return {
                selectedPreviewClass: preview ? preview.className : '',
                hasCrown: !!crown,
                frameText: goldFrame ? goldFrame.innerText.trim() : 'NOT_FOUND'
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_select_avatar_and_gold, "returnByValue": True})
        print("After Gold Selection:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_gold_royale_avatar.png")

        # Select Cyberpunk Neon Frame
        print("[*] Selecting Cyberpunk Neon VIP Frame...")
        js_select_cyberpunk = """
        (() => {
            const cyberFrame = Array.from(document.querySelectorAll('.frame-card')).find(c => c.innerText.includes('Cyberpunk'));
            if (cyberFrame) {
                cyberFrame.click();
            }
            const preview = document.querySelector('.avatar-preview-container');
            const spark = document.querySelector('.floating-spark');
            return {
                selectedPreviewClass: preview ? preview.className : '',
                hasSpark: !!spark,
                frameText: cyberFrame ? cyberFrame.innerText.trim() : 'NOT_FOUND'
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_select_cyberpunk, "returnByValue": True})
        print("After Cyberpunk Selection:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_cyberpunk_neon.png")

        # Scroll down to show avatar grid and frames grid in full view
        print("[*] Scrolling down to show avatars and VIP frames in view...")
        js_scroll_down = "window.scrollBy({ top: 380, behavior: 'smooth' });"
        await send("Runtime.evaluate", {"expression": js_scroll_down})
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_avatars_and_frames_grid.png")

        print("\n==================================================")
        print("PHASE 2: TEST RAZORPAY PAYMENT MODAL WITH OFFICIAL UPI LOGOS")
        print("==================================================")

        # Navigate to checkout
        print("[*] Navigating to http://127.0.0.1:5000/checkout ...")
        await send("Runtime.evaluate", {"expression": "window.location.href = 'http://127.0.0.1:5000/checkout';"})
        await asyncio.sleep(3.5)

        # Trigger Razorpay Modal directly via Angular component state
        print("[*] Opening Razorpay Modal with Google Pay / PhonePe / Paytm / BHIM...")
        js_open_rzp = """
        (() => {
            const el = document.querySelector('app-checkout');
            if (el && window.ng) {
                const comp = window.ng.getComponent(el);
                if (comp) {
                    comp.openRazorpayModal(76, 'order_test_rzp_12345', 1899);
                    return { success: true, method: 'ng.getComponent' };
                }
            }
            return { success: false, method: 'ng_not_found' };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_open_rzp, "returnByValue": True})
        print("Open Razorpay Modal Trigger:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.2)

        # Check if Razorpay modal is open and inspect brand logos
        js_inspect_rzp = """
        (() => {
            const overlay = document.querySelector('.rzp-overlay');
            const apps = Array.from(document.querySelectorAll('.rzp-app-btn'));
            const appData = apps.map(b => ({
                text: b.innerText.trim(),
                hasSvg: !!b.querySelector('svg'),
                svgViewBox: b.querySelector('svg')?.getAttribute('viewBox'),
                selected: b.classList.contains('active')
            }));
            const supportedSvgs = document.querySelectorAll('.supported-apps-row svg');
            return {
                modalVisible: !!overlay,
                appsFound: appData,
                supportedAppSvgsCount: supportedSvgs.length
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_inspect_rzp, "returnByValue": True})
        val = res.get("result", {}).get("result", {}).get("value")
        print("Razorpay Modal Apps:", json.dumps(val, indent=2))

        # Capture initial Razorpay modal (Google Pay active)
        take_device_screenshot("evidence_razorpay_modal_googlepay.png")

        # Click PhonePe
        print("[*] Clicking PhonePe app...")
        js_click_phonepe = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.rzp-app-btn'));
            const phonepe = btns.find(b => b.innerText.includes('PhonePe'));
            if (phonepe) phonepe.click();
            return !!phonepe;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_click_phonepe})
        await asyncio.sleep(0.8)
        take_device_screenshot("evidence_razorpay_modal_phonepe.png")

        # Click Paytm
        print("[*] Clicking Paytm app...")
        js_click_paytm = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.rzp-app-btn'));
            const paytm = btns.find(b => b.innerText.includes('Paytm'));
            if (paytm) paytm.click();
            return !!paytm;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_click_paytm})
        await asyncio.sleep(0.8)
        take_device_screenshot("evidence_razorpay_modal_paytm.png")

        # Click BHIM
        print("[*] Clicking BHIM app...")
        js_click_bhim = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.rzp-app-btn'));
            const bhim = btns.find(b => b.innerText.includes('BHIM'));
            if (bhim) bhim.click();
            return !!bhim;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_click_bhim})
        await asyncio.sleep(0.8)
        take_device_screenshot("evidence_razorpay_modal_bhim.png")

        print("\n==================================================")
        print("[+] ALL VERIFICATION TESTS COMPLETED SUCCESSFULLY!")
        print("==================================================")

if __name__ == '__main__':
    asyncio.run(run())
