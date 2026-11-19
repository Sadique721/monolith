import asyncio
import json
import urllib.request
import websockets
import base64
import os
import subprocess
import sys

sys.stdout.reconfigure(encoding='utf-8')

ADB = r"C:\platform-tools\adb.exe"

def take_screenshot(name):
    out = os.path.join("scratch", name)
    subprocess.run([ADB, "shell", "screencap -p /sdcard/scr.png"], check=True)
    subprocess.run([ADB, "pull", "/sdcard/scr.png", out], check=True)
    subprocess.run([ADB, "shell", "rm /sdcard/scr.png"], check=True)
    print(f"Captured: {out} ({os.path.getsize(out)} bytes)")
    return out

async def test_gallery_upload():
    # Read the photo from scratch
    photo_path = r"scratch\gallery_photo_test.jpg"
    with open(photo_path, "rb") as f:
        photo_bytes = f.read()
    b64_data = base64.b64encode(photo_bytes).decode('ascii')
    print(f"Loaded photo: {len(photo_bytes)} bytes")

    tabs = json.loads(urllib.request.urlopen("http://127.0.0.1:9224/json").read().decode())
    ws_url = tabs[0]["webSocketDebuggerUrl"]
    
    async with websockets.connect(ws_url, max_size=50*1024*1024) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            cur = msg_id
            await ws.send(json.dumps({"id": cur, "method": method, "params": params or {}}))
            while True:
                r = json.loads(await ws.recv())
                if r.get("id") == cur:
                    return r.get("result", {})

        print("1. Injecting file from device gallery into avatarFileInput and triggering onFileUpload...")
        inject_js = f"""
        (async () => {{
            const input = document.querySelector('.upload-btn input[type=file]');
            if (!input) return {{ error: 'input not found' }};
            
            // Convert base64 to byte array
            const b64 = "{b64_data}";
            const byteCharacters = atob(b64);
            const byteNumbers = new Array(byteCharacters.length);
            for (let i = 0; i < byteCharacters.length; i++) {{
                byteNumbers[i] = byteCharacters.charCodeAt(i);
            }}
            const byteArray = new Uint8Array(byteNumbers);
            const blob = new Blob([byteArray], {{ type: 'image/jpeg' }});
            const file = new File([blob], 'IMG20260916203010.jpg', {{ type: 'image/jpeg', lastModified: Date.now() }});
            
            const dataTransfer = new DataTransfer();
            dataTransfer.items.add(file);
            input.files = dataTransfer.files;
            
            // Dispatch native change event
            const event = new Event('change', {{ bubbles: true }});
            input.dispatchEvent(event);
            
            return {{
                fileName: file.name,
                fileSize: file.size,
                fileType: file.type,
                dispatched: true
            }};
        }})()
        """
        res = await send("Runtime.evaluate", {"expression": inject_js, "awaitPromise": True, "returnByValue": True})
        print("Dispatch result:", json.dumps(res.get("result", {}).get("value"), indent=2))
        
        # Wait for client-side square center-crop and Cloudinary/backend upload
        print("Waiting for image optimization and upload...")
        for i in range(12):
            await asyncio.sleep(1)
            # Check uploading state
            state_js = """
            (() => {
                const label = document.querySelector('.upload-btn');
                const heroImg = document.querySelector('.profile-avatar-large img');
                const previewImg = document.querySelector('.avatar-preview-box img');
                const toast = document.querySelector('.toast');
                return {
                    labelText: label ? label.textContent.trim() : null,
                    heroSrc: heroImg ? heroImg.src.substring(0, 80) : null,
                    previewSrc: previewImg ? previewImg.src.substring(0, 80) : null,
                    toast: toast ? toast.textContent.trim() : null
                };
            })()
            """
            sres = await send("Runtime.evaluate", {"expression": state_js, "returnByValue": True})
            val = sres.get("result", {}).get("value", {})
            print(f"[{i+1}s] State: {val.get('labelText')} | Toast: {val.get('toast')} | Hero: {val.get('heroSrc')}")
            if "Optimizing" not in str(val.get('labelText')):
                break

        await asyncio.sleep(2)
        take_screenshot("app_gallery_photo_uploaded.png")

if __name__ == "__main__":
    asyncio.run(test_gallery_upload())
