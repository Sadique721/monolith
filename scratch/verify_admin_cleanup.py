import asyncio
import json
import urllib.request
import websockets
import subprocess
import os
import time

import sys
if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"
artifact_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04"

async def test_admin():
    req = urllib.request.Request("http://127.0.0.1:9222/json", headers={"Host": "localhost"})
    res = urllib.request.urlopen(req, timeout=3)
    tabs = json.loads(res.read().decode("utf-8"))
    tab = tabs[0]
    ws_url = tab["webSocketDebuggerUrl"].replace("ws://localhost/", "ws://127.0.0.1:9222/")
    print(f"Connecting to {ws_url}...")

    async with websockets.connect(ws_url) as ws:
        msg_id = 0
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp

        # Navigate to /admin
        print("Navigating to /admin...")
        await send("Runtime.evaluate", {"expression": "window.location.href = 'http://127.0.0.1:5000/admin';"})
        await asyncio.sleep(4)

        # Inspect headings on the page
        res = await send("Runtime.evaluate", {"expression": """
            ({
                h3s: Array.from(document.querySelectorAll('.chart-card h3')).map(e => e.innerText.trim()),
                h4s: Array.from(document.querySelectorAll('.chart-card h4')).map(e => e.innerText.trim()),
                hasCatalogBreakdown: !!document.body.innerText.includes('Catalog Category Breakdown'),
                hasTopProducts: !!document.body.innerText.includes('Top Products by Inventory'),
                hasOrderFunnel: !!document.body.innerText.includes('Order Lifecycle Conversion Funnel'),
                hasReviewsSentiment: !!document.body.innerText.includes('Reviews & Customer Sentiment'),
                hasRegisteredRoles: !!document.body.innerText.includes('Registered Accounts & Roles'),
                hasReturnsPipeline: !!document.body.innerText.includes('Returns & Exchange Pipeline'),
                hasTransactionHealth: !!document.body.innerText.includes('Transaction Settlement Health'),
                hasSalesTrajectory: !!document.body.innerText.includes('Sales & Revenue Trajectory'),
                hasInventoryValuation: !!document.body.innerText.includes('Inventory Valuation & Health'),
                hasOrderFulfillment: !!document.body.innerText.includes('Order Fulfillment Status Breakdown'),
                hasPaymentGateways: !!document.body.innerText.includes('Payment Gateways & Settlement Share')
            })
        """, "returnByValue": True})

        val = res["result"]["result"]["value"]
        print("\n--- DOM VERIFICATION RESULTS ---")
        print("Chart H3s present:", val["h3s"])
        print("Chart H4s present:", val["h4s"])
        print("hasCatalogBreakdown:", val["hasCatalogBreakdown"], "(Expected: False)")
        print("hasTopProducts:", val["hasTopProducts"], "(Expected: False)")
        print("hasOrderFunnel:", val["hasOrderFunnel"], "(Expected: False)")
        print("hasReviewsSentiment:", val["hasReviewsSentiment"], "(Expected: False)")
        print("hasRegisteredRoles:", val["hasRegisteredRoles"], "(Expected: False)")
        print("hasReturnsPipeline:", val["hasReturnsPipeline"], "(Expected: False)")
        print("hasTransactionHealth:", val["hasTransactionHealth"], "(Expected: False)")
        print("hasSalesTrajectory:", val["hasSalesTrajectory"], "(Expected: True)")
        print("hasInventoryValuation:", val["hasInventoryValuation"], "(Expected: True)")
        print("hasOrderFulfillment:", val["hasOrderFulfillment"], "(Expected: True)")
        print("hasPaymentGateways:", val["hasPaymentGateways"], "(Expected: True)")

        # Capture screenshots
        def cap(filename):
            local_p = os.path.join(artifact_dir, filename)
            subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/" + filename])
            subprocess.run([ADB, "pull", "/data/local/tmp/" + filename, local_p])
            print(f"Captured: {filename}")

        cap("admin_dashboard_cleaned_top.png")

        # Scroll down slightly
        await send("Runtime.evaluate", {"expression": "window.scrollBy(0, 600);"})
        await asyncio.sleep(1)
        cap("admin_dashboard_cleaned_mid.png")

        # Scroll down to bottom
        await send("Runtime.evaluate", {"expression": "window.scrollBy(0, 800);"})
        await asyncio.sleep(1)
        cap("admin_dashboard_cleaned_bottom.png")

asyncio.run(test_admin())
