-- V27: Payment Webhook Events and Transaction Lookup Optimization
CREATE TABLE IF NOT EXISTS payment_webhook_events (
    event_id VARCHAR(120) NOT NULL PRIMARY KEY,
    event_type VARCHAR(60) NOT NULL,
    gateway_payment_id VARCHAR(120),
    gateway_order_id VARCHAR(120),
    order_id BIGINT,
    payload TEXT,
    status VARCHAR(30) NOT NULL,
    received_at DATETIME NOT NULL,
    processed_at DATETIME,
    INDEX idx_webhook_payment_id (gateway_payment_id),
    INDEX idx_webhook_order_id (order_id)
);

-- Optimize payment gateway transaction ID lookup
SET @idx_gw := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND INDEX_NAME = 'idx_payments_gateway_txn');

SET @stmt := IF(@idx_gw = 0, 'CREATE INDEX idx_payments_gateway_txn ON payments(gateway_transaction_id)', 'SELECT 1');
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Optimize transaction reference lookup
SET @idx_ref := (SELECT COUNT(*) FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND INDEX_NAME = 'idx_payments_txn_ref');

SET @stmt := IF(@idx_ref = 0, 'CREATE INDEX idx_payments_txn_ref ON payments(transaction_ref)', 'SELECT 1');
PREPARE stmt FROM @stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
