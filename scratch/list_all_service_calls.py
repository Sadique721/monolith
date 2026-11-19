import os
import re

services = {
    "auth.service.ts": "frontend/src/app/services/auth.service.ts",
    "user.service.ts": "frontend/src/app/services/user.service.ts",
    "cart.service.ts": "frontend/src/app/services/cart.service.ts",
    "order.service.ts": "frontend/src/app/services/order.service.ts",
    "payment.service.ts": "frontend/src/app/services/payment.service.ts",
    "product.service.ts": "frontend/src/app/services/product.service.ts",
    "return.service.ts": "frontend/src/app/services/return.service.ts",
    "review.service.ts": "frontend/src/app/services/review.service.ts",
    "wishlist.service.ts": "frontend/src/app/services/wishlist.service.ts",
    "notification.service.ts": "frontend/src/app/services/notification.service.ts",
    "admin.service.ts": "frontend/src/app/services/admin.service.ts"
}

for name, path in services.items():
    print(f"=== {name} ===")
    with open(path, "r", encoding="utf-8") as f:
        content = f.read()
    # Find all methods with http calls
    lines = content.splitlines()
    for idx, line in enumerate(lines, 1):
        if "this.http." in line:
            print(f"Line {idx}: {line.strip()}")
