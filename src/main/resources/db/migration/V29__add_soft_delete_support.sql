-- ============================================================================
-- V29: Project-Wide Soft Delete Support & Audit Timestamps
-- Safely idempotent across all MySQL 8.0+ versions using information_schema
-- ============================================================================

-- 1. Users
SET @col_users_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_users_del = 0, 
    'ALTER TABLE users ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_users_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND INDEX_NAME = 'idx_users_deleted');
SET @stmt := IF(@idx_users_del = 0, 'CREATE INDEX idx_users_deleted ON users(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. Products
SET @col_prod_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'products' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_prod_del = 0, 
    'ALTER TABLE products ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_prod_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'products' AND INDEX_NAME = 'idx_products_deleted');
SET @stmt := IF(@idx_prod_del = 0, 'CREATE INDEX idx_products_deleted ON products(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. Product Variants
SET @col_pv_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'product_variants' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_pv_del = 0, 
    'ALTER TABLE product_variants ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_pv_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'product_variants' AND INDEX_NAME = 'idx_product_variants_deleted');
SET @stmt := IF(@idx_pv_del = 0, 'CREATE INDEX idx_product_variants_deleted ON product_variants(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4. Categories
SET @col_cat_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'categories' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_cat_del = 0, 
    'ALTER TABLE categories ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_cat_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'categories' AND INDEX_NAME = 'idx_categories_deleted');
SET @stmt := IF(@idx_cat_del = 0, 'CREATE INDEX idx_categories_deleted ON categories(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5. Sub-Categories
SET @col_subcat_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sub_categories' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_subcat_del = 0, 
    'ALTER TABLE sub_categories ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_subcat_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sub_categories' AND INDEX_NAME = 'idx_sub_categories_deleted');
SET @stmt := IF(@idx_subcat_del = 0, 'CREATE INDEX idx_sub_categories_deleted ON sub_categories(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6. Addresses
SET @col_addr_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'addresses' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_addr_del = 0, 
    'ALTER TABLE addresses ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_addr_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'addresses' AND INDEX_NAME = 'idx_addresses_deleted');
SET @stmt := IF(@idx_addr_del = 0, 'CREATE INDEX idx_addresses_deleted ON addresses(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 7. Cart Items
SET @col_cart_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart_items' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_cart_del = 0, 
    'ALTER TABLE cart_items ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_cart_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart_items' AND INDEX_NAME = 'idx_cart_items_deleted');
SET @stmt := IF(@idx_cart_del = 0, 'CREATE INDEX idx_cart_items_deleted ON cart_items(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 8. Wishlist Items
SET @col_wish_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'wishlist_items' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_wish_del = 0, 
    'ALTER TABLE wishlist_items ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_wish_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'wishlist_items' AND INDEX_NAME = 'idx_wishlist_items_deleted');
SET @stmt := IF(@idx_wish_del = 0, 'CREATE INDEX idx_wishlist_items_deleted ON wishlist_items(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 9. Reviews
SET @col_rev_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_rev_del = 0, 
    'ALTER TABLE reviews ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_rev_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND INDEX_NAME = 'idx_reviews_deleted');
SET @stmt := IF(@idx_rev_del = 0, 'CREATE INDEX idx_reviews_deleted ON reviews(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 10. Orders (Financial immutability preserved: soft-delete flag for administrative archival)
SET @col_ord_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_ord_del = 0, 
    'ALTER TABLE orders ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_ord_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND INDEX_NAME = 'idx_orders_deleted');
SET @stmt := IF(@idx_ord_del = 0, 'CREATE INDEX idx_orders_deleted ON orders(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 11. Order Items
SET @col_oi_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order_items' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_oi_del = 0, 
    'ALTER TABLE order_items ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_oi_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order_items' AND INDEX_NAME = 'idx_order_items_deleted');
SET @stmt := IF(@idx_oi_del = 0, 'CREATE INDEX idx_order_items_deleted ON order_items(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 12. Returns
SET @col_ret_del := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'returns' AND COLUMN_NAME = 'deleted');
SET @stmt := IF(@col_ret_del = 0, 
    'ALTER TABLE returns ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE, ADD COLUMN deleted_at DATETIME NULL', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_ret_del := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'returns' AND INDEX_NAME = 'idx_returns_deleted');
SET @stmt := IF(@idx_ret_del = 0, 'CREATE INDEX idx_returns_deleted ON returns(deleted)', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;
