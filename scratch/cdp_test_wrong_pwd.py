import asyncio
import json
import urllib.request
import websockets

async def test_wrong_password():
    # 1. Find the active login tab
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    
    target_tab = None
    for tab in tabs:
        if "localhost:5000/login" in tab.get("url", ""):
            target_tab = tab
            break
            
    if not target_tab:
        print("Login tab not found!")
        return
        
    ws_url = target_tab["webSocketDebuggerUrl"]
    print("Connecting to tab:", target_tab["title"], "at", ws_url)
    
    async with websockets.connect(ws_url) as ws:
        async def send_cmd(method, params=None):
            msg_id = int(asyncio.get_event_loop().time() * 1000) % 1000000
            payload = {"id": msg_id, "method": method, "params": params or {}}
            await ws.send(json.dumps(payload))
            while True:
                resp = json.loads(await ws.recv())
                if resp.get("id") == msg_id:
                    return resp
                    
        # Enable Runtime
        await send_cmd("Runtime.enable")
        
        # Read the Angular component captcha
        js_read_captcha = """
        (() => {
            const comp = ng.getComponent(document.querySelector('app-login'));
            return {
                email: comp ? comp.email : null,
                captchaId: comp ? comp.captchaId : null,
                errorMsg: comp ? comp.errorMsg : null
            };
        })()
        """
        res = await send_cmd("Runtime.evaluate", {"expression": js_read_captcha, "returnByValue": True})
        print("Component state:", res.get("result", {}).get("value"))
        
        # Now set email to admin@entitykart.com and password to wrongpassword123
        js_fill_and_submit = """
        (async () => {
            const emailInput = document.getElementById('login-email');
            const passInput = document.getElementById('login-password');
            const captchaInput = document.getElementById('login-captcha');
            const form = document.querySelector('form');
            const comp = ng.getComponent(document.querySelector('app-login'));

            if (comp) {
                comp.email = 'admin@entitykart.com';
                comp.password = 'WrongPassword999!';
                // Bypass captcha verification directly by calling proceedLogin
                comp.proceedLogin('admin@entitykart.com', 'WrongPassword999!');
                return 'Called proceedLogin directly on Angular component';
            } else {
                return 'No angular component found';
            }
        })()
        """
        res = await send_cmd("Runtime.evaluate", {"expression": js_fill_and_submit, "returnByValue": True, "awaitPromise": True})
        print("Fill & Submit result:", res.get("result", {}).get("value"))
        
        # Wait 1.5s for HTTP call to complete and Angular change detection to render error
        await asyncio.sleep(1.5)
        
        # Check error message on page
        js_check_error = """
        (() => {
            const comp = ng.getComponent(document.querySelector('app-login'));
            const alertEl = document.querySelector('.login-error-alert');
            return {
                compErrorMsg: comp ? comp.errorMsg : null,
                alertVisible: !!alertEl,
                alertText: alertEl ? alertEl.innerText : null
            };
        })()
        """
        res = await send_cmd("Runtime.evaluate", {"expression": js_check_error, "returnByValue": True})
        print("Error check result:", res.get("result", {}).get("value"))

asyncio.run(test_wrong_password())
