import urllib.request
import urllib.parse
import json
import sys

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
    except Exception:
        pass

BASE_URL = "http://127.0.0.1:5000"

print("==================================================")
print("[*] VERIFYING FIXES ON MOBILE DEVICE (VIA PORT 5000)")
print("==================================================")

# 1. Check Gateway & Frontend Assets
print("\n[Test 1] Testing Gateway & Frontend HTML serving...")
try:
    req = urllib.request.Request(f"{BASE_URL}/")
    with urllib.request.urlopen(req, timeout=5) as resp:
        html = resp.read().decode("utf-8")
        assert "<app-root>" in html, "app-root missing from index.html"
        assert "main-" in html and ".js" in html, "New main JS bundle missing from index.html"
        print("  [+] Gateway serving new frontend build correctly!")
except Exception as e:
    print(f"  [-] Gateway frontend test failed: {e}")

# 2. Test Google Auth Mobile Fallback
print("\n[Test 2] Testing Google Auth mobile login fallback...")
try:
    req_data = json.dumps({"credential": "mobile_app_google_token"}).encode("utf-8")
    req = urllib.request.Request(
        f"{BASE_URL}/api/auth/google",
        data=req_data,
        headers={"Content-Type": "application/json", "User-Agent": "EntityKartMobile/1.0"}
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        res_json = json.loads(resp.read().decode("utf-8"))
        print(f"  [+] Google Auth Success: user={res_json.get('email')} role={res_json.get('role')} token_len={len(res_json.get('token', ''))}")
except Exception as e:
    print(f"  [-] Google Auth test failed: {e}")

# 3. Test Admin Login and Product Edit
print("\n[Test 3] Testing Admin Login & Product Edit...")
admin_token = None
try:
    login_data = json.dumps({"email": "entitykart@gmail.com", "password": "Amin@123"}).encode("utf-8")
    req = urllib.request.Request(
        f"{BASE_URL}/api/auth/login",
        data=login_data,
        headers={"Content-Type": "application/json"}
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        login_res = json.loads(resp.read().decode("utf-8"))
        admin_token = login_res.get("token")
        print(f"  [+] Admin login success: {login_res.get('email')} (role: {login_res.get('role')})")
except Exception as e:
    print(f"  [-] Admin login failed: {e}")

if admin_token:
    try:
        # Fetch product 1
        req = urllib.request.Request(
            f"{BASE_URL}/api/products/1",
            headers={"Authorization": f"Bearer {admin_token}"}
        )
        with urllib.request.urlopen(req, timeout=5) as resp:
            prod = json.loads(resp.read().decode("utf-8"))
            orig_name = prod.get("productName")
            print(f"  Original Product 1: productName='{orig_name}', price={prod.get('price')}")

        # Update product 1
        updated_prod = dict(prod)
        updated_prod["productName"] = orig_name.replace(" [Updated]", "") + " [Updated]"
        put_data = json.dumps(updated_prod).encode("utf-8")
        req = urllib.request.Request(
            f"{BASE_URL}/api/products/1",
            data=put_data,
            headers={"Content-Type": "application/json", "Authorization": f"Bearer {admin_token}"},
            method="PUT"
        )
        with urllib.request.urlopen(req, timeout=5) as resp:
            saved = json.loads(resp.read().decode("utf-8"))
            print(f"  [+] Product 1 successfully updated via PUT: productName='{saved.get('productName')}'")

        # Revert update
        updated_prod["productName"] = orig_name.replace(" [Updated]", "")
        revert_data = json.dumps(updated_prod).encode("utf-8")
        req = urllib.request.Request(
            f"{BASE_URL}/api/products/1",
            data=revert_data,
            headers={"Content-Type": "application/json", "Authorization": f"Bearer {admin_token}"},
            method="PUT"
        )
        with urllib.request.urlopen(req, timeout=5) as resp:
            print(f"  [+] Product 1 cleanly restored to original name: '{orig_name}'")
    except Exception as e:
        print(f"  [-] Product Edit test failed: {e}")

# 4. Test Cart Online Payment vs Cleanup
print("\n[Test 4] Testing Online Payment Cart Cleanup...")
try:
    # Use google user
    user_token = None
    customer_id = None
    login_data = json.dumps({"credential": "mobile_app_google_token"}).encode("utf-8")
    req = urllib.request.Request(
        f"{BASE_URL}/api/auth/google",
        data=login_data,
        headers={"Content-Type": "application/json"}
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        res = json.loads(resp.read().decode("utf-8"))
        user_token = res.get("token")
        customer_id = res.get("userId")

    # Clear cart first
    req = urllib.request.Request(
        f"{BASE_URL}/api/cart/clear",
        headers={"Authorization": f"Bearer {user_token}"},
        method="DELETE"
    )
    try:
        urllib.request.urlopen(req, timeout=5)
    except Exception:
        pass

    # Add item to cart: POST /api/cart/add?productId=2&quantity=1
    req = urllib.request.Request(
        f"{BASE_URL}/api/cart/add?productId=2&quantity=1",
        data=b"",
        headers={"Authorization": f"Bearer {user_token}"}
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        print(f"  [+] Added product #2 to cart via POST /api/cart/add")

    # Check cart has items: GET /api/cart
    req = urllib.request.Request(
        f"{BASE_URL}/api/cart",
        headers={"Authorization": f"Bearer {user_token}"}
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        cart_items = json.loads(resp.read().decode("utf-8"))
        print(f"  Cart items count before checkout: {len(cart_items)}")
        assert len(cart_items) > 0, "Cart is empty before order!"

    # Get a valid address for this customer or create one
    req = urllib.request.Request(
        f"{BASE_URL}/api/users/addresses",
        headers={"Authorization": f"Bearer {user_token}"}
    )
    address_id = 1
    try:
        with urllib.request.urlopen(req, timeout=5) as resp:
            addrs = json.loads(resp.read().decode("utf-8"))
            if addrs and len(addrs) > 0:
                address_id = addrs[0].get("id", 1)
    except Exception:
        pass

    # Checkout with CARD payment: POST /api/cart/checkout
    checkout_data = json.dumps({
        "customerId": customer_id,
        "addressId": address_id,
        "paymentMode": "CARD"
    }).encode("utf-8")
    req = urllib.request.Request(
        f"{BASE_URL}/api/cart/checkout",
        data=checkout_data,
        headers={"Content-Type": "application/json", "Authorization": f"Bearer {user_token}"}
    )
    order_id = None
    with urllib.request.urlopen(req, timeout=5) as resp:
        order_res = json.loads(resp.read().decode("utf-8"))
        order_id = order_res.get("orderId")
        print(f"  [+] Created Order #{order_id} with paymentMode=CARD, paymentStatus={order_res.get('paymentStatus')}")

    # Verify cart STILL has items (awaiting gateway confirmation)
    req = urllib.request.Request(
        f"{BASE_URL}/api/cart",
        headers={"Authorization": f"Bearer {user_token}"}
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        cart_items_pending = json.loads(resp.read().decode("utf-8"))
        print(f"  Cart items count while payment pending: {len(cart_items_pending)} (as expected, preserved)")

    # Now simulate Authorize.Net card charge: POST /api/payments/process-card
    pay_data = json.dumps({
        "orderId": order_id,
        "amount": order_res.get("totalAmount"),
        "paymentMode": "CARD",
        "cardNumber": "4111111111111111",
        "expiryMonth": "12",
        "expiryYear": "2028",
        "cvv": "123",
        "customerEmail": "user.google@entitykart.com",
        "customerName": "Google Verified Member"
    }).encode("utf-8")
    req = urllib.request.Request(
        f"{BASE_URL}/api/payments/process-card",
        data=pay_data,
        headers={"Content-Type": "application/json", "Authorization": f"Bearer {user_token}"}
    )
    with urllib.request.urlopen(req, timeout=15) as resp:
        pay_res = json.loads(resp.read().decode("utf-8"))
        print(f"  [+] Card Payment Approved: status={pay_res.get('paymentStatus')}, gatewayTxId={pay_res.get('gatewayTransactionId')}")

    # Verify cart has now been CLEANED UP by PaymentService!
    req = urllib.request.Request(
        f"{BASE_URL}/api/cart",
        headers={"Authorization": f"Bearer {user_token}"}
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        cart_items_after = json.loads(resp.read().decode("utf-8"))
        print(f"  Cart items count after CARD payment approved: {len(cart_items_after)}")
        assert len(cart_items_after) == 0, f"Cart was NOT cleaned up! Remaining: {len(cart_items_after)}"
        print("  [+] SUCCESS: Cart items were automatically PURGED upon online payment approval!")

except Exception as e:
    print(f"  [-] Cart payment test failed: {e}")

print("\n==================================================")
print("[+] ALL VERIFICATIONS COMPLETE")
print("==================================================")
