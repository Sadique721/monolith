import urllib.request
import json
import time
import subprocess
import sys

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"

def run():
    login_url = "http://127.0.0.1:8080/api/users/login"
    login_data = json.dumps({"email": "entitykart@gmail.com", "password": "Amin@123"}).encode("utf-8")
    req = urllib.request.Request(login_url, data=login_data, headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req) as resp:
        token = json.loads(resp.read().decode())['token']

    headers = {"Content-Type": "application/json", "Authorization": f"Bearer {token}"}

    # Add 1 single product to cart
    merge_url = "http://127.0.0.1:8080/api/cart/merge?customerId=1"
    items_to_add = [{"productId": 1, "quantity": 1}]
    urllib.request.urlopen(urllib.request.Request(merge_url, data=json.dumps(items_to_add).encode(), headers=headers))

    # Checkout
    checkout_url = "http://127.0.0.1:8080/api/cart/checkout"
    payload = {"customerId": 1, "addressId": 1, "paymentMode": "COD"}
    with urllib.request.urlopen(urllib.request.Request(checkout_url, data=json.dumps(payload).encode(), headers=headers)) as r:
        ord_id = json.loads(r.read().decode()).get("orderId")
        print(f"[+] Single Item Order #{ord_id} Placed Successfully!")

    time.sleep(4)

    cmd = [ADB, "shell", f"run-as com.termux grep -A 15 'Order #{ord_id}' /data/data/com.termux/files/home/entitykart/logs/backend.log"]
    res = subprocess.run(cmd, capture_output=True)
    print("\nBackend logs for Single Item Order:")
    print(res.stdout.decode('utf-8', errors='replace'))

if __name__ == "__main__":
    run()
