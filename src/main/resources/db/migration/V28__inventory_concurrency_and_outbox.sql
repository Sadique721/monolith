-- ============================================================================
-- V28: Enterprise Inventory Concurrency, Variant Integrity, and Refund Outbox
-- ============================================================================

-- 1. Complete Historical Provenance Archive for Cart Items
CREATE TABLE IF NOT EXISTS cart_items_history_archive (
    archive_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_item_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    variant_id BIGINT NULL,
    quantity INT NOT NULL,
    price DECIMAL(12,2) NOT NULL,
    added_at DATETIME NOT NULL,
    migration_phase VARCHAR(50) NOT NULL,
    archived_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Archive existing cart rows before any modifications
INSERT INTO cart_items_history_archive (cart_item_id, customer_id, product_id, variant_id, quantity, price, added_at, migration_phase)
SELECT cart_item_id, customer_id, product_id, variant_id, quantity, price, added_at, 'V28_PRE_RECONCILIATION'
FROM cart_items
WHERE cart_item_id NOT IN (SELECT cart_item_id FROM cart_items_history_archive WHERE migration_phase = 'V28_PRE_RECONCILIATION');

-- 2. Quarantine table for invalid cart references
CREATE TABLE IF NOT EXISTS cart_items_quarantine (
    quarantine_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_item_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    variant_id BIGINT NULL,
    quantity INT NOT NULL,
    price DECIMAL(12,2) NOT NULL,
    quarantine_reason VARCHAR(100) NOT NULL,
    quarantined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Move invalid orphan variants to quarantine
INSERT INTO cart_items_quarantine (cart_item_id, customer_id, product_id, variant_id, quantity, price, quarantine_reason)
SELECT cart_item_id, customer_id, product_id, variant_id, quantity, price, 'VARIANT_NOT_FOUND'
FROM cart_items
WHERE variant_id IS NOT NULL 
  AND variant_id NOT IN (SELECT variant_id FROM product_variants)
  AND cart_item_id NOT IN (SELECT cart_item_id FROM cart_items_quarantine);

-- Move cross-product variant mismatches to quarantine
INSERT INTO cart_items_quarantine (cart_item_id, customer_id, product_id, variant_id, quantity, price, quarantine_reason)
SELECT c.cart_item_id, c.customer_id, c.product_id, c.variant_id, c.quantity, c.price, 'VARIANT_PRODUCT_MISMATCH'
FROM cart_items c
JOIN product_variants v ON c.variant_id = v.variant_id
WHERE c.product_id != v.product_id
  AND c.cart_item_id NOT IN (SELECT cart_item_id FROM cart_items_quarantine);

-- Move invalid product references to quarantine
INSERT INTO cart_items_quarantine (cart_item_id, customer_id, product_id, variant_id, quantity, price, quarantine_reason)
SELECT cart_item_id, customer_id, product_id, variant_id, quantity, price, 'PRODUCT_NOT_FOUND'
FROM cart_items
WHERE product_id NOT IN (SELECT product_id FROM products)
  AND cart_item_id NOT IN (SELECT cart_item_id FROM cart_items_quarantine);

-- Delete quarantined rows from active cart
DELETE FROM cart_items 
WHERE cart_item_id IN (SELECT cart_item_id FROM cart_items_quarantine);

-- 3. Lossless Cart Deduplication with High-Quantity Audit Logging
CREATE TABLE IF NOT EXISTS cart_reconciliation_audit (
    audit_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    variant_id BIGINT NULL,
    original_sum_quantity BIGINT NOT NULL,
    reconciled_quantity BIGINT NOT NULL,
    note VARCHAR(255) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TEMPORARY TABLE IF NOT EXISTS temp_cart_aggregates AS
SELECT 
    MIN(cart_item_id) AS keeper_id,
    customer_id,
    product_id,
    COALESCE(variant_id, 0) AS v_key,
    CAST(SUM(quantity) AS SIGNED) AS total_quantity,
    MIN(added_at) AS earliest_added_at
FROM cart_items
GROUP BY customer_id, product_id, COALESCE(variant_id, 0)
HAVING COUNT(*) > 1;

INSERT INTO cart_reconciliation_audit (customer_id, product_id, variant_id, original_sum_quantity, reconciled_quantity, note)
SELECT customer_id, product_id, NULLIF(v_key, 0), total_quantity, total_quantity, 'Bulk cart volume preserved without truncation'
FROM temp_cart_aggregates
WHERE total_quantity > 100;

UPDATE cart_items c
INNER JOIN temp_cart_aggregates a ON c.cart_item_id = a.keeper_id
SET c.quantity = a.total_quantity,
    c.added_at = a.earliest_added_at;

DELETE c FROM cart_items c
INNER JOIN temp_cart_aggregates a 
  ON c.customer_id = a.customer_id 
  AND c.product_id = a.product_id 
  AND COALESCE(c.variant_id, 0) = a.v_key
WHERE c.cart_item_id != a.keeper_id;

DROP TEMPORARY TABLE IF EXISTS temp_cart_aggregates;

-- 4. Cart Schema Enhancements
SET @drop_uq := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart_items' AND INDEX_NAME = 'uq_customer_product');
SET @stmt := IF(@drop_uq > 0, 'ALTER TABLE cart_items DROP INDEX uq_customer_product', 'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_vk := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart_items' AND COLUMN_NAME = 'variant_key');
SET @stmt := IF(@col_vk = 0, 
    'ALTER TABLE cart_items ADD COLUMN variant_key BIGINT GENERATED ALWAYS AS (COALESCE(variant_id, 0)) STORED AFTER variant_id', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_cart_uq := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart_items' AND INDEX_NAME = 'uq_cart_customer_product_variant');
SET @stmt := IF(@idx_cart_uq = 0, 
    'ALTER TABLE cart_items ADD CONSTRAINT uq_cart_customer_product_variant UNIQUE (customer_id, product_id, variant_key)', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_cart_var := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart_items' AND INDEX_NAME = 'idx_cart_variant');
SET @stmt := IF(@idx_cart_var = 0, 
    'CREATE INDEX idx_cart_variant ON cart_items(variant_id)', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @fk_cart_var := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart_items' AND CONSTRAINT_NAME = 'fk_cart_variant');
SET @stmt := IF(@fk_cart_var = 0, 
    'ALTER TABLE cart_items ADD CONSTRAINT fk_cart_variant FOREIGN KEY (variant_id) REFERENCES product_variants(variant_id) ON DELETE RESTRICT', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5. Orders & Order Items Schema Enhancements
SET @col_ord_idemp := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'idempotency_key');
SET @stmt := IF(@col_ord_idemp = 0, 
    'ALTER TABLE orders ADD COLUMN idempotency_key VARCHAR(128) NULL AFTER customer_id, ADD CONSTRAINT uq_orders_customer_idempotency UNIQUE (customer_id, idempotency_key)', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_oi_var := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order_items' AND COLUMN_NAME = 'variant_id');
SET @stmt := IF(@col_oi_var = 0, 
    'ALTER TABLE order_items ADD COLUMN variant_id BIGINT NULL AFTER product_id', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_oi_sku := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order_items' AND COLUMN_NAME = 'sku');
SET @stmt := IF(@col_oi_sku = 0, 
    'ALTER TABLE order_items ADD COLUMN sku VARCHAR(100) NULL AFTER variant_id', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_oi_vname := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order_items' AND COLUMN_NAME = 'variant_name');
SET @stmt := IF(@col_oi_vname = 0, 
    'ALTER TABLE order_items ADD COLUMN variant_name VARCHAR(255) NULL AFTER sku', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6. Payments Quarantine and Immutable Attempts
CREATE TABLE IF NOT EXISTS payments_quarantine (
    quarantine_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    original_payment_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    payment_mode VARCHAR(50) NOT NULL,
    transaction_ref VARCHAR(255) NULL,
    gateway_transaction_id VARCHAR(255) NULL,
    quarantine_reason VARCHAR(100) NOT NULL,
    quarantined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Quarantine duplicate gateway_transaction_id without string manipulation
INSERT INTO payments_quarantine (original_payment_id, order_id, amount, payment_mode, transaction_ref, gateway_transaction_id, quarantine_reason)
SELECT p.payment_id, p.order_id, p.amount, p.payment_mode, p.transaction_ref, p.gateway_transaction_id, 'DUPLICATE_GATEWAY_TX_ID'
FROM payments p
INNER JOIN (
    SELECT gateway_transaction_id 
    FROM payments 
    WHERE gateway_transaction_id IS NOT NULL AND TRIM(gateway_transaction_id) != ''
    GROUP BY gateway_transaction_id 
    HAVING COUNT(*) > 1
) dup ON p.gateway_transaction_id = dup.gateway_transaction_id
WHERE p.payment_id NOT IN (
    SELECT MIN(payment_id) 
    FROM payments 
    WHERE gateway_transaction_id = dup.gateway_transaction_id
)
AND p.payment_id NOT IN (SELECT original_payment_id FROM payments_quarantine);

DELETE FROM payments WHERE payment_id IN (SELECT original_payment_id FROM payments_quarantine);

-- Payments schema columns
SET @col_pay_att := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'attempt_number');
SET @stmt := IF(@col_pay_att = 0, 
    'ALTER TABLE payments ADD COLUMN attempt_number INT NOT NULL DEFAULT 1 AFTER order_id', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_pay_gwo := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'gateway_order_id');
SET @stmt := IF(@col_pay_gwo = 0, 
    'ALTER TABLE payments ADD COLUMN gateway_order_id VARCHAR(100) NULL AFTER payment_mode', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_pay_exp := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'expected_amount');
SET @stmt := IF(@col_pay_exp = 0, 
    'ALTER TABLE payments ADD COLUMN expected_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00 AFTER amount', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_pay_cap := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'captured_amount');
SET @stmt := IF(@col_pay_cap = 0, 
    'ALTER TABLE payments ADD COLUMN captured_amount DECIMAL(12,2) NULL AFTER expected_amount', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_pay_cur := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'currency');
SET @stmt := IF(@col_pay_cur = 0, 
    'ALTER TABLE payments ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT ''INR'' AFTER captured_amount', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Backfill expected_amount from amount and set default currency
UPDATE payments 
SET expected_amount = amount,
    currency = 'INR'
WHERE expected_amount = 0.00;

-- Backfill chronological attempt numbering
UPDATE payments p
JOIN (
    SELECT payment_id, ROW_NUMBER() OVER (PARTITION BY order_id ORDER BY COALESCE(created_at, payment_date) ASC, payment_id ASC) AS seq
    FROM payments
) ranked ON p.payment_id = ranked.payment_id
SET p.attempt_number = ranked.seq;

-- Normalize transaction_ref before unique index
UPDATE payments 
SET transaction_ref = CONCAT('TXN_ORD', order_id, '_ATT', attempt_number, '_', payment_id)
WHERE transaction_ref IS NULL OR TRIM(transaction_ref) = '';

-- Normalize empty gateway_transaction_id to NULL
UPDATE payments SET gateway_transaction_id = NULL WHERE TRIM(gateway_transaction_id) = '';

-- Constraints on payments
SET @uq_pay_ref := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND CONSTRAINT_NAME = 'uq_payments_transaction_ref');
SET @stmt := IF(@uq_pay_ref = 0, 
    'ALTER TABLE payments ADD CONSTRAINT uq_payments_transaction_ref UNIQUE (transaction_ref)', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @uq_pay_att := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND CONSTRAINT_NAME = 'uq_payments_order_attempt');
SET @stmt := IF(@uq_pay_att = 0, 
    'ALTER TABLE payments ADD CONSTRAINT uq_payments_order_attempt UNIQUE (order_id, attempt_number)', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @uq_pay_gtx := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND CONSTRAINT_NAME = 'uq_payments_gateway_tx');
SET @stmt := IF(@uq_pay_gtx = 0, 
    'ALTER TABLE payments ADD CONSTRAINT uq_payments_gateway_tx UNIQUE (gateway_transaction_id)', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_pay_gwo := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND INDEX_NAME = 'idx_payments_gateway_order');
SET @stmt := IF(@idx_pay_gwo = 0, 
    'CREATE INDEX idx_payments_gateway_order ON payments (gateway_order_id)', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 7. Checkout Idempotency Table
CREATE TABLE IF NOT EXISTS checkout_idempotency_keys (
    customer_id BIGINT NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    order_id BIGINT NULL,
    response_body TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PROCESSING',
    created_at DATETIME NOT NULL,
    expires_at DATETIME NOT NULL,
    updated_at DATETIME NULL,
    PRIMARY KEY (customer_id, idempotency_key),
    INDEX idx_idempotency_expires (expires_at)
);

-- 8. Durable Payment Refund Tasks (Transactional Outbox)
CREATE TABLE IF NOT EXISTS payment_refund_tasks (
    task_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    payment_id BIGINT NOT NULL,
    gateway_payment_id VARCHAR(100) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 5,
    next_retry_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lease_expires_at DATETIME NULL,
    worker_id VARCHAR(100) NULL,
    gateway_refund_id VARCHAR(100) NULL,
    error_message TEXT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_refund_idempotency_key (idempotency_key),
    INDEX idx_refund_status_retry (status, next_retry_at, lease_expires_at)
);

-- 9. Enhance payment_webhook_events with Leasing & Fencing
SET @col_wh_fence := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payment_webhook_events' AND COLUMN_NAME = 'fencing_token');
SET @stmt := IF(@col_wh_fence = 0, 
    'ALTER TABLE payment_webhook_events ADD COLUMN fencing_token VARCHAR(64) NULL AFTER status', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_wh_lease := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payment_webhook_events' AND COLUMN_NAME = 'lease_expires_at');
SET @stmt := IF(@col_wh_lease = 0, 
    'ALTER TABLE payment_webhook_events ADD COLUMN lease_expires_at DATETIME NULL AFTER fencing_token', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_wh_retries := (SELECT COUNT(*) FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payment_webhook_events' AND COLUMN_NAME = 'retry_count');
SET @stmt := IF(@col_wh_retries = 0, 
    'ALTER TABLE payment_webhook_events ADD COLUMN retry_count INT NOT NULL DEFAULT 0 AFTER lease_expires_at', 
    'SELECT 1');
PREPARE stmt FROM @stmt; EXECUTE stmt; DEALLOCATE PREPARE stmt;
