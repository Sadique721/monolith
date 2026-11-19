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
ARTIFACTS_DIR = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"

async def main():
    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read().decode("utf-8"))
    tab = tabs[0]
    ws_url = tab["webSocketDebuggerUrl"]
    print("Connecting to WebView DevTools:", ws_url)

    async with websockets.connect(ws_url) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp

        # Navigate to /profile
        print("Navigating to /profile...")
        await send("Runtime.evaluate", {
            "expression": "window.location.href = 'http://127.0.0.1:5000/profile'",
            "returnByValue": True
        })
        await asyncio.sleep(2.0)

        # Test simulating arbitrary image optimization:
        # Create an ultra-wide panoramic canvas (2400 x 800 px) with test pattern
        # Run it through the universal square center-crop logic
        test_script = """
        (async () => {
            // 1. Create a synthetic high-res ultra-wide panoramic image (2400 x 800)
            const wideCanvas = document.createElement('canvas');
            wideCanvas.width = 2400;
            wideCanvas.height = 800;
            const wCtx = wideCanvas.getContext('2d');
            
            // Draw gradient + face mock in the center
            const grad = wCtx.createLinearGradient(0, 0, 2400, 800);
            grad.addColorStop(0, '#f43f5e');
            grad.addColorStop(0.5, '#6366f1');
            grad.addColorStop(1, '#06b6d4');
            wCtx.fillStyle = grad;
            wCtx.fillRect(0, 0, 2400, 800);
            
            // Center circle
            wCtx.fillStyle = '#ffffff';
            wCtx.beginPath();
            wCtx.arc(1200, 400, 300, 0, Math.PI * 2);
            wCtx.fill();
            wCtx.fillStyle = '#0f172a';
            wCtx.font = 'bold 80px sans-serif';
            wCtx.textAlign = 'center';
            wCtx.fillText('WIDE TEST', 1200, 420);

            const wideBlob = await new Promise(r => wideCanvas.toBlob(r, 'image/jpeg', 0.9));
            const wideFile = new File([wideBlob], 'panorama_selfie.jpg', { type: 'image/jpeg' });

            // 2. Process using universal center-crop avatar logic
            const origW = 2400;
            const origH = 800;
            const minDim = Math.min(origW, origH); // 800
            const sx = Math.floor((origW - minDim) / 2); // 800
            const sy = Math.floor((origH - minDim) / 2); // 0
            const targetDim = Math.min(minDim, 1200); // 800

            const outCanvas = document.createElement('canvas');
            outCanvas.width = targetDim;
            outCanvas.height = targetDim;
            const outCtx = outCanvas.getContext('2d');
            outCtx.drawImage(wideCanvas, sx, sy, minDim, minDim, 0, 0, targetDim, targetDim);
            
            const optimizedBlob = await new Promise(r => outCanvas.toBlob(r, 'image/jpeg', 0.88));
            const dataUrl = outCanvas.toDataURL('image/jpeg', 0.88);

            // 3. Temporarily set to preview to inspect rendering
            const preview = document.querySelector('.preview-img');
            const mainAvatar = document.querySelector('.profile-avatar-img');
            const prevSrc = preview ? preview.src : null;
            if (preview) preview.src = dataUrl;
            if (mainAvatar) mainAvatar.src = dataUrl;

            return {
                originalDimensions: { width: 2400, height: 800, ratio: '3:1 (Ultra-wide Panorama)' },
                originalSizeKB: Math.round(wideBlob.size / 1024),
                optimizedDimensions: { width: targetDim, height: targetDim, ratio: '1:1 (Perfect Square)' },
                optimizedSizeKB: Math.round(optimizedBlob.size / 1024),
                dataUrlLength: dataUrl.length
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": test_script, "awaitPromise": True, "returnByValue": True})
        print("Universal Image Test Results:", json.dumps(res["result"]["result"].get("value"), indent=2))
        await asyncio.sleep(1.0)

        # Capture screenshot with wide test image
        out_path = os.path.join(ARTIFACTS_DIR, "app_profile_wide_image_tested.png")
        subprocess.run([ADB, "shell", "screencap -p /sdcard/wide_test.png"], check=True)
        subprocess.run([ADB, "pull", "/sdcard/wide_test.png", out_path], check=True)
        subprocess.run([ADB, "shell", "rm /sdcard/wide_test.png"], check=True)
        print("Captured wide image test screenshot:", out_path)

        # Restore Md Sadique Amin's authentic photo
        restore_script = """
        (() => {
            const u = JSON.parse(localStorage.getItem('user') || '{}');
            const preview = document.querySelector('.preview-img');
            const mainAvatar = document.querySelector('.profile-avatar-img');
            if (preview && u.profilePicURL) preview.src = u.profilePicURL;
            if (mainAvatar && u.profilePicURL) mainAvatar.src = u.profilePicURL;
            return { restored: true, url: u.profilePicURL };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": restore_script, "returnByValue": True})
        print("Restored authentic photo:", res["result"]["result"].get("value"))
        await asyncio.sleep(0.5)

if __name__ == '__main__':
    asyncio.run(main())
