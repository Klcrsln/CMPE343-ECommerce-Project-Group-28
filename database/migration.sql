-- CMPE 343 E-Commerce Project
-- One-time migration for databases created from the earlier schema.sql.
-- Existing orders and order items are preserved.

USE ecommerce_db;

-- Add coupon fields used by CouponDAO and CouponService.
ALTER TABLE coupons
    ADD COLUMN min_order_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN valid_from DATETIME NULL,
    ADD COLUMN valid_until DATETIME NULL,
    ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD CONSTRAINT chk_coupons_min_order CHECK (min_order_amount >= 0),
    ADD CONSTRAINT chk_coupons_validity CHECK (
        valid_from IS NULL
        OR valid_until IS NULL
        OR valid_until >= valid_from
    );

-- Add order fields. Keep these nullable until existing rows are backfilled.
ALTER TABLE orders
    ADD COLUMN delivery_address VARCHAR(500) NULL,
    ADD COLUMN payment_method VARCHAR(30) NULL,
    ADD COLUMN status VARCHAR(30) NULL;

-- Legacy orders have no stored address or status. Their original addresses
-- cannot be recovered, and completed purchases are treated as delivered.
UPDATE orders
SET delivery_address = 'Legacy order - address not recorded'
WHERE delivery_address IS NULL;

UPDATE orders
SET payment_method = 'COD'
WHERE payment_method IS NULL;

UPDATE orders
SET status = 'DELIVERED'
WHERE status IS NULL;

ALTER TABLE orders
    MODIFY COLUMN delivery_address VARCHAR(500) NOT NULL,
    MODIFY COLUMN payment_method VARCHAR(30) NOT NULL DEFAULT 'COD',
    MODIFY COLUMN status VARCHAR(30) NOT NULL DEFAULT 'DELIVERED';

-- Add and backfill line totals for existing order items.
ALTER TABLE order_items
    ADD COLUMN line_total DECIMAL(10,2) NULL;

UPDATE order_items
SET line_total = ROUND(
    unit_price * quantity * (1 + vat_rate / 100),
    2
)
WHERE line_total IS NULL;

ALTER TABLE order_items
    MODIFY COLUMN line_total DECIMAL(10,2) NOT NULL;

-- Verify the migrated data.
SELECT coupon_id, coupon_code, min_order_amount, valid_from, valid_until, is_active
FROM coupons
ORDER BY coupon_id;

SELECT order_id, delivery_address, payment_method, status
FROM orders
ORDER BY order_id;

SELECT order_item_id, product_name, unit_price, quantity, vat_rate, line_total
FROM order_items
ORDER BY order_item_id;
