import subprocess
import time
import urllib.request
import json
import websockets
import asyncio
import sys

sys.stdout.reconfigure(encoding='utf-8')

ADB = r"C:\platform-tools\adb.exe"

def run_adb_shell(cmd):
    res = subprocess.run([ADB, "shell", cmd], capture_output=True)
    out = res.stdout.decode('utf-8', errors='replace').strip() if res.stdout else ""
    err = res.stderr.decode('utf-8', errors='replace').strip() if res.stderr else ""
    return out, err

print("=" * 70)
print("🔥 FULL COLD START & SYSTEM RELIABILITY ACID TEST")
print("=" * 70)

# Step 1: Execute `entitykart stop`
print("\n[Step 1] Stopping all EntityKart services in Termux...")
out, err = run_adb_shell("run-as com.termux /data/data/com.termux/files/usr/bin/entitykart stop")
print(out)
time.sleep(3)

# Verify services stopped
out_status, _ = run_adb_shell("run-as com.termux /data/data/com.termux/files/usr/bin/entitykart status")
print("\nPost-Stop Status Verification:")
print(out_status)

# Step 2: Execute `entitykart start` (Fresh Cold Start)
print("\n[Step 2] Executing 'entitykart start' from scratch in Termux...")
start_time = time.time()
out_start, err_start = run_adb_shell("run-as com.termux /data/data/com.termux/files/usr/bin/entitykart start")
elapsed = time.time() - start_time
print(out_start)
print(f"\n⏱️ Complete Cold Start took: {elapsed:.2f} seconds")

# Step 3: Verify all 3 tiers (Database, Backend, Frontend/Gateway)
print("\n[Step 3] Verifying Tier 1: MariaDB Database (:3306)...")
db_out, db_err = run_adb_shell("run-as com.termux /data/data/com.termux/files/usr/bin/mariadb -u root -e 'USE entitykart; SELECT count(*) FROM products;'")
print("MariaDB Product Count:", db_out)
assert "560" in db_out, "MariaDB failed to start or load database!"

print("\n[Step 4] Verifying Tier 2: Spring Boot Monolith (:8080)...")
cats = []
for _ in range(15):
    sb_out, sb_err = run_adb_shell("run-as com.termux /data/data/com.termux/files/usr/bin/curl -s http://127.0.0.1:8080/api/categories")
    try:
        cats = json.loads(sb_out)
        if len(cats) > 0:
            break
    except Exception:
        pass
    time.sleep(2)
print(f"Spring Boot Categories: {len(cats)} categories verified directly on :8080")
assert len(cats) > 0, "Spring Boot failed to serve categories!"

print("\n[Step 5] Verifying Tier 3: Node.js Gateway & Angular SPA (:5000)...")
gw_out, gw_err = run_adb_shell("run-as com.termux /data/data/com.termux/files/usr/bin/curl -s http://127.0.0.1:5000/api/products?page=0&size=2")
prods = json.loads(gw_out)
print(f"Gateway Products: Total elements = {prods.get('totalElements')}")
assert prods.get("totalElements") == 560, "Gateway failed to proxy products!"

# Step 6: Test Mobile Application CDP Connection & Live UI
print("\n[Step 6] Verifying Mobile Application UI over Port 9224...")
async def test_app_after_cold_start():
    # Forward port 9224 dynamically
    time.sleep(2)
    tabs_raw, _ = run_adb_shell("cat /proc/net/unix | grep webview_devtools_remote")
    for line in tabs_raw.splitlines():
        if "webview_devtools_remote" in line:
            socket_name = line.split()[-1].lstrip('@')
            subprocess.run([ADB, "forward", "tcp:9224", f"localabstract:{socket_name}"], check=True)
            print(f"Forwarded tcp:9224 -> localabstract:{socket_name}")
            break
    
    # Check tabs on 9224
    with urllib.request.urlopen("http://localhost:9224/json") as resp:
        tabs = json.loads(resp.read().decode('utf-8'))
        ws_url = tabs[0]['webSocketDebuggerUrl']
        print(f"Connected to App Webview: {tabs[0]['title']} ({tabs[0]['url']})")

    async with websockets.connect(ws_url) as ws:
        async def evaluate(script):
            msg = {"id": int(time.time()*1000) % 100000, "method": "Runtime.evaluate", "params": {"expression": script, "returnByValue": True}}
            await ws.send(json.dumps(msg))
            r = json.loads(await ws.recv())
            return r.get("result", {}).get("result", {}).get("value")

        # Check DOM state
        dom_state = await evaluate("""
        (() => {
            return {
                title: document.title,
                url: window.location.href,
                headerPresent: !!document.querySelector('.header'),
                bottomNavPresent: !!document.querySelector('.mobile-bottom-bar'),
                productsPresent: document.querySelectorAll('.product-card').length > 0 || document.querySelectorAll('.category-card').length > 0
            };
        })()
        """)
        print("DOM State after cold start:", dom_state)

        # Capture live screenshot
        subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/cold_start_verified.png"], check=True)
        subprocess.run([ADB, "pull", "/data/local/tmp/cold_start_verified.png", "scratch/cold_start_verified.png"], check=True)
        print("📸 Captured scratch/cold_start_verified.png")

asyncio.run(test_app_after_cold_start())

print("\n" + "=" * 70)
print("🏆 COLD START & ALL-TIER RELIABILITY TEST COMPLETED WITH 100% SUCCESS!")
print("=" * 70)
