import urllib.request
import json

BASE_URL = "http://127.0.0.1:5000"
req_data = json.dumps({"credential": "mobile_app_google_token"}).encode("utf-8")
req = urllib.request.Request(
    f"{BASE_URL}/api/auth/google",
    data=req_data,
    headers={"Content-Type": "application/json"}
)
res = json.loads(urllib.request.urlopen(req).read().decode("utf-8"))
tok = res["token"]

# Check order 50 status
req = urllib.request.Request(f"{BASE_URL}/api/orders/50", headers={"Authorization": f"Bearer {tok}"})
try:
    order = json.loads(urllib.request.urlopen(req).read().decode("utf-8"))
    print("Order 50:", order.get("orderStatus"), order.get("paymentStatus"))
    req_cart = urllib.request.Request(f"{BASE_URL}/api/cart", headers={"Authorization": f"Bearer {tok}"})
    cart_items = json.loads(urllib.request.urlopen(req_cart).read().decode("utf-8"))
    print("Remaining cart items for user:", len(cart_items))
except Exception as e:
    print("Order 50 fetch error:", e)

# Test process-card
pay_data = json.dumps({
    "orderId": 50,
    "amount": 17500.0,
    "paymentMode": "CARD",
    "cardNumber": "4007000000027",
    "expiryMonth": "12",
    "expiryYear": "2028",
    "cvv": "123",
    "customerEmail": "user.google@entitykart.com",
    "customerName": "Google User"
}).encode("utf-8")

req = urllib.request.Request(
    f"{BASE_URL}/api/payments/process-card",
    data=pay_data,
    headers={"Content-Type": "application/json", "Authorization": f"Bearer {tok}"}
)
try:
    pay_res = json.loads(urllib.request.urlopen(req).read().decode("utf-8"))
    print("Pay response:", json.dumps(pay_res, indent=2))
    req = urllib.request.Request(f"{BASE_URL}/api/cart", headers={"Authorization": f"Bearer {tok}"})
    cart_items = json.loads(urllib.request.urlopen(req).read().decode("utf-8"))
    print("Remaining cart items:", len(cart_items))
except urllib.error.HTTPError as he:
    print("Pay HTTP error:", he.code, he.read().decode("utf-8"))
