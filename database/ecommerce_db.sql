-- CMPE 343 E-Commerce Project - complete database script
-- Usage: mysql -u root -p < database/ecommerce_db.sql
-- WARNING: drops and recreates ecommerce_db (all existing data is lost).

DROP DATABASE IF EXISTS ecommerce_db;

-- ===== SCHEMA =====
-- CMPE 343 E-Commerce Project
-- Run order:
--   1. schema.sql
--   2. seed.sql
--   3. user_setup.sql
-- This file creates the database structure. It does not delete existing data.

CREATE DATABASE IF NOT EXISTS ecommerce_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ecommerce_db;

CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    name VARCHAR(80) NOT NULL,
    surname VARCHAR(80) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    role ENUM('CUSTOMER', 'SELLER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    seller_status ENUM('NONE', 'PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'NONE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE coupons (
    coupon_id INT AUTO_INCREMENT PRIMARY KEY,
    coupon_code VARCHAR(40) NOT NULL UNIQUE,
    discount_type ENUM('PERCENT', 'FIXED') NOT NULL,
    discount_value DECIMAL(10,2) NOT NULL,

    min_order_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    valid_from DATETIME NULL,
    valid_until DATETIME NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    -- Relative chance on the coupon wheel (0 = not on the wheel).
    wheel_weight INT NOT NULL DEFAULT 0,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_coupons_wheel_weight
        CHECK (wheel_weight >= 0),

    CONSTRAINT chk_coupons_discount_value
        CHECK (
            discount_value > 0
            AND (
                discount_type <> 'PERCENT'
                OR discount_value <= 100
            )
        ),

    CONSTRAINT chk_coupons_min_order
        CHECK (min_order_amount >= 0),

    CONSTRAINT chk_coupons_validity
        CHECK (
            valid_from IS NULL
            OR valid_until IS NULL
            OR valid_until >= valid_from
        )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE products (
    product_id INT AUTO_INCREMENT PRIMARY KEY,
    seller_id INT NOT NULL,
    category_id INT NOT NULL,
    name VARCHAR(150) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    product_condition ENUM('NEW', 'SECONDHAND') NOT NULL,
    rating_avg DECIMAL(3,2) NOT NULL DEFAULT 0.00,
    rating_count INT UNSIGNED NOT NULL DEFAULT 0,
    vat_rate DECIMAL(5,2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_products_price CHECK (price > 0),
    CONSTRAINT chk_products_stock CHECK (stock >= 0),
    CONSTRAINT chk_products_vat CHECK (vat_rate >= 0 AND vat_rate <= 100),
    CONSTRAINT chk_products_rating CHECK (rating_avg >= 0 AND rating_avg <= 5),
    CONSTRAINT fk_products_seller FOREIGN KEY (seller_id)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_products_category FOREIGN KEY (category_id)
        REFERENCES categories(category_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_products_name (name),
    INDEX idx_products_seller (seller_id),
    INDEX idx_products_category (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE cart_items (
    user_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (user_id, product_id),
    CONSTRAINT chk_cart_items_quantity CHECK (quantity > 0),
    CONSTRAINT fk_cart_items_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id)
        REFERENCES products(product_id) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- source_order_id is linked to orders after the orders table is created.
CREATE TABLE user_coupons (
    user_coupon_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    coupon_id INT NOT NULL,
    source_order_id INT NULL UNIQUE,
    is_used BOOLEAN NOT NULL DEFAULT FALSE,
    won_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    used_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT uq_user_coupon_owner UNIQUE (user_coupon_id, user_id),
    CONSTRAINT fk_user_coupons_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_user_coupons_coupon FOREIGN KEY (coupon_id)
        REFERENCES coupons(coupon_id) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE orders (
    order_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    user_coupon_id INT NULL UNIQUE,
    subtotal DECIMAL(10,2) NOT NULL,
    vat_total DECIMAL(10,2) NOT NULL,
    shipping_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    coupon_discount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    first_order_discount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    grand_total DECIMAL(10,2) NOT NULL,
    delivery_address VARCHAR(500) NOT NULL,
    payment_method VARCHAR(30) NOT NULL DEFAULT 'COD',
    status VARCHAR(30) NOT NULL DEFAULT 'DELIVERED',
    wheel_spun BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_orders_amounts CHECK (
        subtotal >= 0 AND vat_total >= 0 AND shipping_fee >= 0
        AND coupon_discount >= 0 AND first_order_discount >= 0 AND grand_total >= 0
    ),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_orders_user_coupon_owner FOREIGN KEY (user_coupon_id, user_id)
        REFERENCES user_coupons(user_coupon_id, user_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_orders_user (user_id),
    INDEX idx_orders_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_items (
    order_item_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    product_id INT NOT NULL,
    product_name VARCHAR(150) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    vat_rate DECIMAL(5,2) NOT NULL,
    line_total DECIMAL(10,2) NOT NULL,
    CONSTRAINT chk_order_items_quantity CHECK (quantity > 0),
    CONSTRAINT chk_order_items_price CHECK (unit_price > 0),
    CONSTRAINT chk_order_items_vat CHECK (vat_rate >= 0 AND vat_rate <= 100),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id)
        REFERENCES orders(order_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id)
        REFERENCES products(product_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_order_items_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ratings (
    rating_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    product_id INT NOT NULL,
    score TINYINT UNSIGNED NOT NULL,
    comment VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_ratings_score CHECK (score BETWEEN 1 AND 5),
    CONSTRAINT uq_ratings_user_product UNIQUE (user_id, product_id),
    CONSTRAINT fk_ratings_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_ratings_product FOREIGN KEY (product_id)
        REFERENCES products(product_id) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE admin_actions (
    action_id INT AUTO_INCREMENT PRIMARY KEY,
    admin_id INT NOT NULL,
    target_user_id INT NOT NULL,
    action_type VARCHAR(50) NOT NULL,
    old_status VARCHAR(20) NULL,
    new_status VARCHAR(20) NULL,
    old_role ENUM('CUSTOMER', 'SELLER', 'ADMIN') NULL,
    new_role ENUM('CUSTOMER', 'SELLER', 'ADMIN') NULL,
    is_undone BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_admin_actions_admin FOREIGN KEY (admin_id)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_admin_actions_target FOREIGN KEY (target_user_id)
        REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_admin_actions_admin (admin_id),
    INDEX idx_admin_actions_target (target_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE user_coupons
    ADD CONSTRAINT fk_user_coupons_source_order
    FOREIGN KEY (source_order_id)
    REFERENCES orders(order_id)
    ON UPDATE CASCADE ON DELETE RESTRICT;


-- ===== SEED DATA =====
-- CMPE 343 E-Commerce Project
-- Run this file after schema.sql.
-- Run once on a newly created database. It inserts demo data.
-- Demo passwords are hashed using BCrypt.
-- These accounts are for development and testing only.

USE ecommerce_db;

INSERT INTO categories (category_id, category_name) VALUES
(1, 'Home and Furniture'),
(2, 'Stationery and Office'),
(3, 'Electronics');

INSERT INTO users
(user_id, username, password_hash, name, surname, email, role, seller_status)
VALUES
(1, 'cust', '$2a$12$CfIppPSunQDLE7jpxZEcOeiN34QG7XkpC9UJlnFwVs1iKKsIw7/0u', 'Ada', 'Customer', 'cust@example.com', 'CUSTOMER', 'NONE'),
(2, 'sell', '$2a$12$/qURgDuWHJmUpc.G2VT2MOkOp5YqW2Eu1G1ucrf33379PBzbKo34m', 'Deniz', 'Seller', 'sell@example.com', 'SELLER', 'APPROVED'),
(3, 'admin', '$2a$12$QCzdosPSsmCrMbrLJgHDNOyjD6OtPlsAqNyDAYKP89SDc2jWHlz3e', 'Ece', 'Admin', 'admin@example.com', 'ADMIN', 'NONE');

INSERT INTO products
(product_id, seller_id, category_id, name, price, product_condition,
 rating_avg, rating_count, vat_rate, stock, is_active)
VALUES
-- Home and Furniture (15 products)
(1,2,1,'Office Desk',2499.90,'NEW',5.00,1,20.00,11,TRUE),
(2,2,1,'Ergonomic Office Chair',3299.00,'NEW',0.00,0,20.00,12,TRUE),
(3,2,1,'Bookshelf',1899.50,'NEW',0.00,0,20.00,10,TRUE),
(4,2,1,'Bedside Table',899.90,'NEW',0.00,0,20.00,18,TRUE),
(5,2,1,'Dining Table',5499.00,'NEW',0.00,0,20.00,5,TRUE),
(6,2,1,'TV Stand',2799.00,'NEW',0.00,0,20.00,7,TRUE),
(7,2,1,'Three-Seater Sofa',12499.00,'NEW',0.00,0,20.00,3,TRUE),
(8,2,1,'Floor Lamp',749.90,'NEW',0.00,0,20.00,20,TRUE),
(9,2,1,'Rug 160x230',1599.00,'NEW',0.00,0,20.00,9,TRUE),
(10,2,1,'Wall Shelf',399.90,'NEW',0.00,0,20.00,25,TRUE),
(11,2,1,'Second-Hand Office Chair',950.00,'SECONDHAND',0.00,0,20.00,2,TRUE),
(12,2,1,'Coffee Table',1199.00,'NEW',0.00,0,20.00,8,TRUE),
(13,2,1,'Wardrobe',7999.00,'NEW',0.00,0,20.00,4,TRUE),
(14,2,1,'Kitchen Chair',599.00,'NEW',0.00,0,20.00,16,TRUE),
(15,2,1,'Table Lamp',349.90,'NEW',0.00,0,20.00,22,TRUE),

-- Stationery and Office (15 products)
(16,2,2,'A4 Copy Paper',179.90,'NEW',0.00,0,10.00,40,TRUE),
(17,2,2,'Ballpoint Pen Set',89.90,'NEW',0.00,0,10.00,60,TRUE),
(18,2,2,'Spiral Notebook',59.90,'NEW',0.00,0,10.00,75,TRUE),
(19,2,2,'Desktop Organizer',249.00,'NEW',0.00,0,20.00,30,TRUE),
(20,2,2,'Stapler',129.90,'NEW',0.00,0,20.00,24,TRUE),
(21,2,2,'Highlighter Set',74.50,'NEW',0.00,0,10.00,50,TRUE),
(22,2,2,'File Folder',39.90,'NEW',0.00,0,10.00,80,TRUE),
(23,2,2,'Mechanical Pencil',49.90,'NEW',0.00,0,10.00,45,TRUE),
(24,2,2,'Whiteboard',699.00,'NEW',0.00,0,20.00,11,TRUE),
(25,2,2,'Desk Lamp',459.00,'NEW',0.00,0,20.00,14,TRUE),
(26,2,2,'Calculator',299.00,'NEW',0.00,0,20.00,19,TRUE),
(27,2,2,'Sticky Notes',34.90,'NEW',0.00,0,10.00,100,TRUE),
(28,2,2,'Second-Hand Office Filing Cabinet',1200.00,'SECONDHAND',0.00,0,20.00,1,TRUE),
(29,2,2,'Scissors',44.90,'NEW',0.00,0,10.00,35,TRUE),
(30,2,2,'Packing Tape',29.90,'NEW',0.00,0,10.00,90,TRUE),

-- Electronics (15 products)
(31,2,3,'Wireless Mouse',399.00,'NEW',4.00,1,20.00,34,TRUE),
(32,2,3,'Mechanical Keyboard',1499.00,'NEW',0.00,0,20.00,13,TRUE),
(33,2,3,'27-Inch Monitor',5999.00,'NEW',0.00,0,20.00,6,TRUE),
(34,2,3,'USB-C Hub',799.00,'NEW',0.00,0,20.00,17,TRUE),
(35,2,3,'Bluetooth Headphones',1299.00,'NEW',0.00,0,20.00,21,TRUE),
(36,2,3,'External SSD 1TB',2799.00,'NEW',0.00,0,20.00,8,TRUE),
(37,2,3,'Webcam',899.00,'NEW',0.00,0,20.00,15,TRUE),
(38,2,3,'Laptop Stand',549.00,'NEW',0.00,0,20.00,23,TRUE),
(39,2,3,'Powerbank 20000mAh',999.00,'NEW',0.00,0,20.00,18,TRUE),
(40,2,3,'Wireless Charger',649.00,'NEW',0.00,0,20.00,12,TRUE),
(41,2,3,'Second-Hand Tablet',3500.00,'SECONDHAND',0.00,0,20.00,2,TRUE),
(42,2,3,'HDMI Kablosu',119.00,'NEW',0.00,0,20.00,40,TRUE),
(43,2,3,'Portable Bluetooth Speaker',799.00,'NEW',0.00,0,20.00,16,TRUE),
(44,2,3,'Wi-Fi Router',1599.00,'NEW',0.00,0,20.00,9,TRUE),
(45,2,3,'Smart LED Bulb',199.00,'NEW',0.00,0,20.00,28,TRUE),
(46,2,1,'Mona Lisa Portrait',14999.00,'NEW',0.00,0,20.00,5,TRUE);

-- Wheel chances: WHEEL5 40%, SAVE25 25%, WHEEL10 20%, SAVE50 10%, WHEEL20 5%.
INSERT INTO coupons (coupon_id, coupon_code, discount_type, discount_value, min_order_amount, wheel_weight) VALUES
(1, 'WHEEL5', 'PERCENT', 5.00, 0.00, 40),
(2, 'WHEEL10', 'PERCENT', 10.00, 0.00, 20),
(3, 'WHEEL20', 'PERCENT', 20.00, 500.00, 5),
(4, 'SAVE25', 'FIXED', 25.00, 0.00, 25),
(5, 'SAVE50', 'FIXED', 50.00, 300.00, 10);

-- Sample completed purchases. Order 1 is cust's first order (5% off + free shipping).
-- Order 2 has not been spun yet, so cust starts with one wheel spin.
-- Coupon is attached after its user_coupons row exists.
INSERT INTO orders
(order_id, user_id, user_coupon_id, subtotal, vat_total, shipping_fee,
 coupon_discount, first_order_discount, grand_total, delivery_address, payment_method, status,
 wheel_spun, created_at)
VALUES
(1, 1, NULL, 2499.90, 499.98, 0.00, 0.00, 149.99, 2849.89,
 'Example Street 10, Istanbul, Türkiye', 'COD', 'DELIVERED',
 TRUE, '2026-11-28 14:30:00'),

(2, 1, NULL, 399.00, 79.80, 49.90, 25.00, 0.00, 503.70,
 'Example Avenue 25, Istanbul, Türkiye', 'COD', 'DELIVERED',
 FALSE, '2026-11-29 16:45:00');

INSERT INTO order_items
(order_item_id, order_id, product_id, product_name, quantity,
 unit_price, vat_rate, line_total)
VALUES
(1, 1, 1, 'Office Desk', 1, 2499.90, 20.00, 2999.88),
(2, 2, 31, 'Wireless Mouse', 1, 399.00, 20.00, 478.80);

-- The first completed order generated a coupon; the second order used it.
INSERT INTO user_coupons
(user_coupon_id, user_id, coupon_id, source_order_id, is_used, won_at, used_at)
VALUES
(1, 1, 4, 1, TRUE, '2026-11-28 14:31:00', '2026-11-29 16:45:00');

UPDATE orders
SET user_coupon_id = 1
WHERE order_id = 2;

INSERT INTO ratings (rating_id, user_id, product_id, score, comment, created_at) VALUES
(1, 1, 1, 5, 'A sturdy and practical desk.', '2026-11-29 17:00:00'),
(2, 1, 31, 4, 'Great value for money.', '2026-11-29 17:05:00');

-- Product rating summaries match the sample ratings above.
UPDATE products
SET rating_avg = 5.00, rating_count = 1
WHERE product_id = 1;

UPDATE products
SET rating_avg = 4.00, rating_count = 1
WHERE product_id = 31;


-- ===== APPLICATION USER =====
-- CMPE 343 E-Commerce Project
-- Run after schema.sql and seed.sql.
-- Creates the shared application account and grants database-level access.

CREATE USER IF NOT EXISTS 'myuser'@'localhost' IDENTIFIED BY '1234';

GRANT SELECT, INSERT, UPDATE, DELETE
ON ecommerce_db.*
TO 'myuser'@'localhost';

FLUSH PRIVILEGES;
