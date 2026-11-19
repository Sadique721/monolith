import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"
ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

def take_device_screenshot(filename):
    out_path = os.path.join(ARTIFACTS_DIR, filename)
    tmp_device = f"/sdcard/{filename}"
    subprocess.run([ADB, "shell", f"screencap -p {tmp_device}"], check=True)
    subprocess.run([ADB, "pull", tmp_device, out_path], check=True)
    subprocess.run([ADB, "shell", f"rm {tmp_device}"], check=True)
    print(f"Captured: {out_path} ({os.path.getsize(out_path)} bytes)")
    return out_path

async def main():
    # 1. Get WebView tab from port 9224
    req = urllib.request.urlopen("http://127.0.0.1:9224/json")
    tabs = json.loads(req.read().decode("utf-8"))
    tab = tabs[0]
    ws_url = tab["webSocketDebuggerUrl"]
    print("Connecting to WebView DevTools:", ws_url)

    async with websockets.connect(ws_url) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp

        # 2. Reload page to fetch new JS/CSS
        print("Reloading WebView...")
        await send("Page.reload", {"ignoreCache": True})
        await asyncio.sleep(2.5)

        # 3. Check current user & profile URL
        eval_user = """
        (() => {
            const u = JSON.parse(localStorage.getItem('user') || '{}');
            const token = localStorage.getItem('token');
            const navAvatar = document.querySelector('.bottom-nav-avatar');
            const headerAvatar = document.querySelector('.avatar-img');
            return {
                name: u.name,
                email: u.email,
                profilePicURL: u.profilePicURL,
                hasNavAvatar: !!navAvatar,
                navAvatarSrc: navAvatar ? navAvatar.src : null,
                hasHeaderAvatar: !!headerAvatar,
                headerAvatarSrc: headerAvatar ? headerAvatar.src : null,
                currentUrl: window.location.href
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": eval_user, "returnByValue": True})
        print("User & Avatar state in App:", json.dumps(res["result"]["result"].get("value"), indent=2))

        # 4. Navigate to /profile to verify profile picture management UI
        print("Navigating to /profile in App...")
        await send("Runtime.evaluate", {
            "expression": "window.location.href = 'http://127.0.0.1:5000/profile'",
            "returnByValue": True
        })
        await asyncio.sleep(2.0)

        take_device_screenshot("app_profile_universal_view.png")

        # 5. Check profile page avatar element dimensions & styles
        eval_avatar_styles = """
        (() => {
            const mainImg = document.querySelector('.profile-avatar-img');
            const previewImg = document.querySelector('.preview-img');
            const bottomAvatar = document.querySelector('.bottom-nav-avatar');
            const getInfo = (el) => {
                if (!el) return null;
                const cs = window.getComputedStyle(el);
                const rect = el.getBoundingClientRect();
                return {
                    width: rect.width,
                    height: rect.height,
                    objectFit: cs.objectFit,
                    objectPosition: cs.objectPosition,
                    borderRadius: cs.borderRadius,
                    aspectRatio: cs.aspectRatio
                };
            };
            return {
                profileAvatar: getInfo(mainImg),
                previewAvatar: getInfo(previewImg),
                bottomNavAvatar: getInfo(bottomAvatar)
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": eval_avatar_styles, "returnByValue": True})
        print("Computed Avatar Styles in App:", json.dumps(res["result"]["result"].get("value"), indent=2))

        # 6. Now navigate back to /checkout to verify compact payment modals
        print("Navigating to /checkout in App...")
        await send("Runtime.evaluate", {
            "expression": "window.location.href = 'http://127.0.0.1:5000/checkout?buyNowProductId=1&qty=1'",
            "returnByValue": True
        })
        await asyncio.sleep(2.0)

        # 7. Open Holographic Card Modal
        print("Triggering Holographic Card Modal...")
        open_card = """
        (() => {
            const comp = ng.getComponent(document.querySelector('app-checkout'));
            if (comp) {
                comp.selectedPaymentMethod = 'CARD';
                comp.showCardModal = true;
                return { found: true, showCardModal: comp.showCardModal };
            }
            return { found: false };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": open_card, "returnByValue": True})
        print("Open Card Modal result:", res["result"]["result"].get("value"))
        await asyncio.sleep(1.0)

        # Check modal height & visibility
        eval_card_modal = """
        (() => {
            const modal = document.querySelector('.card-payment-modal');
            const backdrop = document.querySelector('.card-modal-backdrop');
            const payBtn = document.querySelector('.btn-pay-now');
            const cancelBtn = document.querySelector('.btn-cancel-modal');
            if (!modal) return { found: false };
            const cs = window.getComputedStyle(modal);
            const rect = modal.getBoundingClientRect();
            return {
                found: true,
                computedMaxHeight: cs.maxHeight,
                height: rect.height,
                width: rect.width,
                top: rect.top,
                bottom: rect.bottom,
                windowHeight: window.innerHeight,
                payBtnVisible: payBtn ? payBtn.getBoundingClientRect().height > 0 : false,
                cancelBtnVisible: cancelBtn ? cancelBtn.getBoundingClientRect().height > 0 : false
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": eval_card_modal, "returnByValue": True})
        print("Card Modal Dimensions:", json.dumps(res["result"]["result"].get("value"), indent=2))
        take_device_screenshot("app_card_modal_compact_perfect.png")

        # 8. Open Instant UPI QR Modal
        print("Triggering Instant UPI QR Modal...")
        open_upi = """
        (() => {
            const comp = ng.getComponent(document.querySelector('app-checkout'));
            if (comp) {
                comp.showCardModal = false;
                comp.selectedPaymentMethod = 'UPI';
                comp.showUpiModal = true;
                return { found: true, showUpiModal: comp.showUpiModal };
            }
            return { found: false };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": open_upi, "returnByValue": True})
        print("Open UPI Modal result:", res["result"]["result"].get("value"))
        await asyncio.sleep(1.0)

        eval_upi_modal = """
        (() => {
            const modal = document.querySelector('.upi-payment-modal');
            if (!modal) return { found: false };
            const cs = window.getComputedStyle(modal);
            const rect = modal.getBoundingClientRect();
            const verifyBtn = document.querySelector('.btn-verify-upi');
            const cancelBtn = document.querySelector('.btn-cancel-upi');
            return {
                found: true,
                computedMaxHeight: cs.maxHeight,
                height: rect.height,
                width: rect.width,
                top: rect.top,
                bottom: rect.bottom,
                windowHeight: window.innerHeight,
                verifyBtnVisible: verifyBtn ? verifyBtn.getBoundingClientRect().height > 0 : false,
                cancelBtnVisible: cancelBtn ? cancelBtn.getBoundingClientRect().height > 0 : false
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": eval_upi_modal, "returnByValue": True})
        print("UPI Modal Dimensions:", json.dumps(res["result"]["result"].get("value"), indent=2))
        take_device_screenshot("app_upi_modal_compact_perfect.png")

if __name__ == '__main__':
    asyncio.run(main())
