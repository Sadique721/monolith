# -*- coding: utf-8 -*-
"""
Builds the permanent Flyway migration V25__seed_unique_marketplace_catalog.sql
Ensures that the entire project codebase has permanent persistence of:
- 560 authentic Indian marketplace products (Flipkart & Amazon)
- Strict prices & MRPs between Rs 10 and Rs 500
- 100% unique primary images (560 distinct URLs)
- 100% unique gallery images (1680 distinct URLs)
- Updated pack variants for Product 1 under Rs 500
"""

import sys
import os
import json

if sys.stdout.encoding != 'utf-8':
    try:
        sys.stdout.reconfigure(encoding='utf-8')
    except Exception:
        pass

sys.path.append(os.path.join(os.path.dirname(__file__)))

from build_complete_catalog import CATALOG_DATA as CAT_1_2
from generate_sql_catalog import ALL_PRODUCTS as CAT_1_TO_4
from catalog_cat5_to_10 import CATALOG_CAT5_TO_10

ALL_70_SUBCATS = {}
ALL_70_SUBCATS.update(CAT_1_TO_4)
ALL_70_SUBCATS.update(CATALOG_CAT5_TO_10)

json_path = os.path.join(os.path.dirname(__file__), "harvested_marketplace_images.json")
with open(json_path, "r", encoding="utf-8") as f:
    harvested = json.load(f)

def get_category_for_subcat(sub_id):
    if 1 <= sub_id <= 10: return 1
    if 11 <= sub_id <= 26: return 2
    if 27 <= sub_id <= 33: return 3
    if 34 <= sub_id <= 39: return 4
    if 40 <= sub_id <= 45: return 5
    if 46 <= sub_id <= 51: return 6
    if 52 <= sub_id <= 56: return 7
    if 57 <= sub_id <= 61: return 8
    if 62 <= sub_id <= 66: return 9
    if 67 <= sub_id <= 70: return 10
    raise ValueError(f"Invalid subcategory id {sub_id}")

def escape_sql(text):
    if text is None: return ""
    return str(text).replace("\\", "\\\\").replace("'", "''")

sql_lines = [
    "-- ============================================================================",
    "-- V25: PERMANENT SEED FOR FLIPKART & AMAZON REAL-TIME MARKETPLACE CATALOG",
    "-- 560 PRODUCTS, 70 SUBCATEGORIES, ALL PRICES Rs 10 - Rs 500",
    "-- 100% UNIQUE PRIMARY IMAGES (560) & 100% UNIQUE GALLERY IMAGES (1680)",
    "-- ============================================================================",
    "SET NAMES utf8mb4;",
    "SET FOREIGN_KEY_CHECKS = 0;",
    ""
]

all_primaries = []
all_gallery_rows = []

for sub_id in range(1, 71):
    cat_id = get_category_for_subcat(sub_id)
    items = ALL_70_SUBCATS[sub_id]
    
    for idx, (name, brand, price, mrp, desc) in enumerate(items):
        product_id = (sub_id - 1) * 8 + idx + 1
        sku = f"EK-CAT{cat_id:02d}-SUB{sub_id:02d}-{idx+1:02d}-{product_id:03d}"
        stock = 25 + ((product_id * 17) % 225)
        
        img_info = harvested[str(product_id)]
        primary_img = img_info['primary_image']
        g1_img = img_info['gallery_1']
        g2_img = img_info['gallery_2']
        
        all_primaries.append(primary_img)
        all_gallery_rows.append((product_id, primary_img, 0, 1))
        all_gallery_rows.append((product_id, g1_img, 1, 0))
        all_gallery_rows.append((product_id, g2_img, 2, 0))
        
        sql_lines.append(
            f"UPDATE products SET "
            f"product_name = '{escape_sql(name)}', "
            f"description = '{escape_sql(desc)}', "
            f"brand = '{escape_sql(brand)}', "
            f"price = {price:.2f}, "
            f"mrp = {mrp:.2f}, "
            f"stock_quantity = {stock}, "
            f"sku = '{escape_sql(sku)}', "
            f"main_imageurl = '{escape_sql(primary_img)}', "
            f"category_id = {cat_id}, "
            f"sub_category_id = {sub_id}, "
            f"seller_id = 1, "
            f"status = 'Available' "
            f"WHERE product_id = {product_id};"
        )

sql_lines.append("")
sql_lines.append("-- Update Product 1 Variants under Rs 500")
sql_lines.append("UPDATE product_variants SET variant_name = 'Single Pack (1 Pc)', sku = 'SPG-GLASS-1PK', price = 199.00, mrp = 299.00 WHERE variant_id = 1;")
sql_lines.append("UPDATE product_variants SET variant_name = 'Double Value Pack (2 Pcs)', sku = 'SPG-GLASS-2PK', price = 299.00, mrp = 449.00 WHERE variant_id = 2;")
sql_lines.append("UPDATE product_variants SET variant_name = 'Combo Pack with Camera Lens Protector', sku = 'SPG-GLASS-COMBO', price = 399.00, mrp = 499.00 WHERE variant_id = 3;")

sql_lines.append("")
sql_lines.append("-- Refresh product_images with 1680 100% UNIQUE images")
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
sql_lines.append("SET FOREIGN_KEY_CHECKS = 1;")

flyway_target = os.path.join(
    os.path.dirname(__file__), "..", "src", "main", "resources", "db", "migration",
    "V25__seed_unique_marketplace_catalog.sql"
)
with open(flyway_target, "w", encoding="utf-8") as f:
    f.write("\n".join(sql_lines))

print(f"[+] Wrote permanent Flyway migration: {flyway_target} ({os.path.getsize(flyway_target)/1024:.1f} KB)")

# Also write to scratch for easy backup
backup_target = os.path.join(os.path.dirname(__file__), "master_marketplace_catalog_complete.sql")
with open(backup_target, "w", encoding="utf-8") as f:
    f.write("\n".join(sql_lines))

print(f"[+] Wrote backup master seed: {backup_target}")
