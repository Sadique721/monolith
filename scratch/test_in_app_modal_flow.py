import asyncio
import json
import urllib.request
import websockets
import subprocess
import os
import sys
import time

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"
BRAIN_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ad452b36-ae70-4f4e-858f-688190445a04"

def get_cdp_ws_url():
    with urllib.request.urlopen("http://127.0.0.1:9223/json", timeout=5) as resp:
        targets = json.loads(resp.read().decode('utf-8'))
        for t in targets:
            if '8080' in t.get('url', '') or '5000' in t.get('url', ''):
                return t['webSocketDebuggerUrl']
        return targets[0]['webSocketDebuggerUrl']

def capture_screen(filename):
    device_path = f"/sdcard/{filename}"
    local_path = os.path.join(BRAIN_DIR, filename)
    subprocess.run([ADB, "shell", "screencap", "-p", device_path], check=True)
    subprocess.run([ADB, "pull", device_path, local_path], check=True)
    print(f"[+] Captured screenshot: {filename} -> {local_path}")
    return local_path

async def cdp_eval(ws, expr):
    msg_id = int(time.time() * 1000) % 1000000
    msg = {"id": msg_id, "method": "Runtime.evaluate", "params": {"expression": expr, "returnByValue": True}}
    await ws.send(json.dumps(msg))
    while True:
        res = await asyncio.wait_for(ws.recv(), timeout=15.0)
        data = json.loads(res)
        if data.get("id") == msg_id:
            return data.get("result", {}).get("result", {}).get("value")

async def run():
    ws_url = get_cdp_ws_url()
    print(f"Connecting to CDP: {ws_url}")
    
    async with websockets.connect(ws_url) as ws:
        print("[+] Connected to native app WebView!")
        
        # Navigate to homepage so normal header with bell icon is shown
        print("Navigating to http://127.0.0.1:8080/ ...")
        await cdp_eval(ws, "window.location.href = 'http://127.0.0.1:8080/'")
        await asyncio.sleep(3)
        
        curr_url = await cdp_eval(ws, "window.location.href")
        print(f"Current App URL: {curr_url}")
        
        # Check bell button in DOM
        bell_info = await cdp_eval(ws, """
        (() => {
            const bell = document.querySelector('.bell-btn') || document.querySelector('.notification-bell') || document.querySelector('button[aria-label*="notification"]');
            if (!bell) return { found: false, html: document.body.innerHTML.substring(0, 300) };
            return {
                found: true,
                className: bell.className,
                ariaLabel: bell.getAttribute('aria-label'),
                rect: bell.getBoundingClientRect()
            };
        })()
        """)
        print("Bell element info:", bell_info)
        
        # Click the bell button
        clicked = await cdp_eval(ws, """
        (() => {
            const bell = document.querySelector('.bell-btn') || document.querySelector('.notification-bell') || document.querySelector('button[aria-label*="notification"]');
            if (bell) {
                bell.click();
                return true;
            }
            return false;
        })()
        """)
        print("Bell clicked:", clicked)
        await asyncio.sleep(2)
        capture_screen("bell_dropdown_mobile.png")
        
        # Check notifications dropdown
        items_info = await cdp_eval(ws, """
        (() => {
            const dropdown = document.querySelector('.notifications-dropdown') || document.querySelector('.notification-panel');
            const items = Array.from(document.querySelectorAll('.notification-item, .notif-item, .notification-dropdown-item'));
            return {
                dropdownFound: !!dropdown,
                itemCount: items.length,
                firstThree: items.slice(0, 3).map(el => el.textContent.trim().substring(0, 80))
            };
        })()
        """)
        print("Notifications in dropdown:", json.dumps(items_info, indent=2))
        
        # Click the first notification (Order #68)
        click_notif = await cdp_eval(ws, """
        (() => {
            const items = Array.from(document.querySelectorAll('.notification-item, .notif-item, .notification-dropdown-item'));
            if (items.length > 0) {
                items[0].click();
                return items[0].textContent.trim().substring(0, 100);
            }
            return null;
        })()
        """)
        print("Clicked notification item:", click_notif)
        await asyncio.sleep(2)
        capture_screen("modal_opened_mobile.png")
        
        # Scroll modal down to inspect full breakdown and invoice link at the bottom
        await cdp_eval(ws, """
        (() => {
            const modalBody = document.querySelector('.modal-body') || document.querySelector('.notif-detail-modal') || document.querySelector('.modal-content');
            if (modalBody) {
                modalBody.scrollTop = modalBody.scrollHeight;
            }
            window.scrollTo(0, 500);
        })()
        """)
        await asyncio.sleep(1)
        capture_screen("modal_scrolled_mobile.png")
        
        # Complete audit of the open modal
        audit = await cdp_eval(ws, """
        (() => {
            const modal = document.querySelector('.notif-detail-modal') || document.querySelector('.notification-modal') || document.querySelector('.modal-dialog');
            if (!modal) return { modalFound: false, html: document.body.innerHTML.substring(0, 300) };
            
            // Badges & package items
            const packageBadges = Array.from(modal.querySelectorAll('.item-package-badge')).map(el => el.textContent.trim());
            const itemCards = Array.from(modal.querySelectorAll('.item-card-wrapper')).map(card => {
                return {
                    badge: card.querySelector('.item-package-badge')?.textContent?.trim(),
                    name: card.querySelector('.item-name')?.textContent?.trim(),
                    qty: card.querySelector('.item-qty')?.textContent?.trim(),
                    price: card.querySelector('.item-price')?.textContent?.trim(),
                    warranty: card.querySelector('.item-warranty-badge')?.textContent?.trim(),
                    subtotal: card.querySelector('.item-subtotal')?.textContent?.trim()
                };
            });
            
            // Specification lines in the dossier breakdown card
            const specLines = Array.from(modal.querySelectorAll('.spec-entry-line')).map(el => el.textContent.replace(/\\s+/g, ' ').trim());
            
            // Invoice download links in the entire modal
            const invoiceLinks = Array.from(modal.querySelectorAll('a[href*="/invoices/INV-"]'));
            const invoiceDetails = invoiceLinks.map(a => ({
                href: a.href,
                text: a.textContent.trim(),
                parentTitle: a.parentElement?.querySelector('.action-title')?.textContent?.trim()
            }));
            
            // Track Order links
            const trackLinks = Array.from(modal.querySelectorAll('a[href*="/orders/"], .track-link a')).map(a => a.textContent.trim());
            
            // Address & closing note
            const address = modal.querySelector('.dossier-address-block')?.textContent?.replace(/\\s+/g, ' ')?.trim();
            const closing = modal.querySelector('.dossier-closing-note')?.textContent?.trim();
            
            return {
                modalFound: true,
                packageItemsSectionCount: itemCards.length,
                itemCards: itemCards,
                specLinesCount: specLines.length,
                specLines: specLines,
                invoiceLinksCount: invoiceLinks.length,
                invoiceDetails: invoiceDetails,
                trackLinks: trackLinks,
                address: address,
                closingNote: closing
            };
        })()
        """)
        
        print("\n==================================================")
        print("IN-APP MODAL VERIFICATION AUDIT:")
        print("==================================================")
        print(json.dumps(audit, indent=2))
        return audit

if __name__ == "__main__":
    asyncio.run(run())
