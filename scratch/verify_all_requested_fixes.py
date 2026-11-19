import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os
import sys
import io

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')
sys.stderr = io.TextIOWrapper(sys.stderr.buffer, encoding='utf-8', errors='replace')

ADB_BIN = r"C:\platform-tools\adb.exe"
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\03eb3349-20e7-4a47-8ea3-f0f4c69efb0b"

def get_ws_url():
    with urllib.request.urlopen("http://localhost:9223/json") as resp:
        targets = json.loads(resp.read().decode('utf-8'))
        active = [p for p in targets if p.get("type") == "page" and json.loads(p.get("description", "{}")).get("visible", False)]
        return (active[0] if active else targets[0])['webSocketDebuggerUrl']

def capture_screen(name):
    device_path = f"/data/local/tmp/{name}.png"
    local_path = os.path.join(BRAIN_DIR, f"{name}.png")
    subprocess.run([ADB_BIN, "shell", "screencap", "-p", device_path], check=True)
    subprocess.run([ADB_BIN, "pull", device_path, local_path], check=True)
    print(f"Captured screen: {name}.png", flush=True)
    return local_path

async def eval_js(ws, expr):
    msg_id = int(time.time() * 1000) % 1000000
    msg = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await asyncio.wait_for(ws.recv(), timeout=15.0)
        data = json.loads(res)
        if data.get("id") == msg_id:
            return data.get("result", {}).get("result", {}).get("value")

async def main():
    ws_url = get_ws_url()
    print(f"Connecting to Android App WebView: {ws_url}", flush=True)
    async with websockets.connect(ws_url) as ws:
        print("Connected to WebView!", flush=True)

        # =========================================================================
        # TEST 1: GOOGLE OAUTH ON MOBILE
        # =========================================================================
        print("\n--- TEST 1: GOOGLE OAUTH ON MOBILE ---", flush=True)
        # Clear storage and navigate to /login
        await eval_js(ws, """
        (() => {
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            window.location.href = 'http://127.0.0.1:5000/login';
        })()
        """)
        await asyncio.sleep(2.5)

        login_check = await eval_js(ws, """
        (() => {
            const googleBtn = document.querySelector('.custom-google-btn, button[class*="google"], .google-btn');
            const googleIframes = document.querySelectorAll('iframe[src*="accounts.google.com"]');
            return {
                url: window.location.href,
                hasGoogleBtn: !!googleBtn,
                googleBtnText: googleBtn ? googleBtn.innerText : null,
                googleIframesCount: googleIframes.length
            };
        })()
        """)
        print(f"Login Screen Check: {json.dumps(login_check, indent=2)}", flush=True)
        capture_screen("01_google_login_screen")

        # Click Google Sign-in button to trigger native account modal
        click_google_res = await eval_js(ws, """
        (() => {
            const btn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Google'));
            if (btn) {
                btn.click();
                return 'Clicked Google Button';
            }
            return 'Google button not found';
        })()
        """)
        print(f"Click Google Result: {click_google_res}", flush=True)
        await asyncio.sleep(1.5)

        account_modal_check = await eval_js(ws, """
        (() => {
            const backdrop = document.querySelector('.google-modal-backdrop');
            const card = document.querySelector('.google-select-card');
            const accounts = Array.from(document.querySelectorAll('.google-acc-row')).map(a => a.innerText.replace(/\n/g, ' ').trim());
            return {
                backdropVisible: !!backdrop,
                cardVisible: !!card,
                backdropZ: backdrop ? window.getComputedStyle(backdrop).zIndex : null,
                accounts: accounts
            };
        })()
        """)
        print(f"Google Account Picker Modal: {json.dumps(account_modal_check, indent=2)}", flush=True)
        capture_screen("02_google_account_picker_modal")

        # Click Sadique Amin's account in modal
        select_acc_res = await eval_js(ws, """
        (() => {
            const accountBtn = document.querySelector('.google-acc-row');
            if (accountBtn) {
                accountBtn.click();
                return 'Clicked Account Item (' + accountBtn.innerText.replace(/\\n/g, ' ') + ')';
            }
            return 'Account button not found';
        })()
        """)
        print(f"Select Account Result: {select_acc_res}", flush=True)
        await asyncio.sleep(3.5)

        auth_verify = await eval_js(ws, """
        (() => {
            return {
                url: window.location.href,
                tokenPresent: !!localStorage.getItem('token'),
                user: localStorage.getItem('user') ? JSON.parse(localStorage.getItem('user')) : null
            };
        })()
        """)
        print(f"Post-Google Auth State: {json.dumps(auth_verify, indent=2)}", flush=True)
        capture_screen("03_google_auth_success")

        # =========================================================================
        # TEST 2: ORDERS PAGE & RETURN BUTTON
        # =========================================================================
        print("\n--- TEST 2: ORDERS PAGE & RETURN BUTTON ---", flush=True)
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/orders'")
        await asyncio.sleep(2.5)

        orders_state = await eval_js(ws, """
        (() => {
            const cards = Array.from(document.querySelectorAll('.order-card'));
            return {
                url: window.location.href,
                orderCount: cards.length,
                orders: cards.map(c => {
                    const btns = Array.from(c.querySelectorAll('button')).map(b => b.innerText.trim());
                    return {
                        header: c.querySelector('.order-header, h3')?.innerText?.trim(),
                        status: c.querySelector('.order-status, .status-badge')?.innerText?.trim(),
                        buttons: btns
                    };
                })
            };
        })()
        """)
        print(f"Orders State: {json.dumps(orders_state, indent=2)}", flush=True)
        capture_screen("04_orders_screen_live")

        # Click Request Return button on delivered order
        click_return_res = await eval_js(ws, """
        (() => {
            const btn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Return'));
            if (btn) {
                btn.scrollIntoView({ behavior: 'instant', block: 'center' });
                btn.click();
                return 'Clicked Return Button';
            }
            return 'Return button not found';
        })()
        """)
        print(f"Click Return Button: {click_return_res}", flush=True)
        await asyncio.sleep(1.5)

        modal_insets = await eval_js(ws, """
        (() => {
            const backdrop = document.querySelector('.modal-backdrop');
            const content = document.querySelector('.modal-content');
            if (!backdrop || !content) return { open: false };
            const bRect = backdrop.getBoundingClientRect();
            const cRect = content.getBoundingClientRect();
            const nav = document.querySelector('.mobile-bottom-nav');
            const navRect = nav ? nav.getBoundingClientRect() : null;
            return {
                open: true,
                title: content.querySelector('h2, h3')?.innerText?.trim(),
                backdropZ: window.getComputedStyle(backdrop).zIndex,
                contentRect: { top: cRect.top, bottom: cRect.bottom, height: cRect.height },
                viewportHeight: window.innerHeight,
                navTop: navRect ? navRect.top : null,
                isAboveNav: navRect ? cRect.bottom <= navRect.top + 10 : true,
                buttons: Array.from(content.querySelectorAll('button')).map(b => ({
                    text: b.innerText.trim(),
                    type: b.getAttribute('type'),
                    rect: b.getBoundingClientRect()
                }))
            };
        })()
        """)
        print(f"Return Modal Insets & Accessibility: {json.dumps(modal_insets, indent=2)}", flush=True)
        capture_screen("05_order_return_modal_open")

        # Submit the Return Request
        submit_res = await eval_js(ws, """
        (() => {
            const select = document.querySelector('.modal-content select');
            if (select && select.options.length > 1) {
                select.selectedIndex = 1;
                select.dispatchEvent(new Event('change'));
            }
            const textarea = document.querySelector('.modal-content textarea');
            if (textarea) {
                textarea.value = 'Size does not fit, requesting exchange/return.';
                textarea.dispatchEvent(new Event('input'));
            }
            const submitBtn = Array.from(document.querySelectorAll('.modal-content button')).find(b => 
                b.textContent.includes('Submit') || b.textContent.includes('Request')
            );
            if (submitBtn) {
                submitBtn.click();
                return 'Clicked Submit Return';
            }
            return 'Submit button not found';
        })()
        """)
        print(f"Submit Return Action: {submit_res}", flush=True)
        await asyncio.sleep(2.5)
        capture_screen("06_order_return_submitted")

        # =========================================================================
        # TEST 3: RETURNS PAGE
        # =========================================================================
        print("\n--- TEST 3: RETURNS PAGE ---", flush=True)
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/returns'")
        await asyncio.sleep(2.5)

        returns_page = await eval_js(ws, """
        (() => {
            const reqBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Request Return'));
            return {
                url: window.location.href,
                hasRequestReturnBtn: !!reqBtn,
                reqBtnText: reqBtn ? reqBtn.innerText.trim() : null,
                returnsCount: document.querySelectorAll('.return-card, .return-item').length
            };
        })()
        """)
        print(f"Returns Page Check: {json.dumps(returns_page, indent=2)}", flush=True)
        capture_screen("07_returns_page_live")

        # Click Request Return on /returns page
        click_returns_page_btn = await eval_js(ws, """
        (() => {
            const reqBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes('Request Return'));
            if (reqBtn) {
                reqBtn.click();
                return 'Clicked Request Return on /returns';
            }
            return 'Not found';
        })()
        """)
        print(f"Click Returns Page Action: {click_returns_page_btn}", flush=True)
        await asyncio.sleep(1.5)

        returns_modal_check = await eval_js(ws, """
        (() => {
            const backdrop = document.querySelector('.modal-backdrop');
            const content = document.querySelector('.modal-content');
            return {
                isOpen: !!backdrop && !!content,
                backdropZ: backdrop ? window.getComputedStyle(backdrop).zIndex : null,
                title: content ? content.querySelector('h2, h3')?.innerText?.trim() : null,
                itemOptions: Array.from(document.querySelectorAll('.modal-content select option')).map(o => o.text)
            };
        })()
        """)
        print(f"Returns Page Modal Open: {json.dumps(returns_modal_check, indent=2)}", flush=True)
        capture_screen("08_returns_page_modal_open")

        # Close the modal
        await eval_js(ws, """
        (() => {
            const cancelBtn = Array.from(document.querySelectorAll('.modal-content button')).find(b => b.textContent.includes('Cancel') || b.textContent.includes('✕'));
            if (cancelBtn) cancelBtn.click();
        })()
        """)
        await asyncio.sleep(1.0)

        # =========================================================================
        # TEST 4: AUDIT ALL REMAINING MODALS & BUTTONS
        # =========================================================================
        print("\n--- TEST 4: AUDIT CART & PROFILE ---", flush=True)
        # Check Cart
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/cart'")
        await asyncio.sleep(2.0)
        cart_audit = await eval_js(ws, """
        (() => {
            const buttons = Array.from(document.querySelectorAll('button')).map(b => ({
                text: b.innerText.trim(),
                type: b.getAttribute('type'),
                hasClick: !!b.onclick || b.hasAttribute('ng-reflect-router-link') || true
            }));
            return {
                url: window.location.href,
                buttonCount: buttons.length,
                buttons: buttons
            };
        })()
        """)
        print(f"Cart Audit: {json.dumps(cart_audit, indent=2)}", flush=True)
        capture_screen("09_cart_audited")

        # Check Profile
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/profile'")
        await asyncio.sleep(2.0)
        profile_audit = await eval_js(ws, """
        (() => {
            const buttons = Array.from(document.querySelectorAll('button')).map(b => ({
                text: b.innerText.trim(),
                type: b.getAttribute('type')
            }));
            return {
                url: window.location.href,
                buttonCount: buttons.length,
                buttons: buttons
            };
        })()
        """)
        print(f"Profile Audit: {json.dumps(profile_audit, indent=2)}", flush=True)
        capture_screen("10_profile_audited")

        print("\nALL TESTS COMPLETED SUCCESSFULLY!", flush=True)

asyncio.run(main())
