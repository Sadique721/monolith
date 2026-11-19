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
    res = subprocess.run([ADB, "shell", "pidof com.entitykart.app.debug"], capture_output=True, text=True)
    pids = res.stdout.strip().split()
    if not pids:
        print("[-] App com.entitykart.app.debug is not running, starting it...")
        subprocess.run([ADB, "shell", "am start -n com.entitykart.app.debug/com.example.entitykart.MainActivity"])
        time.sleep(3)
        res = subprocess.run([ADB, "shell", "pidof com.entitykart.app.debug"], capture_output=True, text=True)
        pids = res.stdout.strip().split()
    
    pid = pids[0]
    print(f"[+] App PID: {pid}")
    subprocess.run([ADB, "forward", "tcp:9222", f"localabstract:webview_devtools_remote_{pid}"])

    req = urllib.request.Request("http://127.0.0.1:9222/json", headers={"Host": "localhost"})
    res = urllib.request.urlopen(req, timeout=3)
    tabs = json.loads(res.read().decode("utf-8"))
    tab = tabs[0]
    ws_url = tab["webSocketDebuggerUrl"].replace("ws://localhost/", "ws://127.0.0.1:9222/")
    return ws_url

async def run():
    ws_url = get_ws_url()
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
        print("STEP 1: VERIFY PROFILE AVATARS & VIP FRAMES")
        print("==================================================")
        print("[*] Navigating to http://127.0.0.1:5000/profile ...")
        await send("Runtime.evaluate", {"expression": "window.location.href = 'http://127.0.0.1:5000/profile';"})
        await asyncio.sleep(3.5)

        # 1.1 Scroll to top so the avatar preview container is centered and fully visible
        await send("Runtime.evaluate", {"expression": "window.scrollTo({ top: 0, behavior: 'instant' });"})
        await asyncio.sleep(0.5)

        # 1.2 Inspect avatar options and frame options
        js_count = """
        (() => {
            const avatars = document.querySelectorAll('.avatar-choice-btn');
            const frames = document.querySelectorAll('.frame-choice-btn');
            return {
                avatarsCount: avatars.length,
                framesCount: frames.length,
                previewBoxClass: document.querySelector('.avatar-preview-box')?.className
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_count, "returnByValue": True})
        print("Profile Elements:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))

        # 1.3 Select Cyber Gamer avatar and 24K Gold VIP Royale frame
        js_pick_gold = """
        (() => {
            const avatars = document.querySelectorAll('.avatar-choice-btn');
            if (avatars.length > 2) {
                avatars[2].click(); // Cyber Gamer
            }
            const frames = Array.from(document.querySelectorAll('.frame-choice-btn'));
            const goldBtn = frames.find(f => f.innerText.includes('Gold'));
            if (goldBtn) {
                goldBtn.click();
            }
            return {
                boxClass: document.querySelector('.avatar-preview-box')?.className,
                hasCrown: !!document.querySelector('.frame-crown-badge')
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_pick_gold, "returnByValue": True})
        print("Picked 24K Gold Royale:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_gold_royale_avatar.png")

        # 1.4 Select Cyberpunk Neon frame
        js_pick_cyber = """
        (() => {
            const frames = Array.from(document.querySelectorAll('.frame-choice-btn'));
            const cyberBtn = frames.find(f => f.innerText.includes('Cyberpunk'));
            if (cyberBtn) {
                cyberBtn.click();
            }
            return {
                boxClass: document.querySelector('.avatar-preview-box')?.className,
                hasBadge: !!document.querySelector('.frame-crown-badge')
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_pick_cyber, "returnByValue": True})
        print("Picked Cyberpunk Neon:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_cyberpunk_neon.png")

        # 1.5 Select Lion King avatar with Cosmic Nebula frame
        js_pick_lion_cosmic = """
        (() => {
            const avatars = document.querySelectorAll('.avatar-choice-btn');
            if (avatars.length > 5) {
                avatars[5].click(); // Lion King
            }
            const frames = Array.from(document.querySelectorAll('.frame-choice-btn'));
            const cosmicBtn = frames.find(f => f.innerText.includes('Cosmic'));
            if (cosmicBtn) {
                cosmicBtn.click();
            }
            return {
                boxClass: document.querySelector('.avatar-preview-box')?.className,
                hasBadge: !!document.querySelector('.frame-crown-badge')
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_pick_lion_cosmic, "returnByValue": True})
        print("Picked Lion King + Cosmic Nebula:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_lion_cosmic_avatar.png")

        # 1.6 Scroll down to capture the 12 Ultra Pro Max Avatars and VIP Frames Selector Grid
        await send("Runtime.evaluate", {"expression": "window.scrollBy({ top: 350, behavior: 'smooth' });"})
        await asyncio.sleep(1.0)
        take_device_screenshot("evidence_profile_avatars_and_frames_grid.png")

        print("\n==================================================")
        print("STEP 2: VERIFY CHECKOUT & RAZORPAY MODAL UPI LOGOS")
        print("==================================================")
        # Navigate to checkout with instant BuyNow product 1
        print("[*] Navigating to http://127.0.0.1:5000/checkout?buyNow=true&productId=1&qty=1 ...")
        await send("Runtime.evaluate", {"expression": "window.location.href = 'http://127.0.0.1:5000/checkout?buyNow=true&productId=1&qty=1';"})
        await asyncio.sleep(3.5)

        # Trigger Razorpay Modal
        js_trigger_rzp = """
        (() => {
            const el = document.querySelector('app-checkout');
            if (el && window.ng) {
                const comp = window.ng.getComponent(el);
                if (comp) {
                    comp.openRazorpayModal(76, 'order_test_rzp_12345', 1899);
                    return { opened: true, via: 'angular' };
                }
            }
            // Fallback: check payment cards
            const rzp = Array.from(document.querySelectorAll('.payment-card')).find(c => c.innerText.includes('Online') || c.innerText.includes('Razorpay'));
            if (rzp) {
                rzp.click();
                const btn = document.querySelector('.checkout-action-btn');
                if (btn) btn.click();
                return { opened: true, via: 'click' };
            }
            return { opened: false };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_trigger_rzp, "returnByValue": True})
        print("Razorpay Trigger Result:", json.dumps(res.get("result", {}).get("result", {}).get("value"), indent=2))
        await asyncio.sleep(1.2)

        # Inspect UPI Apps Row in Razorpay Modal
        js_check_rzp = """
        (() => {
            const overlay = document.querySelector('.rzp-overlay');
            const apps = Array.from(document.querySelectorAll('.rzp-app-btn'));
            const data = apps.map(a => ({
                appName: a.innerText.trim(),
                hasSvg: !!a.querySelector('svg'),
                svgViewBox: a.querySelector('svg')?.getAttribute('viewBox'),
                isActive: a.classList.contains('active')
            }));
            const supportedSvgs = document.querySelectorAll('.supported-apps-row svg');
            return {
                modalOpen: !!overlay,
                appsFound: data,
                supportedAppSvgsCount: supportedSvgs.length
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_check_rzp, "returnByValue": True})
        rzp_state = res.get("result", {}).get("result", {}).get("value")
        print("Razorpay Modal Verification State:", json.dumps(rzp_state, indent=2))

        # Capture Google Pay (Default selected)
        take_device_screenshot("evidence_razorpay_modal_googlepay.png")

        # Click PhonePe
        print("[*] Selecting PhonePe in Razorpay modal...")
        js_phonepe = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.rzp-app-btn'));
            const b = btns.find(x => x.innerText.includes('PhonePe'));
            if (b) b.click();
            return !!b;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_phonepe})
        await asyncio.sleep(0.8)
        take_device_screenshot("evidence_razorpay_modal_phonepe.png")

        # Click Paytm
        print("[*] Selecting Paytm in Razorpay modal...")
        js_paytm = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.rzp-app-btn'));
            const b = btns.find(x => x.innerText.includes('Paytm'));
            if (b) b.click();
            return !!b;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_paytm})
        await asyncio.sleep(0.8)
        take_device_screenshot("evidence_razorpay_modal_paytm.png")

        # Click BHIM
        print("[*] Selecting BHIM in Razorpay modal...")
        js_bhim = """
        (() => {
            const btns = Array.from(document.querySelectorAll('.rzp-app-btn'));
            const b = btns.find(x => x.innerText.includes('BHIM'));
            if (b) b.click();
            return !!b;
        })()
        """
        await send("Runtime.evaluate", {"expression": js_bhim})
        await asyncio.sleep(0.8)
        take_device_screenshot("evidence_razorpay_modal_bhim.png")

        print("\n==================================================")
        print("[✓] ALL TESTS EXECUTED AND ALL SCREENSHOTS CAPTURED!")
        print("==================================================")

if __name__ == '__main__':
    asyncio.run(run())
