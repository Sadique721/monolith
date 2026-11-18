-- V26: Production Data Integrity, Financial Precision (BigDecimal), and Variant Cart Support
-- 1. Upgrade currency columns from DOUBLE to DECIMAL(12,2)
ALTER TABLE orders MODIFY COLUMN total_amount DECIMAL(12,2) NOT NULL;
ALTER TABLE order_items MODIFY COLUMN price DECIMAL(12,2) NOT NULL;
ALTER TABLE payments MODIFY COLUMN amount DECIMAL(12,2) NOT NULL;
ALTER TABLE cart_items MODIFY COLUMN price DECIMAL(12,2) NOT NULL;
ALTER TABLE returns MODIFY COLUMN refund_amount DECIMAL(12,2) NULL;

-- 2. Add variant_id to cart_items for multi-variant cart support
SET @col_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart_items' AND COLUMN_NAME = 'variant_id');

SET @stmt := IF(@col_exists = 0, 'ALTER TABLE cart_items ADD COLUMN variant_id BIGINT NULL AFTER product_id', 'SELECT 1');
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. Add High-Performance Indexes for Orders and Payments
SET @idx_exists := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND INDEX_NAME = 'idx_orders_customer_status');

SET @stmt := IF(@idx_exists = 0, 'CREATE INDEX idx_orders_customer_status ON orders(customer_id, order_status)', 'SELECT 1');
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_reconcile := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND INDEX_NAME = 'idx_orders_pending_reconcile');

SET @stmt := IF(@idx_reconcile = 0, 'CREATE INDEX idx_orders_pending_reconcile ON orders(order_status, order_date)', 'SELECT 1');
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_pay := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND INDEX_NAME = 'idx_payments_order');

SET @stmt := IF(@idx_pay = 0, 'CREATE INDEX idx_payments_order ON payments(order_id)', 'SELECT 1');
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
