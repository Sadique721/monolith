import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')
ADB = r"C:\platform-tools\adb.exe"
artifact_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04"

def cap(name):
    dev = f"/sdcard/{name}"
    loc = os.path.join(artifact_dir, name)
    subprocess.run([ADB, "shell", f"screencap -p {dev}"], check=True)
    subprocess.run([ADB, "pull", dev, loc], check=True)
    subprocess.run([ADB, "shell", f"rm {dev}"], check=True)
    print(f"[SCREENSHOT] Saved: {loc}")

async def run_tests():
    req = urllib.request.urlopen("http://127.0.0.1:9223/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    ws_url = tabs[0]["webSocketDebuggerUrl"]

    async with websockets.connect(ws_url) as ws:
        msg_id = 0
        async def call(expr, await_promise=False):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({
                "id": msg_id,
                "method": "Runtime.evaluate",
                "params": {"expression": expr, "returnByValue": True, "awaitPromise": await_promise}
            }))
            while True:
                res = json.loads(await ws.recv())
                if res.get("id") == msg_id:
                    return res.get("result", {}).get("result", {}).get("value")

        print("\n==========================================")
        print("TEST 1: SINGLE ITEM PURCHASE NOTIFICATION")
        print("==========================================")

        # 1. Place a single item order via API or buy-now
        token = await call("localStorage.getItem('token') || localStorage.getItem('jwt') || localStorage.getItem('auth_token')")
        user = await call("localStorage.getItem('currentUser') || localStorage.getItem('user')")
        
        buy_res = await call("""
        (async () => {
            const token = localStorage.getItem('token') || localStorage.getItem('jwt') || localStorage.getItem('auth_token');
            const res = await fetch('/api/orders/buy-now', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': 'Bearer ' + token
                },
                body: JSON.stringify({
                    productId: 1,
                    quantity: 1,
                    addressId: 1,
                    paymentMethod: 'COD'
                })
            });
            return await res.json();
        })()
        """, await_promise=True)
        print("Single-Item Buy Now Result:", buy_res)
        order_id = buy_res.get('orderId')
        print(f"Created Single-Item Order #{order_id}")

        # Wait 3 seconds for async notifications and polling
        print("Waiting 4 seconds for polling & background event dispatch...")
        await asyncio.sleep(4)

        # Check badge
        badge = await call("document.querySelector('.notif-badge')?.innerText || 'NO_BADGE'")
        print(f"[BELL BADGE AFTER SINGLE BUY]: {badge}")

        # Open Bell Panel
        print("Opening Bell Panel...")
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(1)

        cap("single_item_bell_dropdown.png")

        # Check top notification in dropdown
        top_notif = await call("""
        (() => {
            const first = document.querySelector('.notif-item');
            if (!first) return null;
            return {
                title: first.querySelector('.notif-item-title')?.innerText || '',
                message: first.querySelector('.notif-item-message')?.innerText || '',
                time: first.querySelector('.notif-item-time')?.innerText || ''
            };
        })()
        """)
        print("Top Notification in Dropdown:", top_notif)

        # Click top notification to open Universal Modal
        print("Clicking notification to open Universal Modal...")
        await call("document.querySelector('.notif-item')?.click()")
        await asyncio.sleep(1.5)

        cap("single_item_modal_view.png")

        # Verify modal content
        modal_info = await call("""
        (() => {
            const modal = document.querySelector('.notif-modal-card');
            if (!modal) return { open: false };
            const items = Array.from(modal.querySelectorAll('.item-card-wrapper')).map(el => ({
                name: el.querySelector('.item-card-name')?.innerText?.trim() || '',
                price: el.querySelector('.item-card-price')?.innerText?.trim() || ''
            }));
            const invLink = modal.querySelector('.invoice-link a')?.href || '';
            const invText = modal.querySelector('.invoice-link')?.innerText?.trim() || '';
            const total = modal.querySelector('.amount-large')?.innerText?.trim() || '';
            return {
                open: true,
                title: modal.querySelector('.modal-title')?.innerText?.trim(),
                itemsCount: items.length,
                items: items,
                total: total,
                hasInvoiceLink: !!invLink,
                invLink: invLink
            };
        })()
        """)
        print("Single-Item Modal Info:", json.dumps(modal_info, indent=2))

        # Close modal
        await call("document.querySelector('.btn-close-modal')?.click() || document.querySelector('.notif-modal-backdrop')?.click()")
        await asyncio.sleep(1)

        print("\n==========================================")
        print("TEST 2: MULTI-ITEM PURCHASE (3 ITEMS) PARITY")
        print("==========================================")

        multi_res = await call("""
        (async () => {
            const token = localStorage.getItem('token') || localStorage.getItem('jwt') || localStorage.getItem('auth_token');
            const res = await fetch('/api/orders', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': 'Bearer ' + token
                },
                body: JSON.stringify({
                    customerId: 1,
                    addressId: 1,
                    paymentMode: 'COD',
                    totalAmount: 15499.0,
                    items: [
                        { productId: 1, quantity: 1, price: 12999.0 },
                        { productId: 2, quantity: 2, price: 1000.0 },
                        { productId: 3, quantity: 1, price: 500.0 }
                    ]
                })
            });
            return await res.json();
        })()
        """, await_promise=True)
        print("Multi-Item Order Result:", multi_res)
        multi_order_id = multi_res.get('orderId')
        print(f"Created Multi-Item Order #{multi_order_id}")

        await asyncio.sleep(4)

        # Open Bell Panel
        print("Opening Bell Panel for Multi-Item...")
        await call("document.querySelector('.notif-bell-btn')?.click()")
        await asyncio.sleep(1)

        # Click top notification to open Universal Modal
        print("Clicking multi-item notification to open modal...")
        await call("document.querySelector('.notif-item')?.click()")
        await asyncio.sleep(1.5)

        cap("multi_item_modal_view.png")

        multi_modal_info = await call("""
        (() => {
            const modal = document.querySelector('.notif-modal-card');
            if (!modal) return { open: false };
            const items = Array.from(modal.querySelectorAll('.item-card-wrapper')).map(el => ({
                kicker: el.querySelector('.item-package-kicker')?.innerText?.trim() || '',
                name: el.querySelector('.item-card-name')?.innerText?.trim() || '',
                price: el.querySelector('.item-card-price')?.innerText?.trim() || ''
            }));
            const invLinks = Array.from(modal.querySelectorAll('.invoice-link a')).map(a => a.href);
            return {
                open: true,
                title: modal.querySelector('.modal-title')?.innerText?.trim(),
                itemsCount: items.length,
                items: items,
                invoiceLinksCount: invLinks.length,
                invLink: invLinks[0] || null
            };
        })()
        """)
        print("Multi-Item Modal Info:", json.dumps(multi_modal_info, indent=2))

        # Close modal
        await call("document.querySelector('.btn-close-modal')?.click() || document.querySelector('.notif-modal-backdrop')?.click()")

asyncio.run(run_tests())
