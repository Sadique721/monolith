import urllib.request
import websockets
import asyncio
import json
import sys
import subprocess
import os

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04"

def capture(name):
    dev = f"/sdcard/{name}"
    loc = os.path.join(BRAIN_DIR, name)
    subprocess.run([ADB, "shell", "screencap", "-p", dev], check=True)
    subprocess.run([ADB, "pull", dev, loc], check=True)
    print(f"[+] Screenshot saved: {name} -> {loc}")

async def eval_js(ws, expr, timeout=15.0):
    msg_id = int(asyncio.get_event_loop().time() * 1000) % 1000000
    msg = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await asyncio.wait_for(ws.recv(), timeout=timeout)
        data = json.loads(res)
        if data.get("id") == msg_id:
            return data.get("result", {}).get("result", {}).get("value")

async def main():
    r = urllib.request.urlopen("http://127.0.0.1:9223/json")
    targets = json.loads(r.read().decode())
    ws_url = targets[0]["webSocketDebuggerUrl"]
    print(f"Connecting to CDP: {ws_url}")
    
    async with websockets.connect(ws_url) as ws:
        print("[+] Connected to WebView!")
        
        # 1. Reload the page completely to get fresh bundle
        print("Reloading page to fetch updated Angular bundle...")
        await eval_js(ws, "window.location.href = 'http://127.0.0.1:8080/?cachebust=' + Date.now()")
        await asyncio.sleep(4)
        
        # 2. Check if bell button is present
        bell_status = await eval_js(ws, """
        (() => {
            const bell = document.querySelector('.notif-bell-btn');
            if (bell) {
                bell.click();
                return { found: true, count: bell.querySelector('.notif-badge')?.textContent?.trim() };
            }
            return { found: false };
        })()
        """)
        print("Bell button click result:", bell_status)
        await asyncio.sleep(2)
        capture("app_bell_dropdown.png")
        
        # 3. Click the first notification item
        click_status = await eval_js(ws, """
        (() => {
            const first = document.querySelector('.notif-item');
            if (first) {
                first.click();
                return first.querySelector('.notif-title')?.textContent?.trim();
            }
            return 'NO_NOTIF_ITEM';
        })()
        """)
        print("Clicked notification:", click_status)
        await asyncio.sleep(2)
        capture("app_modal_top.png")
        
        # 4. Dump the modal outerHTML to verify template
        html = await eval_js(ws, 'document.querySelector(".notif-modal-card")?.outerHTML || "NO_MODAL"')
        with open('scratch/modal_dump_updated.html', 'w', encoding='utf-8') as f:
            f.write(html)
        print(f"Dumped modal outerHTML ({len(html)} chars) to scratch/modal_dump_updated.html")
        
        # 5. Extract structured audit details
        audit = await eval_js(ws, """
        (() => {
            const modal = document.querySelector('.notif-modal-card');
            if (!modal) return { modalFound: false };
            
            // Package items section
            const packageSection = modal.querySelector('.modal-items-section');
            const packageTitle = packageSection?.querySelector('.section-title')?.textContent?.trim();
            const items = Array.from(modal.querySelectorAll('.item-card-wrapper')).map(c => ({
                badge: c.querySelector('.item-package-badge')?.textContent?.trim(),
                name: c.querySelector('.item-name')?.textContent?.trim(),
                qty: c.querySelector('.item-qty')?.textContent?.trim(),
                price: c.querySelector('.item-price')?.textContent?.trim(),
                warranty: c.querySelector('.item-warranty-badge')?.textContent?.trim(),
                subtotal: c.querySelector('.item-subtotal')?.textContent?.trim()
            }));
            
            // Dossier breakdown card
            const dossier = modal.querySelector('.order-specs-dossier-card');
            const specLines = Array.from(dossier ? dossier.querySelectorAll('.spec-entry-line') : []).map(s => s.textContent.replace(/\\s+/g, ' ').trim());
            
            // Invoice download links in the entire modal
            const invoiceLinks = Array.from(modal.querySelectorAll('.invoice-link a, a[href*="/invoices/"]')).map(a => ({
                href: a.href,
                text: a.textContent.trim(),
                parentTitle: a.parentElement?.querySelector('.action-title')?.textContent?.trim()
            }));
            
            // Track order links
            const trackLinks = Array.from(modal.querySelectorAll('.track-link a, a[href*="/orders/"]')).map(a => a.textContent.trim());
            
            // Delivery address
            const addr = modal.querySelector('.dossier-address-block')?.textContent?.replace(/\\s+/g, ' ')?.trim();
            
            // Closing note
            const closing = modal.querySelector('.dossier-closing-note')?.textContent?.trim();
            
            return {
                modalFound: true,
                packageSectionTitle: packageTitle,
                packageItemsCount: items.length,
                packageItems: items,
                hasDossierCard: !!dossier,
                specLinesCount: specLines.length,
                specLines: specLines,
                invoiceLinksCount: invoiceLinks.length,
                invoiceLinks: invoiceLinks,
                trackLinks: trackLinks,
                address: addr,
                closingNote: closing
            };
        })()
        """)
        
        print("\n==================================================")
        print("STRUCTURED AUDIT RESULTS:")
        print("==================================================")
        print(json.dumps(audit, indent=2))
        
        # 6. Scroll to bottom and capture bottom screenshot
        scroll_status = await eval_js(ws, """
        (() => {
            const body = document.querySelector('.modal-card-body') || document.querySelector('.notif-modal-card');
            if (body) {
                body.scrollTop = body.scrollHeight;
                return 'Scrolled to ' + body.scrollTop;
            }
            return 'No body';
        })()
        """)
        print("Scroll status:", scroll_status)
        await asyncio.sleep(1)
        capture("app_modal_bottom.png")

if __name__ == "__main__":
    asyncio.run(main())
