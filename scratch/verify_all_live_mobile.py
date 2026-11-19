import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os
import sys

sys.stdout.reconfigure(encoding='utf-8', errors='replace')
sys.stderr.reconfigure(encoding='utf-8', errors='replace')

ADB = r"C:\platform-tools\adb.exe"
DEVICE = "192.168.1.35:5555"
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\a25d3e9f-8050-497a-8086-3b58b7d21386"
os.makedirs(BRAIN_DIR, exist_ok=True)

def take_screenshot(name):
    dev_path = f"/data/local/tmp/{name}.png"
    local_path = os.path.join(BRAIN_DIR, f"{name}.png")
    subprocess.run([ADB, "-s", DEVICE, "shell", "screencap", "-p", dev_path], capture_output=True)
    subprocess.run([ADB, "-s", DEVICE, "pull", dev_path, local_path], capture_output=True)
    subprocess.run([ADB, "-s", DEVICE, "shell", "rm", "-f", dev_path], capture_output=True)
    sz = os.path.getsize(local_path) if os.path.exists(local_path) else 0
    print(f"  [📸 Screenshot] {name}.png ({sz} bytes)")
    return local_path

def get_admin_session():
    data = json.dumps({'email': 'entitykart@gmail.com', 'password': 'Amin@123'}).encode()
    req = urllib.request.Request('http://127.0.0.1:5000/api/users/login', data=data, headers={'Content-Type': 'application/json'})
    with urllib.request.urlopen(req, timeout=5) as res:
        return json.loads(res.read().decode())

def get_webview_ws_url():
    req = urllib.request.Request("http://127.0.0.1:9223/json", headers={"Host": "localhost"})
    with urllib.request.urlopen(req, timeout=5) as r:
        targets = json.loads(r.read().decode())
        for t in targets:
            if t.get('type') == 'page':
                return t.get('webSocketDebuggerUrl').replace('ws://localhost/', 'ws://127.0.0.1:9223/')
        return targets[0].get('webSocketDebuggerUrl').replace('ws://localhost/', 'ws://127.0.0.1:9223/')

async def main():
    print("==================================================================")
    print("🚀 ENTITYKART MOBILE LIVE SYSTEM & FEATURE VERIFICATION")
    print("==================================================================")

    # 1. Check HTTP Endpoints directly from phone
    print("\n--- 1. BACKEND & GATEWAY NETWORK VERIFICATION ---")
    try:
        req = urllib.request.urlopen("http://127.0.0.1:5000/health", timeout=3)
        print(f"  ✓ Gateway Health (Port 5000): {req.read().decode().strip()}")
    except Exception as e:
        print(f"  ✗ Gateway Error: {e}")

    try:
        req = urllib.request.urlopen("http://127.0.0.1:5000/api/categories", timeout=3)
        cats = json.loads(req.read().decode())
        print(f"  ✓ Categories in Database: {len(cats)} categories active")
    except Exception as e:
        print(f"  ✗ Categories API Error: {e}")

    try:
        req = urllib.request.urlopen("http://127.0.0.1:5000/api/products?page=0&size=5", timeout=3)
        prods = json.loads(req.read().decode())
        print(f"  ✓ Products in Database: Total {prods.get('totalElements')} items, page 0 has {len(prods.get('content', []))} items")
    except Exception as e:
        print(f"  ✗ Products API Error: {e}")

    # Admin session login
    session = get_admin_session()
    print(f"  ✓ Admin Authenticated via API: {session.get('email')} (Role: {session.get('role')})")
    token_str = session['token']
    user_json = json.dumps({
        'userId': session['userId'],
        'id': session['userId'],
        'name': session['name'],
        'email': session['email'],
        'role': session['role'],
        'profilePicURL': session.get('profilePicURL', '')
    })

    # 2. Connect to Android WebView via CDP
    ws_url = get_webview_ws_url()
    print(f"\n[*] Connecting to Android WebView WebSocket: {ws_url}")
    
    async with websockets.connect(ws_url, max_size=25_000_000) as ws:
        msg_id = 0
        async def eval_js(code):
            nonlocal msg_id
            msg_id += 1
            cmd = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": code, "returnByValue": True, "awaitPromise": True}}
            await ws.send(json.dumps(cmd))
            while True:
                resp = json.loads(await asyncio.wait_for(ws.recv(), timeout=15))
                if resp.get("id") == msg_id:
                    return resp.get("result", {}).get("result", {}).get("value")

        print("\n--- 2. INJECTING AUTHENTICATED SESSION INTO MOBILE APP ---")
        await eval_js(f"""
            localStorage.setItem('token', '{token_str}');
            localStorage.setItem('user', JSON.stringify({user_json}));
            window.location.href = 'http://127.0.0.1:5000/';
        """)
        await asyncio.sleep(3)
        take_screenshot("live_01_authenticated_home")

        print("\n--- 3. VERIFYING NOTIFICATION BELL & POPUP MODAL ---")
        # Click the bell icon in header
        bell_status = await eval_js("""
        (() => {
            const bell = document.querySelector('.notification-bell-btn, .bell-btn, button[title*=\"Notification\"], i.fa-bell')?.closest('button') 
                      || document.querySelector('.bell-icon-wrapper button, .bell-wrapper button');
            if (bell) {
                bell.click();
                return 'Clicked Bell Icon in Mobile Header';
            }
            return 'Bell button not found directly. Found buttons: ' + Array.from(document.querySelectorAll('button')).map(b => b.className).slice(0, 5).join(', ');
        })()
        """)
        print(f"  Bell Action: {bell_status}")
        await asyncio.sleep(1.5)
        take_screenshot("live_02_bell_dropdown")

        bell_items = await eval_js("""
        (() => {
            const items = document.querySelectorAll('.notification-item, .notif-row, .notif-card');
            const panel = document.querySelector('.notification-dropdown, .notif-panel');
            return {
                panelVisible: !!panel,
                itemsCount: items.length
            };
        })()
        """)
        print("  Notification Dropdown State:", json.dumps(bell_items, indent=4))

        print("\n--- 4. VERIFYING PROFILE PAGE, AVATARS & VIP FRAMES ---")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/profile';")
        await asyncio.sleep(3)
        profile_info = await eval_js("""
        (() => {
            const avatarBtns = document.querySelectorAll('.avatar-choice-btn, .avatar-option');
            const frameCards = document.querySelectorAll('.frame-card, .vip-frame');
            const preview = document.querySelector('.avatar-preview-container, .profile-avatar-preview');
            const userName = document.querySelector('.profile-name, h2, h3')?.innerText;
            return {
                avatarChoicesCount: avatarBtns.length,
                frameChoicesCount: frameCards.length,
                hasPreviewContainer: !!preview,
                userName: userName
            };
        })()
        """)
        print("  Profile State:", json.dumps(profile_info, indent=4))
        take_screenshot("live_03_profile_avatars_and_frames")

        print("\n--- 5. VERIFYING CHECKOUT MODAL & REAL-TIME PAYMENT OPTIONS ---")
        # First ensure a product is in the cart or use Buy Now
        await eval_js("window.location.href = 'http://127.0.0.1:5000/checkout?buyNow=1&productId=512&qty=1';")
        await asyncio.sleep(3)
        checkout_info = await eval_js("""
        (() => {
            const addrList = document.querySelectorAll('.address-card, .shipping-address');
            const methods = Array.from(document.querySelectorAll('input[name=\"paymentMethod\"]')).map(m => m.value);
            const totalEl = document.querySelector('.order-total, .final-amount, .summary-row.total')?.innerText;
            return {
                addressCount: addrList.length,
                paymentMethodsAvailable: methods,
                orderTotal: totalEl
            };
        })()
        """)
        print("  Checkout State:", json.dumps(checkout_info, indent=4))
        take_screenshot("live_04_checkout_options")

        # Test Card Modal Trigger
        print("  [*] Triggering Card Modal on device...")
        await eval_js("""
        (() => {
            const cardRadio = Array.from(document.querySelectorAll('input[name=\"paymentMethod\"]')).find(r => r.value === 'CARD')
                || Array.from(document.querySelectorAll('.payment-method-card')).find(c => c.innerText.includes('Card'));
            if (cardRadio) cardRadio.click();
            const btn = document.querySelector('.checkout-btn, button[class*=\"place-order\"]');
            if (btn) btn.click();
        })()
        """)
        await asyncio.sleep(1.5)
        card_modal_info = await eval_js("""
        (() => {
            const modal = document.querySelector('.card-payment-modal, .modal-backdrop, .modal');
            const autofillBtn = Array.from(document.querySelectorAll('button')).find(b => b.innerText.includes('Autofill') || b.innerText.includes('Sandbox'));
            return {
                modalVisible: !!modal,
                hasAutofillTestButton: !!autofillBtn
            };
        })()
        """)
        print("  Card Payment Modal State:", json.dumps(card_modal_info, indent=4))
        take_screenshot("live_05_card_payment_modal")

        # Test Razorpay Modal & Official UPI Icons
        print("  [*] Triggering Razorpay Modal & Official UPI Icons on device...")
        await eval_js("""
        (() => {
            // Close card modal if open
            const closeBtn = document.querySelector('.modal-close-btn, .close-btn, button[aria-label=\"Close\"]');
            if (closeBtn) closeBtn.click();
            
            const rzpRadio = Array.from(document.querySelectorAll('input[name=\"paymentMethod\"]')).find(r => r.value === 'RAZORPAY')
                || Array.from(document.querySelectorAll('.payment-method-card')).find(c => c.innerText.includes('Razorpay'));
            if (rzpRadio) rzpRadio.click();
            const btn = document.querySelector('.checkout-btn, button[class*=\"place-order\"]');
            if (btn) btn.click();
        })()
        """)
        await asyncio.sleep(2)
        rzp_info = await eval_js("""
        (() => {
            const modal = document.querySelector('.razorpay-native-modal, .rzp-modal, .modal');
            const upiIcons = Array.from(document.querySelectorAll('.rzp-upi-app, .upi-badge, .upi-app-option')).map(u => u.innerText.trim());
            const testAutofill = Array.from(document.querySelectorAll('button')).find(b => b.innerText.includes('Autofill') || b.innerText.includes('success@razorpay'));
            return {
                razorpayModalOpen: !!modal,
                upiAppsAvailable: upiIcons,
                hasTestAutofillUpi: !!testAutofill
            };
        })()
        """)
        print("  Razorpay Modal State:", json.dumps(rzp_info, indent=4))
        take_screenshot("live_06_razorpay_upi_modal")

        print("\n--- 6. VERIFYING ADMIN PORTAL & CATEGORY/PRODUCT CONTROLS ---")
        await eval_js("window.location.href = 'http://127.0.0.1:5000/admin?tab=overview';")
        await asyncio.sleep(3)
        admin_overview = await eval_js("""
        (() => {
            const tabs = Array.from(document.querySelectorAll('.admin-nav-item, .nav-tab, .tab-btn')).map(t => t.innerText.trim());
            const metricCards = document.querySelectorAll('.metric-card, .stat-card, .card');
            const stats = Array.from(metricCards).map(c => c.innerText.replace(/\n/g, ' ')).slice(0, 4);
            return {
                activeTabs: tabs,
                metricsCardsCount: metricCards.length,
                sampleStats: stats
            };
        })()
        """)
        print("  Admin Overview State:", json.dumps(admin_overview, indent=4))
        take_screenshot("live_07_admin_overview")

        # Test Category Management Tab
        await eval_js("window.location.href = 'http://127.0.0.1:5000/admin?tab=categories';")
        await asyncio.sleep(3)
        cat_info = await eval_js("""
        (() => {
            const catRows = document.querySelectorAll('.category-row, tr.cat-tr, .category-card');
            const editBtns = document.querySelectorAll('.edit-cat-btn, button[title*=\"Edit\"], button[class*=\"edit\"]');
            return {
                categoryRowsCount: catRows.length,
                editButtonsCount: editBtns.length
            };
        })()
        """)
        print("  Admin Categories State:", json.dumps(cat_info, indent=4))
        take_screenshot("live_08_admin_categories")

    print("\n==================================================================")
    print("🎉 ALL CHECKS COMPLETED ON PHYSICAL OPPO A78 5G MOBILE APP!")
    print("==================================================================")

if __name__ == "__main__":
    asyncio.run(main())
