import asyncio
import json
import urllib.request
import websockets
import subprocess
import time
import os

ADB = r"C:\platform-tools\adb.exe"

async def main():
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    tab = next(t for t in tabs if "localhost:5000/login" in t.get("url", ""))
    
    async with websockets.connect(tab["webSocketDebuggerUrl"]) as ws:
        msg_id = 1
        async def send(method, params=None):
            nonlocal msg_id
            msg_id += 1
            await ws.send(json.dumps({"id": msg_id, "method": method, "params": params or {}}))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp

        # Step 1: Read the SVG text from captcha display box
        js_read_svg = """
        (() => {
            const svgTextNodes = document.querySelectorAll('.captcha-svg-wrapper text');
            const chars = Array.from(svgTextNodes).map(t => t.textContent.trim()).join('');
            return { chars: chars };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_read_svg, "returnByValue": True})
        captcha_code = res["result"]["result"].get("value", {}).get("chars", "")
        print("Detected current captcha code from SVG:", captcha_code)
        
        # Step 2: Set email to EXISTING user entitykart@gmail.com, wrong password, and correct captcha code
        js_submit = f"""
        (() => {{
            function setVal(id, val) {{
                const el = document.getElementById(id);
                if (!el) return false;
                el.value = val;
                el.dispatchEvent(new Event('input', {{ bubbles: true }}));
                el.dispatchEvent(new Event('change', {{ bubbles: true }}));
                return true;
            }}
            
            setVal('login-email', 'entitykart@gmail.com');
            setVal('login-password', 'wrongpassword999');
            setVal('login-captcha', '{captcha_code}');
            
            const form = document.querySelector('form');
            if (form) {{
                form.requestSubmit();
                return 'Submitted form with existing email & wrong password';
            }}
            return 'Form not found';
        }})()
        """
        res = await send("Runtime.evaluate", {"expression": js_submit, "returnByValue": True})
        print("Submit action:", res["result"]["result"].get("value"))
        
        # Wait 2.5 seconds for API call & UI error render
        await asyncio.sleep(2.5)
        
        # Check error banner
        js_check = """
        (() => {
            const alertBox = document.querySelector('.login-error-alert');
            const alertTitle = document.querySelector('.alert-title');
            const alertDesc = document.querySelector('.alert-desc');
            return {
                hasAlert: !!alertBox,
                title: alertTitle ? alertTitle.innerText : null,
                desc: alertDesc ? alertDesc.innerText : null
            };
        })()
        """
        res = await send("Runtime.evaluate", {"expression": js_check, "returnByValue": True})
        print("Error result:", json.dumps(res["result"]["result"].get("value"), indent=2))

if __name__ == "__main__":
    asyncio.run(main())
    
    # Capture phone screen
    out_dir = r"C:\Users\MD SADIQUE AMIN\.gemini\antigravity-ide\brain\ddf1664a-6a7c-4ab7-b4f9-8a685e68becc"
    out_file = os.path.join(out_dir, "screen_auth_incorrect_password_verified.png")
    subprocess.run([ADB, "shell", "screencap", "-p", "/data/local/tmp/screen_pwd_verified.png"])
    subprocess.run([ADB, "pull", "/data/local/tmp/screen_pwd_verified.png", out_file])
    print("Screen saved to:", out_file)
