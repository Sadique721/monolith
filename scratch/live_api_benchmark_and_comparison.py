# -*- coding: utf-8 -*-
"""
Live API Benchmark, Request/Response Recording, and Real-Time Application Comparison.
Executes live against the running backend on port 8080 (or 5000) and captures raw payloads.
"""

import urllib.request
import urllib.parse
import json
import time
import sys
import os

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
        sys.stderr.reconfigure(encoding='utf-8')
    except Exception:
        pass

BASE_URL = "http://127.0.0.1:8080"
GATEWAY_URL = "http://127.0.0.1:5000"

results = []

def make_request(method, path, body=None, headers=None):
    url = BASE_URL + path
    data = json.dumps(body).encode('utf-8') if body is not None else None
    req_headers = {"Content-Type": "application/json", "Accept": "application/json"}
    if headers:
        req_headers.update(headers)
    
    req = urllib.request.Request(url, data=data, headers=req_headers, method=method)
    start_time = time.time()
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            elapsed = round((time.time() - start_time) * 1000, 1)
            raw = resp.read().decode('utf-8', errors='replace')
            try:
                parsed_json = json.loads(raw)
            except Exception:
                parsed_json = raw[:300] + ("..." if len(raw) > 300 else "")
            return {
                "status": resp.status,
                "latency_ms": elapsed,
                "response": parsed_json,
                "error": None
            }
    except urllib.error.HTTPError as e:
        elapsed = round((time.time() - start_time) * 1000, 1)
        err_body = e.read().decode('utf-8', errors='replace')
        try:
            parsed_err = json.loads(err_body)
        except Exception:
            parsed_err = err_body[:300]
        return {
            "status": e.code,
            "latency_ms": elapsed,
            "response": parsed_err,
            "error": f"HTTP {e.code}"
        }
    except Exception as ex:
        elapsed = round((time.time() - start_time) * 1000, 1)
        return {
            "status": 0,
            "latency_ms": elapsed,
            "response": None,
            "error": str(ex)
        }

def run_audit():
    print("=" * 70)
    print("🚀 ENTITYKART LIVE API BENCHMARK & REAL-TIME INDUSTRY COMPARISON")
    print("=" * 70)

    # Step 1: Create or Login Test User for Auth Token
    test_email = f"audit_tester_{int(time.time())}@entitykart.com"
    test_pass = "AuditPass@2026"
    print(f"\n[*] Registering test user: {test_email}...")
    reg_res = make_request("POST", "/api/users/register", {
        "name": "Audit Tester",
        "email": test_email,
        "password": test_pass,
        "contactNum": "+919876543210",
        "role": "USER"
    })
    print(f"    Register Status: {reg_res['status']} ({reg_res['latency_ms']}ms)")

    print(f"[*] Logging in to obtain JWT Bearer Token...")
    login_res = make_request("POST", "/api/auth/login", {
        "email": test_email,
        "password": test_pass,
        "rememberMe": True
    })
    token = ""
    user_id = 1
    if login_res["status"] == 200 and isinstance(login_res["response"], dict):
        token = login_res["response"].get("token", "")
        user_id = login_res["response"].get("userId", 1)
        print(f"    Login Success: User ID {user_id} | Token: {token[:25]}... ({login_res['latency_ms']}ms)")
    else:
        print(f"    Falling back to anonymous/public calls (Login status: {login_res['status']})")

    auth_header = {"Authorization": f"Bearer {token}"} if token else {}

    # Define API Test Matrix
    api_tests = [
        # 1. AUTHENTICATION & IDENTITY
        {
            "group": "Authentication & Identity",
            "name": "User Login",
            "method": "POST",
            "path": "/api/auth/login",
            "body": {"email": test_email, "password": test_pass, "rememberMe": True},
            "auth": False,
            "realtime_standard": "Amazon/Flipkart OAuth2/JWT token exchange with refresh token cookie, device fingerprint, and session binding."
        },
        {
            "group": "Authentication & Identity",
            "name": "Current User Profile",
            "method": "GET",
            "path": "/api/users/profile",
            "body": None,
            "auth": True,
            "realtime_standard": "Flipkart My Profile (/api/user/v1/profile): Returns verified email, phone, masked KYC, and avatar."
        },
        {
            "group": "Authentication & Identity",
            "name": "User Active Sessions",
            "method": "GET",
            "path": "/api/users/sessions",
            "body": None,
            "auth": True,
            "realtime_standard": "Amazon Security & Login: Lists active device sessions, IP address, and remote sign-out."
        },
        # 2. CATALOG & SEARCH
        {
            "group": "Catalog & Discovery",
            "name": "Categories Hierarchy",
            "method": "GET",
            "path": "/api/categories",
            "body": None,
            "auth": False,
            "realtime_standard": "Flipkart Navigation Tree (/api/category/tree): 10 core parent categories with active status."
        },
        {
            "group": "Catalog & Discovery",
            "name": "Subcategories by Category",
            "method": "GET",
            "path": "/api/categories/1/sub-categories",
            "body": None,
            "auth": False,
            "realtime_standard": "Amazon L2/L3 Browse Nodes: Subcategory taxonomies partitioned under parent departments."
        },
        {
            "group": "Catalog & Discovery",
            "name": "Product Catalog Listing (Paginated)",
            "method": "GET",
            "path": "/api/products?page=0&size=10",
            "body": None,
            "auth": False,
            "realtime_standard": "Amazon Search Results (/s?k=...): Paginated product cards, ratings, delivery badges, and pricing."
        },
        {
            "group": "Catalog & Discovery",
            "name": "Category Filtered Products (Grocery)",
            "method": "GET",
            "path": "/api/products?categoryId=5&page=0&size=10",
            "body": None,
            "auth": False,
            "realtime_standard": "Blinkit / Flipkart Grocery: Category-filtered listings with unit prices and stock status."
        },
        {
            "group": "Catalog & Discovery",
            "name": "Brand Search Query (boAt)",
            "method": "GET",
            "path": "/api/products?search=boAt&page=0&size=10",
            "body": None,
            "auth": False,
            "realtime_standard": "Amazon Brand Store Search: Elastic/Database ILIKE matching on brand name and product title."
        },
        {
            "group": "Catalog & Discovery",
            "name": "Product Details with Variants & Gallery",
            "method": "GET",
            "path": "/api/products/1",
            "body": None,
            "auth": False,
            "realtime_standard": "Flipkart Product Page (/dp/product-id): Multi-angle gallery images, pack variants, seller, MRP/discount."
        },
        {
            "group": "Catalog & Discovery",
            "name": "Pincode Serviceability & Delivery SLA",
            "method": "GET",
            "path": "/api/pincodes/check?pincode=110001",
            "body": None,
            "auth": False,
            "realtime_standard": "Amazon Delivery Pincode Checker: Instant validation of delivery SLA, COD availability, and courier."
        },
        # 3. CART & WISHLIST
        {
            "group": "Cart & Wishlist",
            "name": "Get User Shopping Cart",
            "method": "GET",
            "path": "/api/cart",
            "body": None,
            "auth": True,
            "realtime_standard": "Amazon Cart View (/gp/cart/view.html): Line items, quantity, subtotal, discount, and saved for later."
        },
        {
            "group": "Cart & Wishlist",
            "name": "Add Item to Cart",
            "method": "POST",
            "path": "/api/cart/items",
            "body": {"productId": 1, "quantity": 1},
            "auth": True,
            "realtime_standard": "Flipkart Add to Cart: Validates stock, locks cart line-item, recalculates delivery & taxes."
        },
        {
            "group": "Cart & Wishlist",
            "name": "Get Wishlist Items",
            "method": "GET",
            "path": "/api/wishlist",
            "body": None,
            "auth": True,
            "realtime_standard": "Amazon Wishlist / Save for Later: Customer saved products with real-time price alerts."
        },
        # 4. ORDERS & CHECKOUT
        {
            "group": "Orders & Checkout",
            "name": "Customer Orders History",
            "method": "GET",
            "path": f"/api/orders/customer/{user_id}",
            "body": None,
            "auth": True,
            "realtime_standard": "Amazon Your Orders (/your-orders): Order cards with milestone status, item thumbnails, invoice download."
        },
        {
            "group": "Orders & Checkout",
            "name": "Order Invoice PDF Inline View",
            "method": "GET",
            "path": "/api/orders/1/invoice/view",
            "body": None,
            "auth": True,
            "realtime_standard": "Flipkart GST Tax Invoice (/order/invoice): Dynamic PDF generation with SAC/HSN codes and digital signature."
        },
        # 5. PAYMENTS
        {
            "group": "Payments Gateway",
            "name": "Razorpay Order Creation",
            "method": "POST",
            "path": "/api/payments/razorpay/create-order",
            "body": {"orderId": 1, "amount": 299.00, "currency": "INR"},
            "auth": True,
            "realtime_standard": "Razorpay Standard Checkout: Server-side `orders.create` producing `order_id` for UPI/Card SDK."
        },
        # 6. REVIEWS & RATINGS
        {
            "group": "Reviews & Social Proof",
            "name": "Product Reviews & Verified Ratings",
            "method": "GET",
            "path": "/api/reviews/product/1",
            "body": None,
            "auth": False,
            "realtime_standard": "Amazon Customer Reviews: Verified purchase reviews, star breakdown, reviewer badges, and timestamps."
        },
        {
            "group": "Reviews & Social Proof",
            "name": "Product Rating Distribution Stats",
            "method": "GET",
            "path": "/api/reviews/product/1/stats",
            "body": None,
            "auth": False,
            "realtime_standard": "Flipkart Rating Distribution: 5-star to 1-star percentage breakdown and total review counts."
        },
        # 7. NOTIFICATIONS & ALERTS
        {
            "group": "Notifications",
            "name": "User Notifications List",
            "method": "GET",
            "path": "/api/notifications",
            "body": None,
            "auth": True,
            "realtime_standard": "Amazon App Notification Center: Push notifications, order milestone alerts, and promotional announcements."
        },
        {
            "group": "Notifications",
            "name": "Unread Notifications Count",
            "method": "GET",
            "path": "/api/notifications/unread-count",
            "body": None,
            "auth": True,
            "realtime_standard": "App Header Notification Bell: Real-time badge counter indicating unread alerts."
        },
        # 8. ADMIN & ANALYTICS
        {
            "group": "Admin Operations",
            "name": "Sales Analytics Summary",
            "method": "GET",
            "path": "/api/admin/analytics/sales-summary",
            "body": None,
            "auth": True,
            "realtime_standard": "Shopify / Amazon Seller Central Analytics: GMV, order volume, average order value, and top categories."
        }
    ]

    print(f"\n[*] Executing live requests against {len(api_tests)} core API endpoints...\n")

    for i, test in enumerate(api_tests, 1):
        headers = auth_header if test["auth"] else {}
        resp = make_request(test["method"], test["path"], test["body"], headers)
        
        # Format preview
        status_str = f"HTTP {resp['status']}"
        status_icon = "✅" if resp["status"] in (200, 201) else ("⚠️" if resp["status"] in (400, 404) else "❌")
        
        print(f"[{i:02d}/{len(api_tests):02d}] {status_icon} {test['method']:4} {test['path']:38} -> {status_str:8} ({resp['latency_ms']}ms)")

        test_result = {
            "index": i,
            "group": test["group"],
            "name": test["name"],
            "method": test["method"],
            "endpoint": test["path"],
            "request_body": test["body"],
            "requires_auth": test["auth"],
            "response_status": resp["status"],
            "latency_ms": resp["latency_ms"],
            "response_sample": resp["response"],
            "realtime_comparison": test["realtime_standard"]
        }
        results.append(test_result)

    # Save output
    out_file = r"scratch\api_live_audit_report.json"
    with open(out_file, "w", encoding="utf-8") as f:
        json.dump(results, f, indent=2, ensure_ascii=False)
    print(f"\n[+] Full detailed audit report saved to {out_file}")

if __name__ == "__main__":
    run_audit()
