import urllib.request
import urllib.parse
import json
import time
import subprocess

ADB = r"C:\platform-tools\adb.exe"

def run_test():
    print("1. Logging in as admin/user...")
    url = "http://localhost:8080/api/users/login"
    payload = {
        "email": "entitykart@gmail.com",
        "password": "Amin@123"
    }
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(url, data=data, headers={"Content-Type": "application/json"})
    
    with urllib.request.urlopen(req) as resp:
        body = json.loads(resp.read().decode("utf-8"))
        token = body.get("token")
        cust_id = body.get("userId")
        print(f"Logged in successfully! User ID: {cust_id}")

    headers = {
        "Content-Type": "application/json",
        "Authorization": f"Bearer {token}"
    }

    print("2. Adding 3 distinct items to cart...")
    merge_url = f"http://localhost:8080/api/cart/merge?customerId={cust_id}"
    items_to_add = [
        {"productId": 1, "quantity": 1},
        {"productId": 2, "quantity": 2},
        {"productId": 3, "quantity": 1}
    ]
    merge_data = json.dumps(items_to_add).encode("utf-8")
    merge_req = urllib.request.Request(merge_url, data=merge_data, headers=headers)
    with urllib.request.urlopen(merge_req) as resp:
        print("Cart merged:", resp.status)

    print("3. Checking out order with COD...")
    checkout_url = "http://localhost:8080/api/cart/checkout"
    checkout_payload = {
        "customerId": cust_id,
        "addressId": 1,
        "paymentMode": "COD"
    }
    checkout_data = json.dumps(checkout_payload).encode("utf-8")
    checkout_req = urllib.request.Request(checkout_url, data=checkout_data, headers=headers)
    with urllib.request.urlopen(checkout_req) as resp:
        order_resp = json.loads(resp.read().decode("utf-8"))
        print("Order Placement Succeeded! Order:", order_resp)
        order_id = order_resp.get("orderId") or order_resp.get("id")

    print(f"Waiting 3 seconds for asynchronous notification dispatch of Order #{order_id}...")
    time.sleep(3)

    print("4. Fetching Termux backend.log for sequential album and PDF invoice logs...")
    cmd = [ADB, "shell", "run-as com.termux tail -n 50 /data/data/com.termux/files/home/entitykart/logs/backend.log"]
    res = subprocess.run(cmd, capture_output=True, text=True)
    print("\n--- TERMUX BACKEND LOGS ---")
    print(res.stdout)

if __name__ == "__main__":
    run_test()
