import asyncio
import json
import urllib.request
import websockets
import time

def get_ws_url():
    with urllib.request.urlopen("http://localhost:9223/json") as resp:
        return json.loads(resp.read().decode('utf-8'))[0]['webSocketDebuggerUrl']

def do_api_login():
    url = "http://localhost:8080/api/users/login"
    data = json.dumps({"email": "entitykart@gmail.com", "password": "Amin@123"}).encode('utf-8')
    req = urllib.request.Request(url, data=data, headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req) as r:
        return json.loads(r.read().decode('utf-8'))

async def main():
    login_data = do_api_login()
    print("API Login Success! Token obtained:", login_data.get('token')[:20], "...")
    print("User Data:", login_data.get('name'), login_data.get('profilePicURL'))

    ws_url = get_ws_url()
    async with websockets.connect(ws_url) as ws:
        token = login_data['token']
        user_obj = {
            "id": login_data.get('userId', 1),
            "userId": login_data.get('userId', 1),
            "email": login_data.get('email', "entitykart@gmail.com"),
            "name": login_data.get('name', "MD SADIQUE AMIN"),
            "role": login_data.get('role', "ADMIN"),
            "profilePicURL": login_data.get('profilePicURL')
        }
        
        js = f"""
        (() => {{
            localStorage.setItem('token', '{token}');
            localStorage.setItem('user', JSON.stringify({json.dumps(user_obj)}));
            window.location.href = '/profile';
            return 'Injected and navigating to profile';
        }})()
        """
        msg = {"id": 1, "method": "Runtime.evaluate", "params": {"expression": js, "returnByValue": True}}
        await ws.send(json.dumps(msg))
        res = json.loads(await ws.recv())
        print("Webview Result:", res["result"]["result"].get("value"))

if __name__ == "__main__":
    asyncio.run(main())
