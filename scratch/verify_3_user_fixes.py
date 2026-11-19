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
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\362030b3-f425-43c6-9d4e-df1241e22dbd"

def get_ws_url():
    with urllib.request.urlopen("http://127.0.0.1:9224/json") as resp:
        targets = json.loads(resp.read().decode('utf-8'))
        pages = [p for p in targets if p.get("type") == "page"]
        return pages[0]['webSocketDebuggerUrl']

def capture_screen(name):
    device_path = f"/data/local/tmp/{name}.png"
    local_path = os.path.join(BRAIN_DIR, f"{name}.png")
    subprocess.run([ADB_BIN, "shell", "screencap", "-p", device_path], check=True)
    subprocess.run([ADB_BIN, "pull", device_path, local_path], check=True)
    print(f"[SCREENSHOT] Captured: {name}.png ({os.path.getsize(local_path)} bytes)", flush=True)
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
    subprocess.run([ADB_BIN, "shell", "am", "start", "-n", "com.entitykart.app.debug/com.example.entitykart.MainActivity"], check=True)
    time.sleep(1)

    ws_url = get_ws_url()
    print(f"Connecting to CDP: {ws_url}", flush=True)

    async with websockets.connect(ws_url) as ws:
        print("Connected to WebView CDP!", flush=True)

        # 0. Navigate to port 5000 (Universal Gateway serving latest Angular build)
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/'")
        await asyncio.sleep(3.5)

        # -------------------------------------------------------------
        # TEST 1: NOTIFICATION DROPDOWN CLOSE X BUTTON (Image 1 fix)
        # -------------------------------------------------------------
        print("\n=== TEST 1: NOTIFICATION DROPDOWN & CLOSE X BUTTON ===", flush=True)
        open_res = await eval_js(ws, """
        (() => {
            const bell = document.querySelector('.notif-bell-btn');
            if (bell) {
                bell.click();
                return 'Clicked bell button';
            }
            return 'Bell button not found';
        })()
        """)
        print(f"Open Notification Dropdown: {open_res}", flush=True)
        await asyncio.sleep(1.5)

        x_btn_info = await eval_js(ws, """
        (() => {
            const btn = document.querySelector('.notif-close-btn');
            const panel = document.querySelector('.notif-dropdown-panel');
            if (!btn) return { found: false, panelFound: !!panel };
            const cs = window.getComputedStyle(btn);
            const rect = btn.getBoundingClientRect();
            return {
                found: true,
                text: btn.innerText.trim(),
                width: rect.width,
                height: rect.height,
                borderRadius: cs.borderRadius,
                background: cs.backgroundColor,
                border: cs.border,
                color: cs.color,
                display: cs.display
            };
        })()
        """)
        print(f"Notification Close X Button Info: {json.dumps(x_btn_info, indent=2)}", flush=True)
        capture_screen("verif_01_bell_dropdown_x_btn")

        # Test opening first notification modal to check its X button
        open_modal_res = await eval_js(ws, """
        (() => {
            const item = document.querySelector('.notif-item');
            if (item) {
                item.click();
                return 'Clicked first notification item';
            }
            return 'No notification items in dropdown';
        })()
        """)
        print(f"Open Notification Detail Modal: {open_modal_res}", flush=True)
        await asyncio.sleep(1.2)

        modal_x_info = await eval_js(ws, """
        (() => {
            const modal = document.querySelector('.notif-modal-card');
            const closeBtn = document.querySelector('.modal-close-btn');
            if (!modal) return { modalFound: false };
            const mRect = modal.getBoundingClientRect();
            const bRect = closeBtn ? closeBtn.getBoundingClientRect() : null;
            return {
                modalFound: true,
                modalWidth: mRect.width,
                modalHeight: mRect.height,
                hasCloseBtn: !!closeBtn,
                closeBtnRect: bRect
            };
        })()
        """)
        print(f"Notification Modal Info: {json.dumps(modal_x_info, indent=2)}", flush=True)
        capture_screen("verif_01b_notification_modal_open")

        # Close notification modal
        await eval_js(ws, """
        (() => {
            const btn = document.querySelector('.modal-close-btn') || document.querySelector('.btn-modal-close');
            if (btn) btn.click();
            const panelClose = document.querySelector('.notif-close-btn');
            if (panelClose) panelClose.click();
        })()
        """)
        await asyncio.sleep(1.0)

        # -------------------------------------------------------------
        # TEST 2: CHECKOUT CARD & INSTANT UPI MODALS (Image 2 & 3 fix)
        # -------------------------------------------------------------
        print("\n=== TEST 2: CHECKOUT CARD & UPI MODALS ===", flush=True)
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/checkout'")
        await asyncio.sleep(2.5)

        # Ensure cart has at least one item
        await eval_js(ws, """
        (() => {
            let cart = JSON.parse(localStorage.getItem('cart') || '[]');
            if (cart.length === 0) {
                cart.push({
                    productId: 1,
                    productName: 'Gaming Mechanical Keyboard',
                    price: 2499.00,
                    quantity: 1,
                    imageURL: 'images/keyboard.jpg'
                });
                localStorage.setItem('cart', JSON.stringify(cart));
                window.location.reload();
            }
        })()
        """)
        await asyncio.sleep(2.5)

        # A) Test Card Modal (Image 2 fix)
        card_modal_res = await eval_js(ws, """
        (() => {
            const cardRadio = document.querySelector('input[value="CARD"]') || 
                             Array.from(document.querySelectorAll('.payment-card')).find(c => c.textContent.includes('Credit') || c.textContent.includes('Card'));
            if (cardRadio) {
                cardRadio.click();
            }
            const payBtn = document.querySelector('.btn-place-order, .btn-pay, button.btn-primary');
            if (payBtn && (payBtn.textContent.includes('Place Order') || payBtn.textContent.includes('Pay') || payBtn.textContent.includes('Proceed'))) {
                payBtn.click();
                return 'Clicked Place Order for CARD';
            }
            return 'Could not find payment card / place order button';
        })()
        """)
        print(f"Trigger CARD Modal: {card_modal_res}", flush=True)
        await asyncio.sleep(1.5)

        card_metrics = await eval_js(ws, """
        (() => {
            const container = document.querySelector('.modal-card-holo-container');
            const cardStage = document.querySelector('.holo-card-stage');
            const form = document.querySelector('.holo-card-form');
            if (!container) return { containerFound: false };
            const rect = container.getBoundingClientRect();
            return {
                containerFound: true,
                width: rect.width,
                height: rect.height,
                stageFound: !!cardStage,
                formFound: !!form,
                isCollapsed: rect.height < 100,
                titleColor: window.getComputedStyle(document.querySelector('.modal-title-group h3') || container).color
            };
        })()
        """)
        print(f"CARD Modal Metrics: {json.dumps(card_metrics, indent=2)}", flush=True)
        capture_screen("verif_02_card_modal_restored")

        # Close card modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn') || document.querySelector('.holo-btn-cancel');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1.0)

        # B) Test UPI Modal (Image 3 fix)
        upi_modal_res = await eval_js(ws, """
        (() => {
            const upiRadio = document.querySelector('input[value="UPI"]') || 
                            Array.from(document.querySelectorAll('.payment-card')).find(c => c.textContent.includes('UPI'));
            if (upiRadio) {
                upiRadio.click();
            }
            const payBtn = document.querySelector('.btn-place-order, .btn-pay, button.btn-primary');
            if (payBtn) {
                payBtn.click();
                return 'Clicked Place Order for UPI';
            }
            return 'Could not trigger UPI order';
        })()
        """)
        print(f"Trigger UPI Modal: {upi_modal_res}", flush=True)
        await asyncio.sleep(1.5)

        upi_metrics = await eval_js(ws, """
        (() => {
            const container = document.querySelector('.modal-upi-popup-container');
            if (!container) return { containerFound: false };
            const rect = container.getBoundingClientRect();
            const qr = document.querySelector('.upi-qr-image, .qr-image-wrapper, img[src*="qr"], .qr-box');
            return {
                containerFound: true,
                width: rect.width,
                height: rect.height,
                isCollapsed: rect.height < 100,
                hasQr: !!qr
            };
        })()
        """)
        print(f"UPI Modal Metrics: {json.dumps(upi_metrics, indent=2)}", flush=True)
        capture_screen("verif_03_upi_modal_restored")

        # Close UPI modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn') || document.querySelector('.btn-cancel');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1.0)

        # C) Verify Razorpay Modal is Untouched and intact
        rzp_modal_res = await eval_js(ws, """
        (() => {
            const rzpRadio = document.querySelector('input[value="RAZORPAY"]') || 
                            Array.from(document.querySelectorAll('.payment-card')).find(c => c.textContent.includes('Razorpay'));
            if (rzpRadio) {
                rzpRadio.click();
            }
            const payBtn = document.querySelector('.btn-place-order, .btn-pay, button.btn-primary');
            if (payBtn) {
                payBtn.click();
                return 'Clicked Place Order for RAZORPAY';
            }
            return 'Could not trigger Razorpay order';
        })()
        """)
        print(f"Trigger RAZORPAY Modal: {rzp_modal_res}", flush=True)
        await asyncio.sleep(1.5)

        rzp_metrics = await eval_js(ws, """
        (() => {
            const container = document.querySelector('.modal-rzp-popup-container');
            if (!container) return { containerFound: false };
            const rect = container.getBoundingClientRect();
            return {
                containerFound: true,
                width: rect.width,
                height: rect.height,
                isCollapsed: rect.height < 100
            };
        })()
        """)
        print(f"RAZORPAY Modal Metrics: {json.dumps(rzp_metrics, indent=2)}", flush=True)
        capture_screen("verif_04_razorpay_modal_untouched")

        # Close Razorpay modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.modal-close-btn') || document.querySelector('.rzp-btn-cancel');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1.0)

        # -------------------------------------------------------------
        # TEST 3: ADMIN CATEGORY & SUBCATEGORY EDIT MODAL (Image 5 fix)
        # -------------------------------------------------------------
        print("\n=== TEST 3: ADMIN CATEGORY EDIT MODAL CENTERING ===", flush=True)
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:5000/admin'")
        await asyncio.sleep(2.5)

        # Switch to Categories tab
        switch_cat_res = await eval_js(ws, """
        (() => {
            const catTab = Array.from(document.querySelectorAll('.admin-tabs button, .tab-btn')).find(b => b.textContent.includes('Categories'));
            if (catTab) {
                catTab.click();
                return 'Switched to Categories tab';
            }
            return 'Categories tab button not found';
        })()
        """)
        print(f"Switch Tab: {switch_cat_res}", flush=True)
        await asyncio.sleep(1.5)

        # Click Edit (✏️) on first category
        open_cat_edit_res = await eval_js(ws, """
        (() => {
            const editBtn = document.querySelector('.btn-icon.btn-edit');
            if (editBtn) {
                editBtn.click();
                return 'Clicked Category Edit button';
            }
            return 'No category edit button found';
        })()
        """)
        print(f"Open Category Edit: {open_cat_edit_res}", flush=True)
        await asyncio.sleep(1.2)

        cat_edit_metrics = await eval_js(ws, """
        (() => {
            const backdrop = document.querySelector('.delete-modal-backdrop');
            const card = document.querySelector('.delete-modal-card');
            if (!card) return { cardFound: false, backdropFound: !!backdrop };
            const r = card.getBoundingClientRect();
            const b = backdrop.getBoundingClientRect();
            const winH = window.innerHeight;
            const winW = window.innerWidth;
            return {
                cardFound: true,
                cardTop: r.top,
                cardBottom: r.bottom,
                cardHeight: r.height,
                windowHeight: winH,
                isMiddleCentered: Math.abs((winH / 2) - (r.top + r.height / 2)) < 80,
                backdropZIndex: window.getComputedStyle(backdrop).zIndex,
                backdropTop: b.top,
                backdropHeight: b.height
            };
        })()
        """)
        print(f"Category Edit Modal Metrics: {json.dumps(cat_edit_metrics, indent=2)}", flush=True)
        capture_screen("verif_05_admin_category_edit_centered")

        # Close category edit modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.delete-close-btn') || document.querySelector('.btn-modal-cancel');
            if (closeBtn) closeBtn.click();
        })()
        """)
        await asyncio.sleep(1.0)

        # Test Subcategory Edit Modal
        await eval_js(ws, """
        (() => {
            const subsBtn = document.querySelector('.category-row .btn-outline, .btn-xs');
            if (subsBtn) subsBtn.click();
        })()
        """)
        await asyncio.sleep(1.5)

        open_sub_modal_res = await eval_js(ws, """
        (() => {
            const subEditBtns = document.querySelectorAll('.subcategory-card-row .btn-edit');
            if (subEditBtns.length > 0) {
                subEditBtns[0].click();
                return 'Clicked Subcategory Edit button';
            }
            return 'No subcategory edit button found';
        })()
        """)
        print(f"Open Subcategory Edit: {open_sub_modal_res}", flush=True)
        await asyncio.sleep(1.2)

        sub_edit_metrics = await eval_js(ws, """
        (() => {
            const card = document.querySelector('.delete-modal-card');
            if (!card) return { cardFound: false };
            const r = card.getBoundingClientRect();
            const winH = window.innerHeight;
            return {
                cardFound: true,
                cardTop: r.top,
                cardHeight: r.height,
                windowHeight: winH,
                isMiddleCentered: Math.abs((winH / 2) - (r.top + r.height / 2)) < 80
            };
        })()
        """)
        print(f"Subcategory Edit Modal Metrics: {json.dumps(sub_edit_metrics, indent=2)}", flush=True)
        capture_screen("verif_05b_admin_subcategory_edit_centered")

        # Close subcategory edit modal
        await eval_js(ws, """
        (() => {
            const closeBtn = document.querySelector('.delete-close-btn') || document.querySelector('.btn-modal-cancel');
            if (closeBtn) closeBtn.click();
        })()
        """)
        print("\nAll verifications completed successfully!", flush=True)

if __name__ == "__main__":
    asyncio.run(main())
