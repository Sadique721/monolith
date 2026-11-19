import urllib.request
import json

BASE_URL = "http://127.0.0.1:5000"

# Admin login
req_admin = urllib.request.Request(
    f"{BASE_URL}/api/users/login",
    data=json.dumps({"email": "entitykart@gmail.com", "password": "Amin@123"}).encode("utf-8"),
    headers={"Content-Type": "application/json"}
)
admin_res = json.loads(urllib.request.urlopen(req_admin).read().decode("utf-8"))
admin_tok = admin_res["token"]

# Fetch all orders as admin
req_all = urllib.request.Request(f"{BASE_URL}/api/orders", headers={"Authorization": f"Bearer {admin_tok}"})
orders_data = json.loads(urllib.request.urlopen(req_all).read().decode("utf-8"))
all_orders = orders_data if isinstance(orders_data, list) else orders_data.get("content", [])

print(f"Total orders: {len(all_orders)}")
status_counts = {}
for o in all_orders:
    st = o.get("orderStatus")
    status_counts[st] = status_counts.get(st, 0) + 1
print("Status counts:", status_counts)

# Print 5 recent orders
for o in all_orders[:5]:
    print(f"Order #{o.get('orderId')}: status={o.get('orderStatus')}, paymentStatus={o.get('paymentStatus')}, items={len(o.get('items') or [])}")
