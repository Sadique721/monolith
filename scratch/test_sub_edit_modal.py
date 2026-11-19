import asyncio, json, websockets, urllib.request, time, subprocess, os

ADB_BIN = r'C:\platform-tools\adb.exe'
BRAIN_DIR = r'C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\362030b3-f425-43c6-9d4e-df1241e22dbd'

async def test():
    with urllib.request.urlopen('http://127.0.0.1:9224/json') as r:
        targets = json.loads(r.read())
        ws_url = [p for p in targets if p.get('type') == 'page'][0]['webSocketDebuggerUrl']
    async with websockets.connect(ws_url) as ws:
        async def eval_js(expr):
            msg_id = int(time.time() * 1000) % 1000000
            await ws.send(json.dumps({'id': msg_id, 'method': 'Runtime.evaluate', 'params': {'expression': expr, 'returnByValue': True}}))
            while True:
                res = json.loads(await ws.recv())
                if res.get('id') == msg_id:
                    return res.get('result', {}).get('result', {}).get('value')

        # Close any open modal
        await eval_js("const c = document.querySelector('.btn-modal-cancel, .delete-close-btn'); if (c) c.click();")
        await asyncio.sleep(1.0)

        # Click Subs button on first category
        await eval_js("""
        (() => {
            const subsBtn = Array.from(document.querySelectorAll('.btn-xs')).find(b => b.textContent.includes('Subs'));
            if (subsBtn) subsBtn.click();
        })()
        """)
        await asyncio.sleep(1.5)

        # Click edit on first subcategory
        res = await eval_js("""
        (() => {
            const subEdit = document.querySelector('.subcategory-card-row .btn-edit');
            if (subEdit) {
                subEdit.click();
                return 'Clicked subcategory edit';
            }
            return 'No sub edit found';
        })()
        """)
        print("Click sub edit:", res)
        await asyncio.sleep(1.2)

        # Capture screenshot
        device_path = '/data/local/tmp/verif_05b_admin_subcategory_edit_centered.png'
        local_path = os.path.join(BRAIN_DIR, 'verif_05b_admin_subcategory_edit_centered.png')
        subprocess.run([ADB_BIN, 'shell', 'screencap', '-p', device_path], check=True)
        subprocess.run([ADB_BIN, 'pull', device_path, local_path], check=True)
        print('Captured subcategory edit:', local_path)

        # Close modal
        await eval_js("const c = document.querySelector('.btn-modal-cancel, .delete-close-btn'); if (c) c.click();")

asyncio.run(test())
