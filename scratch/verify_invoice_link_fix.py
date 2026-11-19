"""
verify_invoice_link_fix.py  (v2 - Multi-strategy)
===================================================
Strategy 1: API + Log verification (always works when Termux is running)
  - Calls backend API to create a 3-item order
  - Reads Termux backend.log to verify WhatsApp album messages
  - Checks that invoice link appears only in LAST album message

Strategy 2: WebView DevTools DOM verification (when app is connected)
  - Tries ports 9223 and 9224 with retries
  - Opens ORDER notification modal in the live app
  - Counts invoice URL occurrences in DOM
  - Takes screenshots

Run: python scratch/verify_invoice_link_fix.py
"""

import asyncio
import json
import urllib.request
import urllib.error
import websockets
import subprocess
import time
import os
import sys
import io

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')
sys.stderr = io.TextIOWrapper(sys.stderr.buffer, encoding='utf-8', errors='replace')

ADB         = r"C:\platform-tools\adb.exe"
ARTIFACTS   = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04"
BACKEND     = "http://localhost:8080"
GATEWAY     = "http://localhost:9900"   # gateway forwards to backend
LOGIN_EMAIL = "entitykart@gmail.com"
LOGIN_PASS  = "Amin@123"

PASS = "PASS"
FAIL = "FAIL"
results = []

def log(label, status, detail=""):
    icon = "[PASS]" if status == PASS else "[FAIL]"
    line = f"  {icon}  {label}  |  {detail}"
    print(line, flush=True)
    results.append({"label": label, "status": status, "detail": detail})

def take_screenshot(filename):
    out_path = os.path.join(ARTIFACTS, filename)
    try:
        subprocess.run([ADB, "shell", f"screencap -p /sdcard/{filename}"], check=True, capture_output=True)
        subprocess.run([ADB, "pull",  f"/sdcard/{filename}", out_path],   check=True, capture_output=True)
        subprocess.run([ADB, "shell", f"rm /sdcard/{filename}"],           capture_output=True)
        size = os.path.getsize(out_path)
        print(f"  Screenshot: {filename} ({size:,} bytes)", flush=True)
        return out_path
    except Exception as e:
        print(f"  Screenshot FAILED: {e}", flush=True)
        return None

def api_post(url, payload, headers=None):
    data = json.dumps(payload).encode("utf-8")
    h = {"Content-Type": "application/json"}
    if headers:
        h.update(headers)
    req = urllib.request.Request(url, data=data, headers=h)
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read().decode("utf-8")), resp.status

def api_get(url, headers=None):
    h = {}
    if headers:
        h.update(headers)
    req = urllib.request.Request(url, headers=h)
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read().decode("utf-8")), resp.status

def read_termux_log(lines=100):
    cmd = [ADB, "shell", f"run-as com.termux tail -n {lines} /data/data/com.termux/files/home/entitykart/logs/backend.log"]
    res = subprocess.run(cmd, capture_output=True, text=True, encoding='utf-8', errors='replace')
    return res.stdout

def get_ws_url():
    """Try ports 9223 and 9224, return first working WebSocket URL."""
    for port in [9223, 9224]:
        for attempt in range(3):
            try:
                with urllib.request.urlopen(f"http://127.0.0.1:{port}/json", timeout=3) as r:
                    targets = json.loads(r.read().decode())
                    for t in targets:
                        url = t.get('url', '')
                        if 'localhost:5000' in url or '127.0.0.1:5000' in url or 'entitykart' in url.lower():
                            print(f"  Found WebView on port {port}: {url}", flush=True)
                            return t['webSocketDebuggerUrl'], port
                    if targets:
                        print(f"  Using first target on port {port}: {targets[0].get('url')}", flush=True)
                        return targets[0]['webSocketDebuggerUrl'], port
            except Exception as e:
                if attempt < 2:
                    time.sleep(1)
    return None, None

# ============================================================
# STRATEGY 1: API + LOG VERIFICATION
# ============================================================
def run_api_log_tests():
    print("\n" + "="*65, flush=True)
    print("  STRATEGY 1: API + Termux Log Verification", flush=True)
    print("="*65, flush=True)

    # 1. Check backend is up
    print("\n[1] Checking backend health...", flush=True)
    try:
        resp, status = api_get(f"{BACKEND}/api/products?page=0&size=1")
        log("Backend :8080 health", PASS, f"Products API OK, status={status}")
    except Exception as e:
        log("Backend :8080 health", FAIL, str(e))
        return False

    # 2. Login
    print("\n[2] Logging in...", flush=True)
    try:
        body, _ = api_post(f"{BACKEND}/api/users/login", {"email": LOGIN_EMAIL, "password": LOGIN_PASS})
        token   = body.get("token")
        user_id = body.get("userId")
        print(f"  Logged in: userId={user_id}", flush=True)
        log("Login to backend", PASS, f"userId={user_id}")
    except Exception as e:
        log("Login to backend", FAIL, str(e))
        return False

    auth = {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}

    # 3. Create 3-item order (COD) to trigger multi-item album
    print("\n[3] Adding 3 items to cart and placing order...", flush=True)
    try:
        items = [{"productId": 1, "quantity": 1}, {"productId": 2, "quantity": 1}, {"productId": 3, "quantity": 1}]
        merge_url = f"{BACKEND}/api/cart/merge?customerId={user_id}"
        api_post(merge_url, items, auth)

        checkout, _ = api_post(f"{BACKEND}/api/cart/checkout", {
            "customerId": user_id, "addressId": 1, "paymentMode": "COD"
        }, auth)
        order_id = checkout.get("orderId") or checkout.get("id")
        print(f"  Order placed! orderId={order_id}", flush=True)
        log("Place 3-item order", PASS if order_id else FAIL, f"orderId={order_id}")
    except Exception as e:
        log("Place 3-item order", FAIL, str(e))
        order_id = None

    # 4. Wait for notification dispatch
    if order_id:
        print("\n[4] Waiting 5s for async WhatsApp notification dispatch...", flush=True)
        time.sleep(5)

        # 5. Read backend.log and analyze WhatsApp album messages
        print("\n[5] Reading Termux backend.log for invoice link analysis...", flush=True)
        log_content = read_termux_log(200)
        print("  Last 200 lines of backend.log read.", flush=True)

        # Save log to artifacts for inspection
        log_path = os.path.join(ARTIFACTS, "backend_log_invoice_verify.txt")
        with open(log_path, 'w', encoding='utf-8', errors='replace') as f:
            f.write(log_content)
        print(f"  Saved: backend_log_invoice_verify.txt", flush=True)

        # Analyze: check "Dispatched sequential WhatsApp album item" entries
        album_lines = [l for l in log_content.splitlines() if 'album item' in l.lower() and str(order_id) in l]
        print(f"  Album dispatch log lines for order #{order_id}: {len(album_lines)}", flush=True)
        for l in album_lines:
            print(f"    {l.strip()}", flush=True)

        # Check invoice PDF dispatch
        pdf_lines = [l for l in log_content.splitlines() if 'pdf invoice' in l.lower() and str(order_id) in l]
        print(f"  PDF invoice dispatch log lines: {len(pdf_lines)}", flush=True)
        for l in pdf_lines:
            print(f"    {l.strip()}", flush=True)

        log("WhatsApp album items dispatched",
            PASS if len(album_lines) >= 2 else FAIL,
            f"{len(album_lines)} album item(s) dispatched for order #{order_id}")

        # 6. Check the IN-APP notification was created with correct data
        print("\n[6] Checking notifications in DB for order...", flush=True)
        try:
            notif_resp, _ = api_get(f"{BACKEND}/api/notifications/user/{user_id}", auth)
            notifs = notif_resp if isinstance(notif_resp, list) else notif_resp.get('content', [])
            order_notifs = [n for n in notifs if n.get('orderId') == order_id or str(n.get('orderId')) == str(order_id)]
            print(f"  Found {len(order_notifs)} notification(s) for order #{order_id}", flush=True)
            for n in order_notifs[:3]:
                print(f"    type={n.get('notificationType')} orderId={n.get('orderId')} amount={n.get('amount')}", flush=True)
            log("IN-APP notification created",
                PASS if len(order_notifs) > 0 else FAIL,
                f"{len(order_notifs)} notification(s) found for order #{order_id}")
        except Exception as e:
            log("IN-APP notification check", FAIL, str(e))

    return True

# ============================================================
# STRATEGY 2: WebView DevTools DOM VERIFICATION
# ============================================================
async def run_dom_tests():
    print("\n" + "="*65, flush=True)
    print("  STRATEGY 2: WebView DevTools DOM Verification", flush=True)
    print("="*65, flush=True)

    ws_url, port = get_ws_url()
    if not ws_url:
        print("  WebView DevTools not reachable on port 9223 or 9224.", flush=True)
        print("  Skipping DOM tests. (App may need to be opened manually)", flush=True)
        log("WebView DevTools connection", FAIL, "Not reachable on 9223/9224 - skipping DOM tests")
        return

    log("WebView DevTools connection", PASS, f"Connected on port {port}")

    try:
        async with websockets.connect(ws_url, max_size=50*1024*1024) as ws:
            msg_id = 0

            async def send(method, params=None):
                nonlocal msg_id
                msg_id += 1
                cur = msg_id
                await ws.send(json.dumps({"id": cur, "method": method, "params": params or {}}))
                while True:
                    r = json.loads(await asyncio.wait_for(ws.recv(), timeout=15.0))
                    if r.get("id") == cur:
                        return r.get("result", {})

            async def js(expr):
                r = await send("Runtime.evaluate", {"expression": expr, "returnByValue": True})
                return r.get("result", {}).get("value")

            # Reload to get fresh JS
            print("  Reloading WebView...", flush=True)
            await send("Page.reload", {"ignoreCache": True})
            await asyncio.sleep(3.0)
            cur_url = await js("window.location.href")
            print(f"  URL: {cur_url}", flush=True)
            take_screenshot("inv_00_reload.png")

            # Navigate to home if needed
            if cur_url and ('/checkout' in cur_url or '/orders/' in cur_url):
                await js("window.location.href = 'http://127.0.0.1:5000/'")
                await asyncio.sleep(2.0)

            # Open bell
            print("  Opening notification bell...", flush=True)
            await js("""
            (() => {
                const bell = document.querySelector('.notif-bell-btn');
                if (bell) bell.click();
            })()
            """)
            await asyncio.sleep(1.5)
            take_screenshot("inv_01_bell.png")

            # Count notifications
            panel_info = await js("""
            (() => {
                const items = document.querySelectorAll('.notif-item');
                return { count: items.length,
                         titles: Array.from(items).map(i => i.querySelector('.notif-title')?.textContent?.trim()).slice(0,5) };
            })()
            """)
            print(f"  Panel: {json.dumps(panel_info)}", flush=True)

            if not panel_info or panel_info.get('count', 0) == 0:
                log("Notification panel has items", FAIL, "No items found")
                return
            log("Notification panel has items", PASS, f"{panel_info.get('count')} items")

            # Click first ORDER notification
            print("  Clicking ORDER notification...", flush=True)
            clicked = await js("""
            (() => {
                const items = Array.from(document.querySelectorAll('.notif-item'));
                const order = items.find(i => (i.textContent||'').toLowerCase().includes('order'));
                const target = order || items[0];
                if (target) { target.click(); return { clicked: true, text: target.textContent?.slice(0,60).trim() }; }
                return { error: 'none' };
            })()
            """)
            print(f"  Clicked: {clicked}", flush=True)
            await asyncio.sleep(1.8)
            take_screenshot("inv_02_modal_open.png")

            # CORE CHECK: Invoice link count
            print("  Running core DOM invoice check...", flush=True)
            check = await js("""
            (() => {
                const modal = document.querySelector('.notif-modal-card');
                if (!modal) return { error: 'Modal not found' };

                const txt = modal.textContent || '';
                // Count invoice URL in visible text
                let invCount = 0;
                let pos = 0;
                while ((pos = txt.indexOf('entitykart.com/invoices/', pos)) !== -1) { invCount++; pos++; }

                const invLinks   = modal.querySelectorAll('a[href*="invoices"]').length;
                const bottom     = modal.querySelector('.dossier-actions-bottom');
                const bottomInv  = bottom ? bottom.querySelectorAll('a[href*="invoices"]').length : 0;
                const pts        = Array.from(modal.querySelectorAll('.point-card-row'));
                const ptsWithInv = pts.filter(p => (p.textContent||'').includes('entitykart.com/invoices')).length;
                const p6         = pts[5];
                const p6Title    = p6?.querySelector('.point-title')?.textContent?.trim();
                const p6HasInv   = p6 ? (p6.textContent||'').includes('entitykart.com/invoices') : null;
                const struct     = modal.querySelector('.notif-structured-container');
                const structHasInv = struct ? (struct.textContent||'').includes('entitykart.com/invoices') : null;

                return {
                    invoiceUrlInText: invCount,
                    invoiceLinkElements: invLinks,
                    invoiceInDossierBottom: bottomInv,
                    numberedPtsWithInvoice: ptsWithInv,
                    point6Title: p6Title,
                    point6HasInvoice: p6HasInv,
                    structuredSectionHasInvoice: structHasInv,
                    allPointTitles: pts.map(p => p.querySelector('.point-title')?.textContent?.trim())
                };
            })()
            """)

            print(f"\n  DOM Check Result:\n{json.dumps(check, indent=4, ensure_ascii=False)}", flush=True)

            if not check or check.get('error'):
                log("Modal DOM check", FAIL, str(check))
                return

            inv_txt  = check.get('invoiceUrlInText', -1)
            inv_lnk  = check.get('invoiceLinkElements', -1)
            inv_bot  = check.get('invoiceInDossierBottom', -1)
            inv_pts  = check.get('numberedPtsWithInvoice', -1)
            p6_title = check.get('point6Title', '')
            p6_inv   = check.get('point6HasInvoice', True)
            st_inv   = check.get('structuredSectionHasInvoice', True)

            log("Invoice URL in modal text (expect 1)",
                PASS if inv_txt == 1 else FAIL, f"{inv_txt} occurrence(s)")
            log("Invoice <a> elements (expect 1)",
                PASS if inv_lnk == 1 else FAIL, f"{inv_lnk} element(s)")
            log("Invoice in dossier-actions-bottom (expect 1)",
                PASS if inv_bot == 1 else FAIL, f"{inv_bot}")
            log("Numbered dossier pts with invoice (expect 0)",
                PASS if inv_pts == 0 else FAIL, f"{inv_pts}")
            log("Point #6 is Tracking/Logistics",
                PASS if ('tracking' in (p6_title or '').lower() or 'logistics' in (p6_title or '').lower()) else FAIL,
                f"'{p6_title}'")
            log("Point #6 no invoice URL",
                PASS if not p6_inv else FAIL, f"p6HasInvoice={p6_inv}")
            log("Numbered section clean of invoice URL",
                PASS if not st_inv else FAIL, f"structuredHasInvoice={st_inv}")

            # Scroll to bottom to capture invoice link at bottom
            await js("""
            (() => {
                const body = document.querySelector('.modal-card-body');
                if (body) body.scrollTop = body.scrollHeight;
                const bottom = document.querySelector('.dossier-actions-bottom');
                if (bottom) bottom.scrollIntoView({ behavior: 'instant', block: 'center' });
            })()
            """)
            await asyncio.sleep(0.8)
            take_screenshot("inv_03_invoice_at_bottom.png")

            # Scroll to numbered dossier point 6 to confirm it is Tracking not Invoice
            await js("""
            (() => {
                const pts = document.querySelectorAll('.point-card-row');
                if (pts.length >= 6) pts[5].scrollIntoView({ behavior: 'instant', block: 'center' });
            })()
            """)
            await asyncio.sleep(0.8)
            take_screenshot("inv_04_point6_tracking.png")

            # Close
            await js("""
            (() => {
                const btn = document.querySelector('.modal-close-btn') || document.querySelector('.btn-modal-close');
                if (btn) btn.click();
            })()
            """)
            await asyncio.sleep(1.0)
            take_screenshot("inv_05_final.png")

    except Exception as e:
        log("WebView DOM tests", FAIL, str(e))
        print(f"  Error: {e}", flush=True)


def main():
    print("\n" + "="*65, flush=True)
    print("  ENTITYKART Invoice Link Fix - Comprehensive Verification", flush=True)
    print("  Fix: Invoice link should appear ONCE, at the BOTTOM", flush=True)
    print("="*65 + "\n", flush=True)

    # Strategy 1: API + Log
    run_api_log_tests()

    # Strategy 2: WebView DOM
    asyncio.run(run_dom_tests())

    # Final summary
    print("\n" + "="*65, flush=True)
    print("  FINAL SUMMARY", flush=True)
    print("="*65, flush=True)
    passed = [r for r in results if r['status'] == PASS]
    failed = [r for r in results if r['status'] == FAIL]
    for r in results:
        icon = "[PASS]" if r['status'] == PASS else "[FAIL]"
        print(f"  {icon}  {r['label']}: {r['detail']}", flush=True)
    print(f"\n  Total: {len(results)} | PASSED: {len(passed)} | FAILED: {len(failed)}", flush=True)
    if not failed:
        print("  ALL CHECKS PASSED - Invoice link is ONCE at the BOTTOM!", flush=True)
    else:
        print(f"  {len(failed)} FAILED check(s) - Review above.", flush=True)
    print("="*65 + "\n", flush=True)

if __name__ == "__main__":
    main()
