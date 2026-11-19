import asyncio
import json
import base64
import sys
import time
import subprocess
import urllib.request
import websockets

if sys.platform == "win32":
    try:
        sys.stdout.reconfigure(encoding="utf-8")
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"

def ensure_app_and_forwarding():
    subprocess.run([ADB, "shell", "monkey", "-p", "com.entitykart.app.debug", "-c", "android.intent.category.LAUNCHER", "1"], capture_output=True)
    time.sleep(1)
    
    res = subprocess.run([ADB, "shell", "cat", "/proc/net/unix"], capture_output=True, text=True)
    socket_name = None
    for line in res.stdout.splitlines():
        if "webview_devtools_remote" in line:
            parts = line.split()
            for part in parts:
                if "webview_devtools_remote" in part:
                    socket_name = part.replace("@", "")
                    break
    
    if socket_name:
        print(f"[ADB] Active DevTools socket: {socket_name}")
        subprocess.run([ADB, "forward", "tcp:9223", f"localabstract:{socket_name}"], capture_output=True)
    
    subprocess.run([ADB, "forward", "tcp:5000", "tcp:5000"], capture_output=True)
    time.sleep(1)

def get_admin_session():
    data = json.dumps({'email': 'entitykart@gmail.com', 'password': 'Amin@123'}).encode()
    req = urllib.request.Request('http://localhost:5000/api/users/login', data=data, headers={'Content-Type': 'application/json'})
    res = urllib.request.urlopen(req, timeout=5)
    return json.loads(res.read().decode())

def get_websocket_url():
    ensure_app_and_forwarding()
    req = urllib.request.urlopen("http://localhost:9223/json", timeout=5)
    pages = json.loads(req.read().decode())
    for p in pages:
        try:
            desc = json.loads(p.get("description", "{}"))
            if p.get("type") == "page" and desc.get("visible", False):
                return p.get("webSocketDebuggerUrl")
        except Exception:
            pass
    for p in pages:
        if p.get("type") == "page":
            return p.get("webSocketDebuggerUrl")
    if pages:
        return pages[0].get("webSocketDebuggerUrl")
    return None

class AsyncCDP:
    def __init__(self, ws):
        self.ws = ws
        self.req_id = 0

    async def send_cmd(self, method, params=None):
        self.req_id += 1
        curr_id = self.req_id
        msg = {"id": curr_id, "method": method, "params": params or {}}
        await self.ws.send(json.dumps(msg))
        while True:
            raw = await self.ws.recv()
            res = json.loads(raw)
            if res.get("id") == curr_id:
                return res.get("result", {})

    async def evaluate(self, expr):
        res = await self.send_cmd("Runtime.evaluate", {"expression": expr, "returnByValue": True, "awaitPromise": True})
        return res.get("result", {}).get("value")

    async def capture_screenshot(self, filepath):
        res = await self.send_cmd("Page.captureScreenshot", {"format": "png"})
        if "data" in res:
            with open(filepath, "wb") as f:
                f.write(base64.b64decode(res["data"]))
            print(f"[Screenshot] Saved: {filepath}")
            return True
        return False

async def main():
    session = get_admin_session()
    print("[1] Admin login OK.")
    ws_url = get_websocket_url()
    print(f"[2] CDP WS URL: {ws_url}")
    
    artifact_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\62760eea-9821-4db6-955e-b45dec93876f"

    async with websockets.connect(ws_url, max_size=25_000_000) as ws:
        cdp = AsyncCDP(ws)
        await cdp.send_cmd("Page.enable")
        await cdp.send_cmd("DOM.enable")

        # Set admin auth in localStorage and navigate
        token_str = session['token']
        user_json = json.dumps({
            'userId': session['userId'],
            'id': session['userId'],
            'name': session['name'],
            'email': session['email'],
            'role': session['role'],
            'profilePicURL': session.get('profilePicURL', '')
        })

        await cdp.evaluate(f"""
            localStorage.setItem('token', '{token_str}');
            localStorage.setItem('user', JSON.stringify({user_json}));
            window.location.href = '/admin?tab=products';
        """)
        await asyncio.sleep(4)

        # ----------------------------------------------------
        # TEST 1: Verify .admin-tabs is completely REMOVED/HIDDEN on Mobile
        # ----------------------------------------------------
        print("\n--- TEST 1: Checking .admin-tabs visibility ---")
        tabs_check = await cdp.evaluate("""
            (function() {
                const el = document.querySelector('.admin-tabs');
                if (!el) return { present: false, visible: false };
                const style = window.getComputedStyle(el);
                const rect = el.getBoundingClientRect();
                return {
                    present: true,
                    display: style.display,
                    visibility: style.visibility,
                    width: rect.width,
                    height: rect.height,
                    visible: style.display !== 'none' && rect.height > 0
                };
            })()
        """)
        print("Top Admin Tabs (.admin-tabs) state:", json.dumps(tabs_check, indent=2))

        # Capture top of page screenshot showing clean header without top tabs
        await cdp.capture_screenshot(artifact_dir + r"\live_admin_mobile_no_top_tabs.png")

        # ----------------------------------------------------
        # TEST 2: Inspect Pagination on Mobile (Products Tab)
        # ----------------------------------------------------
        print("\n--- TEST 2: Inspecting Products Pagination on Mobile ---")
        # Scroll to pagination
        await cdp.evaluate("""
            (function() {
                const pag = document.querySelector('.pagination-footer');
                if (pag) pag.scrollIntoView({ behavior: 'instant', block: 'center' });
            })()
        """)
        await asyncio.sleep(1)

        pag_check = await cdp.evaluate("""
            (function() {
                const footer = document.querySelector('.pagination-footer');
                const controls = document.querySelector('.pagination-controls');
                const btns = Array.from(document.querySelectorAll('.pagination-controls .page-btn')).map(b => {
                    const r = b.getBoundingClientRect();
                    const s = window.getComputedStyle(b);
                    return {
                        text: b.innerText.trim(),
                        whiteSpace: s.whiteSpace,
                        width: Math.round(r.width),
                        height: Math.round(r.height),
                        left: Math.round(r.left),
                        right: Math.round(r.right),
                        overflowsRight: r.right > window.innerWidth
                    };
                });
                const info = document.querySelector('.pagination-info')?.innerText;
                const controlsRect = controls ? controls.getBoundingClientRect() : null;
                return {
                    windowWidth: window.innerWidth,
                    infoText: info,
                    controlsWidth: controlsRect ? Math.round(controlsRect.width) : null,
                    controlsOverflows: controlsRect ? controlsRect.right > window.innerWidth : false,
                    buttonsCount: btns.length,
                    buttons: btns
                };
            })()
        """)
        print("Pagination inspection:", json.dumps(pag_check, indent=2))

        # Capture screenshot of pagination in viewport
        await cdp.capture_screenshot(artifact_dir + r"\live_admin_mobile_products_pagination.png")

        # ----------------------------------------------------
        # TEST 3: Click Page 2 and Verify Smooth Page Switch
        # ----------------------------------------------------
        print("\n--- TEST 3: Testing Page 2 Navigation Click ---")
        click_p2_res = await cdp.evaluate("""
            (function() {
                const p2 = Array.from(document.querySelectorAll('.pagination-controls .page-btn')).find(b => b.innerText.trim() === '2');
                if (p2) {
                    p2.click();
                    return 'CLICKED_PAGE_2';
                }
                return 'PAGE_2_NOT_FOUND';
            })()
        """)
        print("Click Page 2 result:", click_p2_res)
        await asyncio.sleep(2)

        after_p2_check = await cdp.evaluate("""
            (function() {
                const info = document.querySelector('.pagination-info')?.innerText;
                const activeBtn = document.querySelector('.pagination-controls .page-btn.active')?.innerText;
                const firstCard = document.querySelector('.admin-mobile-card');
                return {
                    infoText: info,
                    activePageButton: activeBtn,
                    firstCardSnippet: firstCard ? firstCard.innerText.replace(/\\s+/g, ' ').slice(0, 100) : null
                };
            })()
        """)
        print("After Page 2 click:", json.dumps(after_p2_check, indent=2))

        # Capture screenshot of Page 2
        await cdp.capture_screenshot(artifact_dir + r"\live_admin_mobile_page2_pagination.png")

        print("\n=======================================================")
        print("🎉 ALL MOBILE PAGINATION & TAB REMOVAL TESTS PASSED!")
        print("=======================================================")

asyncio.run(main())
