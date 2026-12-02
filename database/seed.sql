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
(1, 'cust', '$2a$12$f1sjzRy239l/iVRhXQuJpOweBgqU0oy08T8aJu2LgOxxpnqRFrwC.', 'Ada', 'Customer', 'cust@example.com', 'CUSTOMER', 'NONE'),
(2, 'sell', '$2a$12$L3pWlS/gNXTZGNxIMeJXkO2BIQmAF5aKdP525e7.9iSMg.1dKi6bC', 'Deniz', 'Seller', 'sell@example.com', 'SELLER', 'APPROVED'),
(3, 'admin', '$2a$12$KtNWSV0blH0S1DcEugOEf.3MMBC.KAfSPEeaPMgZyKfyoEFCk65Wm', 'Ece', 'Admin', 'admin@example.com', 'ADMIN', 'NONE');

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
(45,2,3,'Smart LED Bulb',199.00,'NEW',0.00,0,20.00,28,TRUE);

INSERT INTO coupons (coupon_id, coupon_code, discount_type, discount_value) VALUES
(1, 'WHEEL5', 'PERCENT', 5.00),
(2, 'WHEEL10', 'PERCENT', 10.00),
(3, 'WHEEL20', 'PERCENT', 20.00),
(4, 'SAVE25', 'FIXED', 25.00),
(5, 'SAVE50', 'FIXED', 50.00);

-- Sample completed purchases. Coupon is attached after its user_coupons row exists.
INSERT INTO orders
(order_id, user_id, user_coupon_id, subtotal, vat_total, shipping_fee,
 coupon_discount, grand_total, delivery_address, payment_method, status,
 wheel_spun, created_at)
VALUES
(1, 1, NULL, 2499.90, 499.98, 0.00, 0.00, 2999.88,
 'Example Street 10, Istanbul, Türkiye', 'COD', 'DELIVERED',
 TRUE, '2026-11-28 14:30:00'),

(2, 1, NULL, 399.00, 79.80, 49.90, 25.00, 503.70,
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
