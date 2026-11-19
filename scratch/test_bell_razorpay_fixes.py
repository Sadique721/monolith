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

ADB_BIN   = r"C:\platform-tools\adb.exe"
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\6cf0ecc1-42c4-4d14-b9c3-6593e0b88b98"

PASS = "PASS"
FAIL = "FAIL"
results = []

def log(msg):
    print(msg, flush=True)

def record(test_name, status, detail=""):
    icon = "OK" if status == PASS else "XX"
    log(f"  [{icon}] [{status}] {test_name}" + (f" -- {detail}" if detail else ""))
    results.append({"test": test_name, "status": status, "detail": detail})

def capture_screen(name):
    device_path = f"/data/local/tmp/{name}.png"
    local_path  = os.path.join(BRAIN_DIR, f"{name}.png")
    subprocess.run([ADB_BIN, "shell", "screencap", "-p", device_path], check=True, capture_output=True)
    subprocess.run([ADB_BIN, "pull",  device_path, local_path],        check=True, capture_output=True)
    log(f"    [SCREEN] Screenshot saved: {name}.png -> {local_path}")
    return local_path

def get_ws_url():
    for attempt in range(6):
        try:
            with urllib.request.urlopen("http://127.0.0.1:9224/json", timeout=4) as r:
                targets = json.loads(r.read().decode())
                for t in targets:
                    if "entitykart" in t.get("url","").lower() or "localhost" in t.get("url","").lower():
                        return t["webSocketDebuggerUrl"]
                if targets:
                    return targets[0]["webSocketDebuggerUrl"]
        except Exception as e:
            log(f"    Waiting for WebView debug port... attempt {attempt+1} ({e})")
            time.sleep(2)
    raise RuntimeError("Could not connect to Android WebView on port 9224")

async def js(ws, expr, timeout=12):
    mid = int(time.time() * 1000) % 9999999
    await ws.send(json.dumps({"id": mid, "method": "Runtime.evaluate",
                               "params": {"expression": expr, "returnByValue": True}}))
    while True:
        raw  = await asyncio.wait_for(ws.recv(), timeout=timeout)
        data = json.loads(raw)
        if data.get("id") == mid:
            return data.get("result", {}).get("result", {}).get("value")

async def nav(ws, path, wait=2.5):
    await js(ws, f"window.location.href = '{path}'")
    await asyncio.sleep(wait)

async def run_all_tests(ws):
    # Device info
    vp = await js(ws, "({w: window.innerWidth, h: window.innerHeight})")
    log(f"\n  Device viewport: {vp}")

    # ── GROUP 1: --app-height CSS variable ──────────────────
    log("\n== GROUP 1: --app-height CSS variable (index.html WebView vh fix) ==")
    await nav(ws, "/", 2)
    app_h   = await js(ws, "document.documentElement.style.getPropertyValue('--app-height')")
    app_h80 = await js(ws, "document.documentElement.style.getPropertyValue('--app-height-80')")
    record("--app-height var contains px value", PASS if app_h and "px" in str(app_h) else FAIL, str(app_h))
    record("--app-height-80 var set",            PASS if app_h80 else FAIL, str(app_h80))
    capture_screen("01_css_var_check")

    # ── GROUP 2: Bell icon visibility ───────────────────────
    log("\n== GROUP 2: Bell Icon in Mobile Header ==")
    bell = await js(ws, """
    (() => {
        const tools    = document.querySelector('.mobile-nav-tools');
        const bellCont = document.querySelector('.mobile-nav-tools .notif-bell-container');
        const bellBtn  = document.querySelector('.mobile-nav-tools .notif-bell-btn');
        return {
            toolsExists : !!tools,
            bellExists  : !!bellCont,
            btnExists   : !!bellBtn,
            btnVisible  : bellBtn ? window.getComputedStyle(bellBtn).display !== 'none' : false
        };
    })()
    """)
    log(f"  Bell info: {json.dumps(bell, indent=4)}")
    record("mobile-nav-tools in DOM",      PASS if bell and bell.get("toolsExists") else FAIL)
    record("Bell icon in mobile header",   PASS if bell and bell.get("bellExists")  else FAIL)
    record("Bell button is visible",       PASS if bell and bell.get("btnVisible")  else FAIL)
    capture_screen("02_bell_in_header")

    # ── GROUP 3: Notification Panel positioning ─────────────
    log("\n== GROUP 3: Notification Panel Positioning ==")
    await js(ws, """
    (() => {
        const btn = document.querySelector('.mobile-nav-tools .notif-bell-btn');
        if (btn) btn.click();
    })()
    """)
    await asyncio.sleep(1.5)

    panel = await js(ws, """
    (() => {
        const p = document.querySelector('.notif-panel');
        if (!p) return { exists: false };
        const r = p.getBoundingClientRect();
        return {
            exists   : true,
            left     : Math.round(r.left),
            right    : Math.round(r.right),
            top      : Math.round(r.top),
            position : window.getComputedStyle(p).position,
            offscreen: r.right > window.innerWidth || r.left < 0
        };
    })()
    """)
    log(f"  Panel: {json.dumps(panel, indent=4)}")
    record("Panel opens on bell click",       PASS if panel and panel.get("exists")    else FAIL)
    record("Panel not off-screen",            PASS if panel and not panel.get("offscreen") else FAIL,
           f"left={panel.get('left') if panel else '?'}, right={panel.get('right') if panel else '?'}")
    record("Panel position=fixed on mobile",  PASS if panel and panel.get("position") == "fixed" else FAIL,
           str(panel.get("position") if panel else "n/a"))
    capture_screen("03_notif_panel_positioned")

    # Close
    await js(ws, """(() => { const bd = document.querySelector('.notif-backdrop'); if (bd) bd.click(); })()""")
    await asyncio.sleep(1)

    # ── GROUP 4: Notification Details Modal ─────────────────
    log("\n== GROUP 4: Notification Details Modal (Android WebView height) ==")
    await js(ws, """
    (() => {
        const btn = document.querySelector('.mobile-nav-tools .notif-bell-btn');
        if (btn) btn.click();
    })()
    """)
    await asyncio.sleep(1.5)

    notif_count = await js(ws, "document.querySelectorAll('.notif-item').length")
    log(f"  Notifications available: {notif_count}")

    if notif_count and int(notif_count) > 0:
        await js(ws, "document.querySelector('.notif-item').click()")
        await asyncio.sleep(1.5)

        modal = await js(ws, """
        (() => {
            const bd   = document.querySelector('.notif-modal-backdrop');
            const card = document.querySelector('.notif-modal-card');
            const body = document.querySelector('.modal-card-body');
            const foot = document.querySelector('.modal-card-footer');
            if (!bd) return { exists: false };
            const bR = bd.getBoundingClientRect();
            const cR = card ? card.getBoundingClientRect() : {};
            return {
                exists          : true,
                backdropFullVP  : bR.height >= window.innerHeight * 0.95,
                backdropH       : Math.round(bR.height),
                cardH           : Math.round(cR.height || 0),
                cardNotClipped  : (cR.bottom || 0) <= window.innerHeight + 5,
                bodyScrollable  : body ? body.scrollHeight > body.clientHeight : null,
                footerOnScreen  : foot ? foot.getBoundingClientRect().bottom <= window.innerHeight + 10 : false
            };
        })()
        """)
        log(f"  Modal: {json.dumps(modal, indent=4)}")
        record("Notif detail modal opens",            PASS if modal and modal.get("exists")         else FAIL)
        record("Backdrop covers full viewport",       PASS if modal and modal.get("backdropFullVP") else FAIL,
               f"backdropH={modal.get('backdropH') if modal else '?'}, innerH={vp.get('h') if vp else '?'}")
        record("Modal card has height (>100px)",      PASS if modal and modal.get("cardH",0) > 100  else FAIL,
               f"cardH={modal.get('cardH') if modal else '?'}")
        record("Modal card not clipped below screen", PASS if modal and modal.get("cardNotClipped") else FAIL)
        record("Modal footer visible on screen",      PASS if modal and modal.get("footerOnScreen") else FAIL)
        capture_screen("04_notif_modal_full")

        # Scroll body down to confirm scrollable
        await js(ws, """
        (() => {
            const b = document.querySelector('.modal-card-body');
            if (b) b.scrollTop = b.scrollHeight;
        })()
        """)
        await asyncio.sleep(0.8)
        capture_screen("04b_notif_modal_scrolled")

        await js(ws, """(() => { const c = document.querySelector('.modal-close-btn'); if (c) c.click(); })()""")
        await asyncio.sleep(1)
    else:
        record("Notif modal test (skipped - no notifications)", FAIL, "Login required or no notifications exist")

    # ── GROUP 5: Razorpay Modal ──────────────────────────────
    log("\n== GROUP 5: Razorpay In-App Modal (Viewport Fix) ==")
    await nav(ws, "/checkout?buyNowProductId=1&qty=1", 3)

    # Select first address
    await js(ws, """(() => { const a = document.querySelector('.address-option-card'); if (a) a.click(); })()""")
    await asyncio.sleep(0.5)

    # Select Razorpay
    await js(ws, """
    (() => {
        const cards = document.querySelectorAll('.payment-card');
        for (const c of cards) {
            if (c.innerText.toUpperCase().includes('RAZORPAY')) { c.click(); break; }
        }
    })()
    """)
    await asyncio.sleep(0.5)
    capture_screen("05a_checkout_razorpay_selected")

    # Click checkout
    await js(ws, """
    (() => {
        const btns = document.querySelectorAll('button');
        for (const b of btns) {
            if ((b.className.includes('btn-primary') || b.innerText.includes('Proceed') || b.innerText.includes('Place')) && !b.disabled) {
                b.click(); break;
            }
        }
    })()
    """)
    await asyncio.sleep(4.5)  # Wait for order + modal

    rzp = await js(ws, """
    (() => {
        const bd   = document.querySelector('.modal-backdrop');
        const cont = document.querySelector('.modal-rzp-popup-container');
        const foot = document.querySelector('.modal-rzp-popup-container .modal-footer-flex');
        const tabs = document.querySelector('.rzp-tabs-header');
        const amt  = document.querySelector('.rzp-amount-val');
        if (!bd) return { exists: false };
        const bR = bd.getBoundingClientRect();
        const cR = cont ? cont.getBoundingClientRect() : {};
        return {
            exists          : true,
            backdropFullVP  : bR.height >= window.innerHeight * 0.95,
            containerH      : Math.round(cR.height || 0),
            containerVisible: (cR.height || 0) > 80,
            footerVisible   : foot ? foot.getBoundingClientRect().bottom <= window.innerHeight + 10 : false,
            tabsVisible     : !!tabs,
            amountText      : amt ? amt.innerText : null
        };
    })()
    """)
    log(f"  Razorpay modal: {json.dumps(rzp, indent=4)}")
    record("Razorpay in-app modal opens",         PASS if rzp and rzp.get("exists")              else FAIL)
    record("RZP backdrop covers full viewport",   PASS if rzp and rzp.get("backdropFullVP")     else FAIL)
    record("RZP container visible (>80px)",       PASS if rzp and rzp.get("containerVisible")   else FAIL,
           f"h={rzp.get('containerH') if rzp else '?'}")
    record("RZP footer (Pay button) visible",     PASS if rzp and rzp.get("footerVisible")      else FAIL)
    record("RZP payment tabs visible",            PASS if rzp and rzp.get("tabsVisible")        else FAIL)
    record("RZP amount displayed",               PASS if rzp and rzp.get("amountText")         else FAIL,
           str(rzp.get("amountText") if rzp else ""))
    record("isMock triggered (no freeze)",        PASS if rzp and rzp.get("exists")             else FAIL,
           "In-app modal opened = isMock detection worked")
    capture_screen("05_razorpay_modal")

    # Close
    await js(ws, """(() => { const c = document.querySelector('.modal-rzp-popup-container .modal-close-btn'); if (c) c.click(); })()""")
    await asyncio.sleep(1)

    # ── SUMMARY ──────────────────────────────────────────────
    log("\n" + "="*55)
    log("  FINAL TEST RESULTS SUMMARY")
    log("="*55)
    passed = sum(1 for r in results if r["status"] == PASS)
    failed = sum(1 for r in results if r["status"] == FAIL)
    for r in results:
        icon = "OK" if r["status"] == PASS else "XX"
        log(f"  [{icon}] {r['test']}" + (f"\n       => {r['detail']}" if r["detail"] else ""))
    log("="*55)
    log(f"  PASSED: {passed} / {passed+failed}    FAILED: {failed}")
    log("="*55)
    return passed, failed

async def main():
    log("="*55)
    log("  EntityKart - Bell/Notif/Razorpay Fixes Android Test")
    log("="*55)
    ws_url = get_ws_url()
    log(f"  Connected WebView: {ws_url}")
    async with websockets.connect(ws_url, max_size=10_000_000) as ws:
        passed, failed = await run_all_tests(ws)
    return 0 if failed == 0 else 1

if __name__ == "__main__":
    exit(asyncio.run(main()))
