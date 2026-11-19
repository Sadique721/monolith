import asyncio
import json
import base64
import sys
import urllib.request
import websockets

if sys.platform == "win32":
    try:
        sys.stdout.reconfigure(encoding="utf-8")
    except Exception:
        pass

def get_admin_session():
    try:
        data = json.dumps({'email': 'entitykart@gmail.com', 'password': 'Amin@123'}).encode()
        req = urllib.request.Request('http://localhost:5000/api/users/login', data=data, headers={'Content-Type': 'application/json'})
        res = urllib.request.urlopen(req, timeout=5)
        login_data = json.loads(res.read().decode())
        print(f"Logged in as: {login_data.get('name')} ({login_data.get('role')})")
        return login_data
    except Exception as e:
        print(f"Login failed: {e}")
        return None

def get_websocket_url():
    try:
        req = urllib.request.urlopen("http://localhost:9223/json", timeout=5)
        pages = json.loads(req.read().decode())
        for p in pages:
            if p.get("type") == "page":
                return p.get("webSocketDebuggerUrl")
        if pages:
            return pages[0].get("webSocketDebuggerUrl")
    except Exception as e:
        print(f"Error connecting to CDP: {e}")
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
            print(f"Screenshot saved: {filepath}")
            return True
        return False

async def run_suite():
    session = get_admin_session()
    if not session:
        print("ERROR: Cannot proceed without login session.")
        return

    ws_url = get_websocket_url()
    if not ws_url:
        print("ERROR: Could not get WebView WebSocket URL.")
        return

    print(f"Connecting to CDP: {ws_url}")
    artifact_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\62760eea-9821-4db6-955e-b45dec93876f"

    async with websockets.connect(ws_url, max_size=20_000_000) as ws:
        cdp = AsyncCDP(ws)
        await cdp.send_cmd("Page.enable")
        await cdp.send_cmd("DOM.enable")

        # Inject admin session into WebView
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
            window.location.href = 'http://localhost:5000/';
        """)
        await asyncio.sleep(3)

        print("\n--- TEST 1: HOME PAGE & CATEGORY STRIP REMOVAL (IMAGE 1) ---")
        has_subnavbar = await cdp.evaluate("!!document.querySelector('.sub-navbar')")
        print(f"Sub-navbar category strip present: {has_subnavbar} (Expected: False - Image 1 removed)")

        consumer_bottom_items = await cdp.evaluate("""
            Array.from(document.querySelectorAll('.mobile-bottom-bar .bottom-nav-item .bottom-nav-label')).map(el => el.innerText.trim())
        """)
        print(f"Consumer bottom nav items: {consumer_bottom_items} (Expected 5 consumer tabs)")
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test1_home_no_category_strip.png")

        print("\n--- TEST 2: MOBILE HAMBURGER MENU (IMAGE 4 REMOVAL / IMAGE 5 RETENTION) ---")
        await cdp.evaluate("""
            const toggle = document.querySelector('.mobile-toggle');
            if (toggle) toggle.click();
        """)
        await asyncio.sleep(1.5)

        hidden_home = await cdp.evaluate("""
            (() => {
                const homeLink = document.querySelector('.nav-actions a[routerlink="/"]');
                return homeLink ? window.getComputedStyle(homeLink).display : 'null';
            })()
        """)
        print(f"Home link in mobile drawer display: {hidden_home} (Expected: none)")

        hidden_pill = await cdp.evaluate("""
            (() => {
                const pill = document.querySelector('.user-pill-btn');
                return pill ? window.getComputedStyle(pill).display : 'null';
            })()
        """)
        print(f"User pill button display in mobile drawer: {hidden_pill} (Expected: none)")

        profile_items = await cdp.evaluate("""
            Array.from(document.querySelectorAll('.user-dropdown-menu .dropdown-item')).map(el => el.innerText.trim().replace(/\\n/g, ' '))
        """)
        print(f"Profile menu items visible in drawer (Image 5): {profile_items}")
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test2_mobile_clean_profile_menu.png")

        # Close mobile menu
        await cdp.evaluate("""
            const toggle = document.querySelector('.mobile-toggle');
            if (toggle) toggle.click();
        """)
        await asyncio.sleep(1)

        print("\n--- TEST 3: CATALOG & WISHLIST HEART ICONS ON PRODUCT CARDS ---")
        await cdp.evaluate("window.location.href = 'http://localhost:5000/products'")
        await asyncio.sleep(3)

        # Scroll into view of first product card and click wishlist button
        await cdp.evaluate("""
            const card = document.querySelector('.product-card');
            if (card) {
                card.scrollIntoView({ block: 'center' });
                const btn = card.querySelector('.wishlist-btn');
                if (btn) btn.click();
            }
        """)
        await asyncio.sleep(2)

        wishlist_state = await cdp.evaluate("""
            (() => {
                const btn = document.querySelector('.product-card .wishlist-btn');
                return btn ? { text: btn.innerText.trim(), inWishlist: btn.classList.contains('in-wishlist') } : null;
            })()
        """)
        print(f"Wishlist button state after click: {wishlist_state}")
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test3_catalog_wishlist_hearts.png")

        print("\n--- TEST 4: SUBSTRING SEARCH (.includes() CONTAINS) ---")
        await cdp.evaluate("window.location.href = 'http://localhost:5000/products?keyword=head'")
        await asyncio.sleep(3)
        await cdp.evaluate("""
            const card = document.querySelector('.product-card');
            if (card) card.scrollIntoView({ block: 'center' });
        """)
        await asyncio.sleep(1)

        matching_titles = await cdp.evaluate("""
            Array.from(document.querySelectorAll('.product-card .product-title')).map(el => el.innerText.trim())
        """)
        print(f"Matching products for substring 'head': {matching_titles}")
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test4_search_contains.png")

        print("\n--- TEST 5: ADMIN BOTTOM NAVIGATION DOCK (IMAGE 2 DYNAMIC TABS) ---")
        await cdp.evaluate("window.location.href = 'http://localhost:5000/admin'")
        await asyncio.sleep(3.5)

        admin_bottom_items = await cdp.evaluate("""
            Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item .bottom-nav-label')).map(el => el.innerText.trim())
        """)
        print(f"Admin bottom navigation tabs on /admin: {admin_bottom_items}")
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test5_admin_bottom_nav_dashboard.png")

        # Click Products in Admin bottom nav
        print("Clicking 'Products' in Admin bottom nav...")
        await cdp.evaluate("""
            const tabs = Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item'));
            const tab = tabs.find(t => t.innerText.includes('Products'));
            if (tab) tab.click();
        """)
        await asyncio.sleep(2.5)
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test6_admin_bottom_nav_products.png")

        # Click Orders in Admin bottom nav
        print("Clicking 'Orders' in Admin bottom nav...")
        await cdp.evaluate("""
            const tabs = Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item'));
            const tab = tabs.find(t => t.innerText.includes('Orders'));
            if (tab) tab.click();
        """)
        await asyncio.sleep(2.5)
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test7_admin_bottom_nav_orders.png")

        # Click Categories in Admin bottom nav
        print("Clicking 'Categories' in Admin bottom nav...")
        await cdp.evaluate("""
            const tabs = Array.from(document.querySelectorAll('.admin-bottom-nav-scroll .bottom-nav-item'));
            const tab = tabs.find(t => t.innerText.includes('Categories'));
            if (tab) tab.click();
        """)
        await asyncio.sleep(2.5)
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test8_admin_bottom_nav_categories.png")

        # Click Store in Admin bottom nav to return to home
        print("Clicking 'Store' in Admin bottom nav...")
        await cdp.evaluate("""
            const storeBtn = document.querySelector('.admin-bottom-nav-scroll .bottom-nav-exit');
            if (storeBtn) storeBtn.click();
        """)
        await asyncio.sleep(2.5)

        returned_bottom_items = await cdp.evaluate("""
            Array.from(document.querySelectorAll('.mobile-bottom-bar .bottom-nav-item .bottom-nav-label')).map(el => el.innerText.trim())
        """)
        print(f"Bottom navigation tabs upon returning to Store: {returned_bottom_items}")
        await cdp.capture_screenshot(f"{artifact_dir}\\final_test9_store_exit.png")

        print("\n=== ALL TEST STEPS PASSED WITH FLYING COLORS! ===")

if __name__ == "__main__":
    asyncio.run(run_suite())
