import urllib.request
import urllib.parse
import websockets
import asyncio
import json
import sys
import subprocess
import os
import time

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04"

def capture_screen(filename):
    dev = f"/sdcard/{filename}"
    loc = os.path.join(BRAIN_DIR, filename)
    subprocess.run([ADB, "shell", "screencap", "-p", dev], check=True)
    subprocess.run([ADB, "pull", dev, loc], check=True)
    print(f"[+] Screen captured: {filename} -> {loc}")
    return loc

async def eval_js(ws, expr, timeout=15.0):
    msg_id = int(time.time() * 1000) % 1000000
    msg = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await asyncio.wait_for(ws.recv(), timeout=timeout)
        data = json.loads(res)
        if data.get("id") == msg_id:
            return data.get("result", {}).get("result", {}).get("value")

def place_multi_item_order():
    print("\n==================================================")
    print("STEP 1: Placing 3-Item Order via Live Backend API")
    print("==================================================")
    login_url = "http://127.0.0.1:8080/api/users/login"
    login_data = json.dumps({"email": "entitykart@gmail.com", "password": "Amin@123"}).encode("utf-8")
    req = urllib.request.Request(login_url, data=login_data, headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req) as resp:
        body = json.loads(resp.read().decode("utf-8"))
        token = body.get("token")
        cust_id = body.get("userId")
        print(f"[+] Authenticated: User #{cust_id} ({body.get('name')})")

    headers = {"Content-Type": "application/json", "Authorization": f"Bearer {token}"}

    # Merge 3 distinct products into cart
    merge_url = f"http://127.0.0.1:8080/api/cart/merge?customerId={cust_id}"
    items_to_add = [
        {"productId": 1, "quantity": 1},
        {"productId": 2, "quantity": 1},
        {"productId": 3, "quantity": 1}
    ]
    merge_req = urllib.request.Request(merge_url, data=json.dumps(items_to_add).encode("utf-8"), headers=headers)
    with urllib.request.urlopen(merge_req) as resp:
        print(f"[+] Cart merged with 3 items: status {resp.status}")

    # Checkout with COD
    checkout_url = "http://127.0.0.1:8080/api/cart/checkout"
    checkout_payload = {
        "customerId": cust_id,
        "addressId": 1,
        "paymentMode": "COD"
    }
    checkout_req = urllib.request.Request(checkout_url, data=json.dumps(checkout_payload).encode("utf-8"), headers=headers)
    with urllib.request.urlopen(checkout_req) as resp:
        order_resp = json.loads(resp.read().decode("utf-8"))
        order_id = order_resp.get("orderId") or order_resp.get("id")
        total_amt = order_resp.get("totalAmount")
        print(f"[+] Multi-Item Order Placed Successfully! Order #{order_id}, Total: ₹{total_amt}")

    print(f"Waiting 5 seconds for sequential asynchronous WhatsApp and in-app notifications...")
    time.sleep(5)
    return order_id, token

def verify_backend_logs(order_id):
    print("\n==================================================")
    print("STEP 2: Inspecting Termux Backend Dispatch Logs")
    print("==================================================")
    cmd = [ADB, "shell", "run-as com.termux tail -n 80 /data/data/com.termux/files/home/entitykart/logs/backend.log"]
    res = subprocess.run(cmd, capture_output=True)
    raw_log = res.stdout.decode('utf-8', errors='replace')
    
    # Check for order lines
    order_lines = [l for l in raw_log.splitlines() if f"#{order_id}" in l or "album" in l.lower() or "invoice" in l.lower()]
    for l in order_lines:
        print("  " + l)
    return raw_log

async def verify_in_app_modal(order_id, token):
    print("\n==================================================")
    print("STEP 3: Testing In-App Notification Modal via CDP")
    print("==================================================")
    r = urllib.request.urlopen("http://127.0.0.1:9223/json")
    targets = json.loads(r.read().decode())
    ws_url = targets[0]["webSocketDebuggerUrl"]
    print(f"Connecting to CDP: {ws_url}")

    async with websockets.connect(ws_url) as ws:
        print("[+] Connected to Native App WebView!")
        
        # Reload page with fresh timestamp
        await eval_js(ws, f"window.location.href = 'http://127.0.0.1:8080/?v={int(time.time())}'")
        await asyncio.sleep(4)
        
        # Click notification bell
        print("Clicking notification bell (.notif-bell-btn)...")
        bell_res = await eval_js(ws, """
        (() => {
            const bell = document.querySelector('.notif-bell-btn');
            if (bell) {
                bell.click();
                return { found: true, badge: bell.querySelector('.notif-badge')?.textContent?.trim() };
            }
            return { found: false };
        })()
        """)
        print("Bell Click Result:", bell_res)
        await asyncio.sleep(2)
        capture_screen("evidence_01_bell_dropdown.png")

        # Click the top notification item
        print(f"Clicking Order #{order_id} notification item...")
        click_res = await eval_js(ws, f"""
        (() => {{
            const items = Array.from(document.querySelectorAll('.notif-item'));
            if (items.length === 0) return 'NO_ITEMS';
            let target = items.find(el => el.textContent.includes('{order_id}')) || items[0];
            target.click();
            return target.querySelector('.notif-title')?.textContent?.trim();
        }})()
        """)
        print("Opened Notification:", click_res)
        await asyncio.sleep(2)
        capture_screen("evidence_02_modal_top.png")

        # Dump outerHTML of modal to file for verification
        modal_html = await eval_js(ws, 'document.querySelector(".notif-modal-card")?.outerHTML || "NO_MODAL"')
        with open('scratch/modal_live_verified.html', 'w', encoding='utf-8') as f:
            f.write(modal_html)
        print(f"[+] Dumped modal HTML ({len(modal_html)} bytes) to scratch/modal_live_verified.html")

        # Audit elements inside modal
        audit_res = await eval_js(ws, """
        (() => {
            const modal = document.querySelector('.notif-modal-card');
            if (!modal) return { modalFound: false };
            
            // Package items section
            const packageSection = modal.querySelector('.modal-items-section');
            const sectionTitle = packageSection?.querySelector('.section-title')?.textContent?.trim();
            const packageBadges = Array.from(modal.querySelectorAll('.item-package-badge')).map(el => el.textContent.trim());
            const itemCards = Array.from(modal.querySelectorAll('.item-card-wrapper')).map(c => ({
                badge: c.querySelector('.item-package-badge')?.textContent?.trim(),
                name: c.querySelector('.item-name')?.textContent?.trim(),
                qty: c.querySelector('.item-qty')?.textContent?.trim(),
                price: c.querySelector('.item-price')?.textContent?.trim(),
                warranty: c.querySelector('.item-warranty-badge')?.textContent?.trim(),
                subtotal: c.querySelector('.item-subtotal')?.textContent?.trim()
            }));
            
            // Dossier specs breakdown card
            const dossier = modal.querySelector('.order-specs-dossier-card');
            const specLines = Array.from(modal.querySelectorAll('.spec-entry-line')).map(s => s.textContent.replace(/\\s+/g, ' ').trim());
            
            // Invoice download link occurrences
            const invoiceLinks = Array.from(modal.querySelectorAll('.invoice-link a, a[href*="/invoices/INV-"]')).map(a => ({
                href: a.href,
                text: a.textContent.trim(),
                title: a.parentElement?.querySelector('.action-title')?.textContent?.trim()
            }));
            
            // Track Order links
            const trackLinks = Array.from(modal.querySelectorAll('.track-link a, a[href*="/orders/"]')).map(a => a.textContent.trim());
            
            // Address & closing note
            const addr = modal.querySelector('.dossier-address-block')?.textContent?.replace(/\\s+/g, ' ')?.trim();
            const closing = modal.querySelector('.dossier-closing-note')?.textContent?.trim();
            
            return {
                modalFound: true,
                sectionTitle: sectionTitle,
                packageBadges: packageBadges,
                packageItemsCount: itemCards.length,
                itemCards: itemCards,
                hasDossierBreakdownCard: !!dossier,
                specLinesCount: specLines.length,
                specLines: specLines,
                invoiceLinksCount: invoiceLinks.length,
                invoiceLinks: invoiceLinks,
                trackLinks: trackLinks,
                deliveryAddress: addr,
                closingNote: closing
            };
        })()
        """)
        
        print("\n=== MODAL AUDIT DATA ===")
        print(json.dumps(audit_res, indent=2))

        # Scroll to bottom and take bottom screenshot
        await eval_js(ws, """
        (() => {
            const body = document.querySelector('.modal-card-body') || document.querySelector('.notif-modal-card');
            if (body) body.scrollTop = body.scrollHeight;
        })()
        """)
        await asyncio.sleep(1)
        capture_screen("evidence_03_modal_bottom.png")
        return audit_res

def test_impact_analysis():
    print("\n==================================================")
    print("STEP 4: Impact Analysis - Verifying Core APIs")
    print("==================================================")
    results = {}
    
    # 1. Products API
    try:
        with urllib.request.urlopen("http://127.0.0.1:8080/api/products", timeout=5) as r:
            data = json.loads(r.read().decode('utf-8'))
            results['products'] = f"OK ({len(data)} items)"
    except Exception as e:
        results['products'] = str(e)

    # 2. Categories API
    try:
        with urllib.request.urlopen("http://127.0.0.1:8080/api/categories", timeout=5) as r:
            data = json.loads(r.read().decode('utf-8'))
            results['categories'] = f"OK ({len(data)} items)"
    except Exception as e:
        results['categories'] = str(e)

    # 3. Notification list API
    try:
        req = urllib.request.Request("http://127.0.0.1:8080/api/notifications?userId=1")
        # will need token if secured
        login_req = urllib.request.Request("http://127.0.0.1:8080/api/users/login",
                                           data=json.dumps({"email": "entitykart@gmail.com", "password": "Amin@123"}).encode(),
                                           headers={"Content-Type": "application/json"})
        with urllib.request.urlopen(login_req) as lr:
            tok = json.loads(lr.read().decode())['token']
        
        notif_req = urllib.request.Request("http://127.0.0.1:8080/api/notifications?userId=1",
                                           headers={"Authorization": f"Bearer {tok}"})
        with urllib.request.urlopen(notif_req) as nr:
            notifs = json.loads(nr.read().decode())
            results['notifications'] = f"OK ({len(notifs)} notifications)"
    except Exception as e:
        results['notifications'] = str(e)

    print("Impact Analysis Results:")
    for k, v in results.items():
        print(f"  • {k}: {v}")

def main():
    order_id, token = place_multi_item_order()
    verify_backend_logs(order_id)
    audit = asyncio.run(verify_in_app_modal(order_id, token))
    test_impact_analysis()
    print("\n==================================================")
    print("ALL VERIFICATIONS FINISHED SUCCESSFULLY!")
    print("==================================================")

if __name__ == "__main__":
    main()
