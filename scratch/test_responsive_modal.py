import asyncio
import websockets
import json
import urllib.request
import subprocess
import time

async def test_responsive():
    with urllib.request.urlopen('http://localhost:9224/json') as r:
        ws_url = json.loads(r.read().decode('utf-8'))[0]['webSocketDebuggerUrl']
    
    async with websockets.connect(ws_url) as ws:
        # Reload
        print('Reloading page...')
        await ws.send(json.dumps({'id': 1, 'method': 'Page.reload', 'params': {'ignoreCache': True}}))
        await asyncio.sleep(2.5)

        # Open bell dropdown
        print('Opening bell dropdown...')
        msg2 = {'id': 2, 'method': 'Runtime.evaluate', 'params': {
            'expression': '''
            (() => {
                const bell = document.querySelector('.notif-bell-btn');
                if (bell) bell.click();
                return { bellClicked: !!bell };
            })()
            ''',
            'returnByValue': True
        }}
        await ws.send(json.dumps(msg2))
        res2 = json.loads(await ws.recv())
        print('Bell clicked:', res2)
        await asyncio.sleep(0.6)

        # Open Wishlist notification
        print('Clicking Wishlist notification...')
        msg3 = {'id': 3, 'method': 'Runtime.evaluate', 'params': {
            'expression': '''
            (() => {
                const items = document.querySelectorAll('.notif-item');
                let target = items[0];
                for (const item of items) {
                    if (item.textContent.includes('Wishlist')) {
                        target = item;
                        break;
                    }
                }
                if (target) target.click();
                return { targetClicked: !!target };
            })()
            ''',
            'returnByValue': True
        }}
        await ws.send(json.dumps(msg3))
        res3 = json.loads(await ws.recv())
        print('Notification clicked:', res3)
        await asyncio.sleep(0.8)

        # Inspect modal and bottom bar metrics
        msg4 = {'id': 4, 'method': 'Runtime.evaluate', 'params': {
            'expression': '''
            (() => {
                const modal = document.querySelector('.notif-modal-card');
                const backdrop = document.querySelector('.notif-modal-backdrop');
                const bottomBar = document.querySelector('.mobile-bottom-bar');
                const footer = document.querySelector('.modal-card-footer');
                const body = document.querySelector('.modal-card-body');
                const closeBtn = document.querySelector('.btn-modal-close');
                return {
                    hasModal: !!modal,
                    modalOffsetH: modal ? modal.offsetHeight : 0,
                    modalMaxH: modal ? window.getComputedStyle(modal).maxHeight : null,
                    backdropH: backdrop ? backdrop.offsetHeight : 0,
                    bodyH: body ? body.offsetHeight : 0,
                    footerH: footer ? footer.offsetHeight : 0,
                    hasBottomBarInDOM: !!bottomBar,
                    bottomBarDisplay: bottomBar ? window.getComputedStyle(bottomBar).display : 'none',
                    hasCloseBtn: !!closeBtn,
                    closeBtnVisible: closeBtn ? (closeBtn.offsetWidth > 0 && closeBtn.offsetHeight > 0) : false
                };
            })()
            ''',
            'returnByValue': True
        }}
        await ws.send(json.dumps(msg4))
        res4 = json.loads(await ws.recv())
        print('Modal & Bottom Bar Metrics:', json.dumps(res4, indent=2))

asyncio.run(test_responsive())

time.sleep(0.5)
# Screencap
subprocess.run(['C:\\platform-tools\\adb.exe', 'shell', 'screencap', '-p', '/data/local/tmp/modal_no_bottom_bar.png'])
subprocess.run(['C:\\platform-tools\\adb.exe', 'pull', '/data/local/tmp/modal_no_bottom_bar.png', 'scratch/modal_no_bottom_bar.png'])
print('Pulled scratch/modal_no_bottom_bar.png')
