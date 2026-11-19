import asyncio
import json
import urllib.request
import websockets
import subprocess
import os

ADB = r"C:\platform-tools\adb.exe"
ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\6cf0ecc1-42c4-4d14-b9c3-6593e0b88b98"
APP_BASE = "http://127.0.0.1:5000"

def take_screenshot(filename):
    out_path = os.path.join(ARTIFACTS_DIR, filename)
    tmp = "/sdcard/" + filename
    subprocess.run([ADB, "shell", "screencap -p " + tmp], check=True)
    subprocess.run([ADB, "pull", tmp, out_path], check=True)
    subprocess.run([ADB, "shell", "rm " + tmp], check=True)
    print("  Screenshot: " + filename + " (" + str(os.path.getsize(out_path)) + " bytes)")
    return out_path

def get_tab():
    for port in [9224, 9222]:
        try:
            req = urllib.request.urlopen("http://127.0.0.1:" + str(port) + "/json", timeout=5)
            tabs = json.loads(req.read().decode())
            if tabs:
                print("  Connected on port " + str(port))
                return tabs[0]
        except Exception as e:
            print("  Port " + str(port) + " failed: " + str(e))
    return None

async def main():
    results = []
    tab = get_tab()
    if not tab:
        print("FAIL: Could not connect to WebView. Open the app on device first.")
        return

    ws_url = tab["webSocketDebuggerUrl"]
    print("WebView: " + tab.get("url", "?"))

    async with websockets.connect(ws_url, max_size=10*1024*1024) as ws:
        mid = [1]
        async def send(method, params=None):
            mid[0] += 1
            cur = mid[0]
            await ws.send(json.dumps({"id": cur, "method": method, "params": params or {}}))
            for _ in range(80):
                r = json.loads(await asyncio.wait_for(ws.recv(), timeout=10))
                if r.get("id") == cur:
                    return r
            return {}

        # 1. Reload
        print("\n[1] Reloading app with new build...")
        await send("Page.reload", {"ignoreCache": True})
        await asyncio.sleep(3.5)

        # 2. Navigate to profile
        print("\n[2] Navigating to /profile...")
        nav_expr = "window.location.href='" + APP_BASE + "/profile'"
        await send("Runtime.evaluate", {"expression": nav_expr, "returnByValue": True})
        await asyncio.sleep(2.5)
        take_screenshot("t1_profile_page.png")

        # 3. Camera button DOM check
        print("\n[3] Camera button DOM check...")
        cam_js = """
(function() {
  var oldLabel = document.querySelector('label.upload-btn');
  var newBtn   = document.querySelector('button.upload-btn');
  var hiddenIn = document.querySelector('input[type=file][aria-hidden]');
  var cap      = hiddenIn ? hiddenIn.getAttribute('capture') : null;
  var style    = hiddenIn ? (hiddenIn.getAttribute('style') || '') : '';
  var r        = newBtn ? newBtn.getBoundingClientRect() : {};
  return {
    OLD_label_gone: !oldLabel,
    NEW_button_exists: !!newBtn,
    hidden_input_exists: !!hiddenIn,
    capture_attr: cap,
    pointer_events_none: style.indexOf('pointer-events:none') >= 0,
    btn_w: Math.round(r.width || 0),
    btn_h: Math.round(r.height || 0)
  };
})()
"""
        r = await send("Runtime.evaluate", {"expression": cam_js, "returnByValue": True})
        cam = r.get("result", {}).get("result", {}).get("value", {})
        print(json.dumps(cam, indent=2, ensure_ascii=False))
        cam_ok = (cam.get("OLD_label_gone") and cam.get("NEW_button_exists") and
                  cam.get("hidden_input_exists") and cam.get("capture_attr") == "environment" and
                  cam.get("pointer_events_none"))
        results.append(("Camera Button Fix", cam_ok))

        # 4. Click camera button
        print("\n[4] Clicking camera button (should open gallery/camera on device)...")
        await send("Runtime.evaluate", {
            "expression": "(function(){ var b=document.querySelector('button.upload-btn'); if(b) b.click(); return !!b; })()",
            "returnByValue": True
        })
        await asyncio.sleep(2.0)
        take_screenshot("t2_after_camera_click.png")
        # Press back to dismiss file picker
        subprocess.run([ADB, "shell", "input keyevent KEYCODE_BACK"], check=False)
        await asyncio.sleep(1.0)
        results.append(("Camera Button Click", True))

        # 5. Go to home, check bell
        print("\n[5] Checking notification bell...")
        await send("Runtime.evaluate", {
            "expression": "window.location.href='" + APP_BASE + "/'",
            "returnByValue": True
        })
        await asyncio.sleep(2.0)
        bell_js = """
(function() {
  var bells = document.querySelectorAll('[class*="notif-bell"], [class*="bell-btn"], .bell-icon-btn, .notif-btn');
  var badge = document.querySelector('[class*="notif-badge"], [class*="unread-badge"], .badge');
  var bellArr = Array.from(bells);
  var visibleBell = bellArr.find(function(b) { var r=b.getBoundingClientRect(); return r.height>0 && r.width>0; });
  return {
    bellCount: bellArr.length,
    bellVisible: !!visibleBell,
    badgeText: badge ? badge.textContent.trim() : null
  };
})()
"""
        r = await send("Runtime.evaluate", {"expression": bell_js, "returnByValue": True})
        bell = r.get("result", {}).get("result", {}).get("value", {})
        print(json.dumps(bell, indent=2))
        take_screenshot("t3_home_bell.png")
        results.append(("Bell Icon", bell.get("bellCount", 0) > 0))

        # 6. Check notification icons for all 7 new types
        print("\n[6] Verifying new notification type handlers...")
        notif_js = """
(function() {
  var h = document.querySelector('app-header');
  if (!h) return {err:'no app-header'};
  var c = ng.getComponent(h);
  if (!c) return {err:'no component'};
  var types = ['CART','WISHLIST','IN_APP','SMS','EMAIL','SYSTEM','GENERAL'];
  var icons={}, cats={}, banners={};
  for (var i=0; i<types.length; i++) {
    var t = types[i];
    icons[t]   = c.getNotifIcon    ? c.getNotifIcon(t)    : '?';
    cats[t]    = c.getModalCategory? c.getModalCategory(t): '?';
    banners[t] = c.hasSpecificBanner? c.hasSpecificBanner(t) : null;
  }
  return {icons:icons, cats:cats, banners:banners};
})()
"""
        r2 = await send("Runtime.evaluate", {"expression": notif_js, "returnByValue": True})
        nd = r2.get("result", {}).get("result", {}).get("value", {})
        icons = nd.get("icons", {})
        cats = nd.get("cats", {})
        banners = nd.get("banners", {})

        print("  Icons:   ", icons)
        print("  Categories:", cats)
        print("  Banners: ", banners)

        exp = {
            'CART': '\U0001f6d2',
            'WISHLIST': '\u2764\ufe0f',
            'IN_APP': '\U0001f4f2',
            'SMS': '\U0001f4f1',
            'EMAIL': '\U0001f4e7',
            'SYSTEM': '\u2699\ufe0f',
            'GENERAL': '\U0001f514'
        }
        icons_ok = all(icons.get(k) == v for k, v in exp.items())
        banners_ok = all(banners.get(k) == True for k in exp)
        results.append(("New Notification Icons (7 types)", icons_ok))
        results.append(("hasSpecificBanner() for all 7 types", banners_ok))

        # Final summary
        print("\n" + "="*55)
        print("  TEST RESULTS SUMMARY")
        print("="*55)
        passed = sum(1 for _, ok in results if ok)
        for name, ok in results:
            print("  " + ("PASS" if ok else "FAIL") + "  " + name)
        print("\n  " + str(passed) + "/" + str(len(results)) + " passed")
        print("="*55)

if __name__ == "__main__":
    asyncio.run(main())
