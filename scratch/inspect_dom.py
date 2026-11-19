import asyncio
import json
import urllib.request
import websockets

async def main():
    req = urllib.request.urlopen("http://127.0.0.1:9222/json/list")
    tabs = json.loads(req.read().decode("utf-8"))
    tab = next(t for t in tabs if "localhost:5000/login" in t.get("url", ""))
    
    async with websockets.connect(tab["webSocketDebuggerUrl"]) as ws:
        await ws.send(json.dumps({
            "id": 1,
            "method": "Runtime.evaluate",
            "params": {
                "expression": """
                (() => {
                    const email = document.getElementById('login-email');
                    const pass = document.getElementById('login-password');
                    const captcha = document.getElementById('login-captcha');
                    const submit = document.querySelector('button[type="submit"]');
                    return {
                        emailVal: email ? email.value : null,
                        passVal: pass ? pass.value : null,
                        captchaVal: captcha ? captcha.value : null,
                        hasSubmit: !!submit,
                        url: window.location.href
                    };
                })()
                """,
                "returnByValue": True
            }
        }))
        resp = json.loads(await ws.recv())
        print(json.dumps(resp["result"]["result"]["value"], indent=2))

if __name__ == "__main__":
    asyncio.run(main())
