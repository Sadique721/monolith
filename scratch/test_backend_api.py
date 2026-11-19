# -*- coding: utf-8 -*-
"""
Automated Backend API Test Suite for EntityKart Marketplace Catalog.
Tests category filtering, keyword searching, price sorting, and product details.
"""

import urllib.request
import json
import sys

BASE_URL = "http://192.168.1.35:8080/api"

def get_json(endpoint):
    url = f"{BASE_URL}/{endpoint}"
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read().decode('utf-8'))

print("=== 1. TEST ALL 10 CATEGORIES VIA API ===")
for cat_id in range(1, 11):
    data = get_json(f"products?categoryId={cat_id}&page=0&size=10")
    total = data.get("totalElements", 0)
    content = data.get("content", [])
    assert total > 0, f"Category {cat_id} returned 0 products!"
    cat_name = content[0].get("categoryName")
    print(f"Category {cat_id:02d}: {cat_name:<30} -> {total} products found (Page size: {len(content)})")
    for p in content:
        assert p["categoryId"] == cat_id
        assert 10.0 <= p["price"] <= 500.0
        assert 10.0 <= p["mrp"] <= 500.0
        assert p["price"] <= p["mrp"]

print("\n=== 2. TEST BRAND & KEYWORD SEARCH ===")
test_searches = [
    ("boAt", "boAt"),
    ("Lakme", "Lakme"),
    ("Prestige", "Prestige"),
    ("NCERT", "NCERT"),
    ("Fortune", "Fortune"),
    ("Nivia", "Nivia"),
    ("Motul", "Motul"),
    ("Dettol", "Dettol")
]

for query, expected_brand in test_searches:
    data = get_json(f"products?search={urllib.parse.quote(query)}&page=0&size=5")
    total = data.get("totalElements", 0)
    content = data.get("content", [])
    assert total > 0, f"Search '{query}' returned 0 results!"
    first_p = content[0]
    print(f"Search '{query:<10}': Found {total:2d} matches | Top result: [{first_p['brand']}] {first_p['productName'][:40]} (Rs {first_p['price']})")
    assert any(expected_brand.lower() in (p.get("brand", "").lower() + p.get("productName", "").lower()) for p in content), f"Search results didn't match {expected_brand}!"

print("\n=== 3. TEST PRICE SORTING (ASC & DESC) ===")
asc_data = get_json("products?sort=price,asc&page=0&size=20")
asc_prices = [p["price"] for p in asc_data["content"]]
print(f"Price ASC first 5: {asc_prices[:5]} ... last 5: {asc_prices[-5:]}")
for i in range(len(asc_prices) - 1):
    assert asc_prices[i] <= asc_prices[i+1], f"ASC sort violation at index {i}: {asc_prices[i]} > {asc_prices[i+1]}"

desc_data = get_json("products?sort=price,desc&page=0&size=20")
desc_prices = [p["price"] for p in desc_data["content"]]
print(f"Price DESC first 5: {desc_prices[:5]} ... last 5: {desc_prices[-5:]}")
for i in range(len(desc_prices) - 1):
    assert desc_prices[i] >= desc_prices[i+1], f"DESC sort violation at index {i}: {desc_prices[i]} < {desc_prices[i+1]}"

print("\n=== 4. TEST PRODUCT DETAILS & MULTI-IMAGE GALLERY ===")
test_pids = [1, 85, 210, 270, 315, 365, 410, 455, 495, 535]
for pid in test_pids:
    p = get_json(f"products/{pid}")
    imgs = p.get("images", [])
    assert len(imgs) == 3, f"Product {pid} expected 3 gallery images, got {len(imgs)}"
    assert imgs[0]["isPrimary"] == True, f"First image should be primary for product {pid}"
    assert imgs[1]["isPrimary"] == False and imgs[2]["isPrimary"] == False
    assert 10.0 <= p["price"] <= 500.0
    print(f"Product #{pid:03d}: '{p['productName'][:35]}' | Brand: {p['brand']:<12} | Price: Rs {p['price']:<6} | Gallery images: {len(imgs)}")

print("\n>>> ALL BACKEND API INTEGRATION TESTS PASSED 100%! <<<")
