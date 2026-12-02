-- CMPE 343 E-Commerce Project
-- Migration: update existing orders and order_items tables.
-- Run this file once against an existing ecommerce_db database.
-- Existing order and order_item records are preserved.

USE ecommerce_db;

-- Add the columns required by the current application.
-- delivery_address is temporarily nullable so existing rows can be updated.
ALTER TABLE orders
    ADD COLUMN delivery_address VARCHAR(500) NULL,
    ADD COLUMN payment_method VARCHAR(30) NOT NULL DEFAULT 'COD',
    ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'DELIVERED';

-- Existing orders do not contain delivery addresses.
-- Keep this explicit placeholder rather than inventing a real address.
UPDATE orders
SET delivery_address = 'Legacy order - address not recorded'
WHERE delivery_address IS NULL;

-- Enforce the NOT NULL constraint after existing rows have been populated.
ALTER TABLE orders
    MODIFY COLUMN delivery_address VARCHAR(500) NOT NULL;

-- Add line_total as nullable first so existing order items can be populated.
ALTER TABLE order_items
    ADD COLUMN line_total DECIMAL(10,2) NULL;

-- Calculate each line total including VAT.
UPDATE order_items
SET line_total = ROUND(
    unit_price * quantity * (1 + vat_rate / 100),
    2
)
WHERE line_total IS NULL;

-- Enforce the NOT NULL constraint after the calculation.
ALTER TABLE order_items
    MODIFY COLUMN line_total DECIMAL(10,2) NOT NULL;

-- Verify the migrated data.
SELECT order_id, delivery_address, payment_method, status
FROM orders
ORDER BY order_id;

SELECT order_item_id, product_name, unit_price, quantity, vat_rate, line_total
FROM order_items
ORDER BY order_item_id;
