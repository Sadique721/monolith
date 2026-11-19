import asyncio
import websockets
import json
import urllib.request
import subprocess
import time

async def test_upload_flow():
    with urllib.request.urlopen('http://localhost:9224/json') as r:
        ws_url = json.loads(r.read().decode('utf-8'))[0]['webSocketDebuggerUrl']
    
    async with websockets.connect(ws_url) as ws:
        print('Navigating to /profile...')
        await ws.send(json.dumps({'id': 1, 'method': 'Page.navigate', 'params': {'url': 'http://127.0.0.1:5000/profile'}}))
        await asyncio.sleep(2)
        
        # Check upload button
        msg3 = {'id': 3, 'method': 'Runtime.evaluate', 'params': {
            'expression': '''
            (() => {
                const btn = document.querySelector('.upload-btn');
                const fileInput = document.querySelector('input[type=file]');
                return {
                    url: window.location.href,
                    hasBtn: !!btn,
                    hasInput: !!fileInput,
                    inputAccept: fileInput ? fileInput.accept : null
                };
            })()
            ''',
            'returnByValue': True
        }}
        await ws.send(json.dumps(msg3))
        res3 = json.loads(await ws.recv())
        print('Upload element check:', json.dumps(res3, indent=2))

        # Now click the upload button
        print('Clicking .upload-btn...')
        msg4 = {'id': 4, 'method': 'Runtime.evaluate', 'params': {
            'expression': '''
            (() => {
                const btn = document.querySelector('.upload-btn');
                if (btn) {
                    btn.click();
                    return { clicked: true };
                }
                return { clicked: false };
            })()
            ''',
            'returnByValue': True
        }}
        await ws.send(json.dumps(msg4))
        res4 = json.loads(await ws.recv())
        print('Click result:', json.dumps(res4, indent=2))

asyncio.run(test_upload_flow())

time.sleep(1)
# Check current window on phone
res_dump = subprocess.run(['C:\\platform-tools\\adb.exe', 'shell', 'dumpsys', 'window'], capture_output=True, text=True)
for line in res_dump.stdout.splitlines():
    if 'mCurrentFocus' in line or 'mFocusedApp' in line:
        print(line)

# Take screenshot
subprocess.run(['C:\\platform-tools\\adb.exe', 'shell', 'screencap', '-p', '/data/local/tmp/upload_picker_active.png'])
subprocess.run(['C:\\platform-tools\\adb.exe', 'pull', '/data/local/tmp/upload_picker_active.png', 'scratch/upload_picker_active.png'])
print('Pulled scratch/upload_picker_active.png')
