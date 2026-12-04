-- CMPE 343 E-Commerce Project
-- Run after schema.sql and seed.sql.
-- Creates the shared application account and grants database-level access.

CREATE USER IF NOT EXISTS 'myuser'@'localhost' IDENTIFIED BY '1234';

GRANT SELECT, INSERT, UPDATE, DELETE
ON ecommerce_db.*
TO 'myuser'@'localhost';

FLUSH PRIVILEGES;
