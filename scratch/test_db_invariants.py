# -*- coding: utf-8 -*-
import subprocess
import sys

ADB = r"C:\platform-tools\adb.exe"
DEVICE = "192.168.1.35:5555"

def run_db_query(sql):
    escaped = sql.replace('"', '\\"')
    cmd = [ADB, "-s", DEVICE, "shell", f'run-as com.termux /data/data/com.termux/files/usr/bin/mariadb -u root entitykart -N -e "{escaped}"']
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        raise RuntimeError(f"DB error: {res.stderr}")
    return res.stdout.strip()

print("=== 1. TEST PRODUCT COUNT ===")
cnt = int(run_db_query("SELECT COUNT(*) FROM products;"))
print(f"Total products: {cnt}")
assert cnt == 560, f"Expected 560, got {cnt}"

print("=== 2. TEST PRICE BOUNDS (10 to 500) ===")
bounds = run_db_query("SELECT MIN(price), MAX(price), MIN(mrp), MAX(mrp) FROM products;").split()
min_p, max_p, min_mrp, max_mrp = map(float, bounds)
print(f"Min Price: {min_p}, Max Price: {max_p}, Min MRP: {min_mrp}, Max MRP: {max_mrp}")
assert min_p >= 10.0 and max_p <= 500.0, "Price bounds violated!"
assert min_mrp >= 10.0 and max_mrp <= 500.0, "MRP bounds violated!"

print("=== 3. TEST PRICE <= MRP INVARIANT ===")
violations = int(run_db_query("SELECT COUNT(*) FROM products WHERE price > mrp;"))
print(f"Price > MRP violations: {violations}")
assert violations == 0, "Found products where price > mrp!"

print("=== 4. TEST PRIMARY IMAGE UNIQUENESS (ZERO DUPLICATES) ===")
dup_imgs = run_db_query("SELECT COUNT(*) FROM (SELECT main_imageurl, COUNT(*) c FROM products GROUP BY main_imageurl HAVING c > 1) t;")
print(f"Duplicate primary images: {dup_imgs}")
assert int(dup_imgs) == 0, "Duplicate primary images detected!"

print("=== 5. TEST ALL 70 SUBCATEGORIES HAVE EXACTLY 8 PRODUCTS ===")
subcats_8 = int(run_db_query("SELECT COUNT(*) FROM (SELECT sub_category_id, COUNT(*) c FROM products GROUP BY sub_category_id HAVING c = 8) t;"))
print(f"Subcategories with exactly 8 products: {subcats_8}")
assert subcats_8 == 70, f"Expected 70 subcategories, got {subcats_8}"

print("=== 6. TEST GALLERY IMAGES (PRODUCT_IMAGES) ===")
gal_cnt = int(run_db_query("SELECT COUNT(*) FROM product_images;"))
gal_distinct = int(run_db_query("SELECT COUNT(DISTINCT image_url) FROM product_images;"))
print(f"Total gallery rows: {gal_cnt}, Distinct URLs: {gal_distinct}")
assert gal_cnt == 560 * 3, f"Expected {560*3}, got {gal_cnt}"
assert gal_distinct == 560 * 3, "Duplicate gallery images found!"

print("=== 7. TEST NULL VALUES IN MANDATORY COLUMNS ===")
null_cnt = int(run_db_query("SELECT COUNT(*) FROM products WHERE product_name IS NULL OR brand IS NULL OR price IS NULL OR stock_quantity IS NULL OR main_imageurl IS NULL;"))
print(f"Null field violations: {null_cnt}")
assert null_cnt == 0, "Found NULLs in mandatory columns!"

print("\n>>> ALL 7 DATABASE INVARIANT AND INTEGRITY TESTS PASSED 100%! <<<")
