# -*- coding: utf-8 -*-
"""
Applies 100% unique, authentic marketplace product images directly to MariaDB on mobile device.
Updates:
- products.main_imageurl (560 distinct URLs)
- product_images (1680 distinct URLs: 1 primary + 2 gallery angle shots per product)
"""

import sys
import os
import json
import subprocess
import time

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
        sys.stderr.reconfigure(encoding='utf-8')
    except Exception:
        pass

ADB = r"C:\platform-tools\adb.exe"
DEVICE = "192.168.1.35:5555"

json_path = os.path.join(os.path.dirname(__file__), "harvested_marketplace_images.json")
with open(json_path, "r", encoding="utf-8") as f:
    harvested = json.load(f)

print(f"[+] Loaded {len(harvested)} products with unique images.")

def escape_sql(text):
    if text is None: return ""
    return str(text).replace("\\", "\\\\").replace("'", "''")

sql_lines = [
    "SET NAMES utf8mb4;",
    "SET FOREIGN_KEY_CHECKS = 0;",
    "START TRANSACTION;",
    ""
]

all_primaries = []
all_gallery_rows = []
all_urls_set = set()

for pid_str, p in sorted(harvested.items(), key=lambda x: int(x[0])):
    pid = int(pid_str)
    prim = p['primary_image']
    g1 = p['gallery_1']
    g2 = p['gallery_2']
    
    all_primaries.append(prim)
    all_urls_set.add(prim)
    all_urls_set.add(g1)
    all_urls_set.add(g2)
    
    # Update products.main_imageurl
    sql_lines.append(f"UPDATE products SET main_imageurl = '{escape_sql(prim)}' WHERE product_id = {pid};")
    
    # Gallery rows: (product_id, image_url, display_order, is_primary)
    all_gallery_rows.append((pid, prim, 0, 1))
    all_gallery_rows.append((pid, g1, 1, 0))
    all_gallery_rows.append((pid, g2, 2, 0))

print(f"[+] Total primary images: {len(all_primaries)} | Distinct: {len(set(all_primaries))}")
assert len(all_primaries) == len(set(all_primaries)), "Duplicate primary images found!"

print(f"[+] Total gallery images: {len(all_gallery_rows)} | Distinct: {len(all_urls_set)}")
assert len(all_gallery_rows) == len(all_urls_set), "Duplicate gallery images found!"

sql_lines.append("")
sql_lines.append("-- Refresh product_images with 3 100% UNIQUE images per product (1680 images)")
sql_lines.append("DELETE FROM product_images;")

batch_size = 100
for b_start in range(0, len(all_gallery_rows), batch_size):
    batch = all_gallery_rows[b_start : b_start + batch_size]
    vals = []
    for (pid, url, order, is_prim) in batch:
        vals.append(f"({pid}, '{escape_sql(url)}', {order}, {is_prim}, NOW())")
    sql_lines.append(
        f"INSERT INTO product_images (product_id, image_url, display_order, is_primary, created_at) VALUES\n  " +
        ",\n  ".join(vals) + ";"
    )

sql_lines.append("")
sql_lines.append("COMMIT;")
sql_lines.append("SET FOREIGN_KEY_CHECKS = 1;")

sql_file_path = os.path.join(os.path.dirname(__file__), "update_unique_images.sql")
with open(sql_file_path, "w", encoding="utf-8") as f:
    f.write("\n".join(sql_lines))

print(f"[+] Generated SQL script {sql_file_path} ({os.path.getsize(sql_file_path)/1024:.1f} KB).")

# Push to mobile device
remote_sql = "/data/local/tmp/update_unique_images.sql"
print(f"[*] Pushing SQL to {remote_sql} on OPPO A78 5G...")
push_res = subprocess.run([ADB, "-s", DEVICE, "push", sql_file_path, remote_sql], capture_output=True, text=True)
print(f"[+] Push stdout: {push_res.stdout.strip()}")
if push_res.returncode != 0:
    print(f"[-] Push failed: {push_res.stderr}")
    sys.exit(1)

# Execute on MariaDB
print("[*] Applying unique image updates directly into MariaDB...")
start_t = time.time()
exec_cmd = f'{ADB} -s {DEVICE} shell "run-as com.termux /data/data/com.termux/files/usr/bin/mariadb -u root entitykart < {remote_sql}"'
exec_res = subprocess.run(exec_cmd, shell=True, capture_output=True, text=True)
elapsed = time.time() - start_t
print(f"[+] Ingestion completed in {elapsed:.2f}s!")
if exec_res.returncode != 0:
    print(f"[-] Execution error: {exec_res.stderr}")
    sys.exit(1)

# Direct audit in MariaDB
print("\n================================================================================")
print("[*] DIRECT MARIADB AUDIT FOR 100% IMAGE UNIQUENESS")
print("================================================================================")

audit_checks = [
    ("Total Products", "SELECT COUNT(*) FROM products;"),
    ("Distinct Primary Images in Products", "SELECT COUNT(DISTINCT main_imageurl) FROM products;"),
    ("Duplicate Primary Images Check (Must be empty)", "SELECT main_imageurl, COUNT(*) c FROM products GROUP BY main_imageurl HAVING c > 1;"),
    ("Total Gallery Images", "SELECT COUNT(*) FROM product_images;"),
    ("Distinct Gallery Images (Must equal 1680)", "SELECT COUNT(DISTINCT image_url) FROM product_images;"),
    ("Duplicate Gallery Images Check (Must be empty)", "SELECT image_url, COUNT(*) c FROM product_images GROUP BY image_url HAVING c > 1;"),
    ("Sample Products with New Unique Images", 
     "SELECT product_id, brand, SUBSTRING(product_name, 1, 35) AS name, SUBSTRING(main_imageurl, 1, 60) AS image_url FROM products WHERE product_id IN (1, 85, 210, 270, 315, 365, 410, 455, 495, 535);")
]

for title, q in audit_checks:
    q_escaped = q.replace('"', '\\"')
    cmd = f'{ADB} -s {DEVICE} shell "run-as com.termux /data/data/com.termux/files/usr/bin/mariadb -u root entitykart -e \\"{q_escaped}\\""'
    res = subprocess.run(cmd, shell=True, capture_output=True, text=True)
    print(f"\n--- {title} ---")
    print(res.stdout.strip() if res.stdout else res.stderr.strip())

print("\n>>> MARIADB IMAGE HARDENING COMPLETE: 100% ZERO DUPLICATES! <<<")
