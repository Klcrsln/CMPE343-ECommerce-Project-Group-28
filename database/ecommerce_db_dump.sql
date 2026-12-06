-- MySQL dump 10.13  Distrib 26.10.0, for macos27.2 (arm64)
--
-- Host: localhost    Database: ecommerce_db
-- ------------------------------------------------------
-- Server version	26.10.0

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `ecommerce_db`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `ecommerce_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `ecommerce_db`;

--
-- Table structure for table `admin_actions`
--

DROP TABLE IF EXISTS `admin_actions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_actions` (
  `action_id` int NOT NULL AUTO_INCREMENT,
  `admin_id` int NOT NULL,
  `target_user_id` int NOT NULL,
  `action_type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `old_status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `new_status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `old_role` enum('CUSTOMER','SELLER','ADMIN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `new_role` enum('CUSTOMER','SELLER','ADMIN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_undone` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`action_id`),
  KEY `idx_admin_actions_admin` (`admin_id`),
  KEY `idx_admin_actions_target` (`target_user_id`),
  CONSTRAINT `fk_admin_actions_admin` FOREIGN KEY (`admin_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_admin_actions_target` FOREIGN KEY (`target_user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_actions`
--

LOCK TABLES `admin_actions` WRITE;
/*!40000 ALTER TABLE `admin_actions` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_actions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cart_items`
--

DROP TABLE IF EXISTS `cart_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cart_items` (
  `user_id` int NOT NULL,
  `product_id` int NOT NULL,
  `quantity` int NOT NULL,
  PRIMARY KEY (`user_id`,`product_id`),
  KEY `fk_cart_items_product` (`product_id`),
  CONSTRAINT `fk_cart_items_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_cart_items_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_cart_items_quantity` CHECK ((`quantity` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cart_items`
--

LOCK TABLES `cart_items` WRITE;
/*!40000 ALTER TABLE `cart_items` DISABLE KEYS */;
/*!40000 ALTER TABLE `cart_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categories`
--

DROP TABLE IF EXISTS `categories`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categories` (
  `category_id` int NOT NULL AUTO_INCREMENT,
  `category_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`category_id`),
  UNIQUE KEY `category_name` (`category_name`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categories`
--

LOCK TABLES `categories` WRITE;
/*!40000 ALTER TABLE `categories` DISABLE KEYS */;
INSERT INTO `categories` VALUES (3,'Electronics'),(1,'Home and Furniture'),(2,'Stationery and Office');
/*!40000 ALTER TABLE `categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `coupons`
--

DROP TABLE IF EXISTS `coupons`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `coupons` (
  `coupon_id` int NOT NULL AUTO_INCREMENT,
  `coupon_code` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `discount_type` enum('PERCENT','FIXED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `discount_value` decimal(10,2) NOT NULL,
  `min_order_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
  `valid_from` datetime DEFAULT NULL,
  `valid_until` datetime DEFAULT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  `wheel_weight` int NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`coupon_id`),
  UNIQUE KEY `coupon_code` (`coupon_code`),
  CONSTRAINT `chk_coupons_discount_value` CHECK (((`discount_value` > 0) and ((`discount_type` <> _utf8mb4'PERCENT') or (`discount_value` <= 100)))),
  CONSTRAINT `chk_coupons_min_order` CHECK ((`min_order_amount` >= 0)),
  CONSTRAINT `chk_coupons_validity` CHECK (((`valid_from` is null) or (`valid_until` is null) or (`valid_until` >= `valid_from`))),
  CONSTRAINT `chk_coupons_wheel_weight` CHECK ((`wheel_weight` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `coupons`
--

LOCK TABLES `coupons` WRITE;
/*!40000 ALTER TABLE `coupons` DISABLE KEYS */;
INSERT INTO `coupons` VALUES (1,'WHEEL5','PERCENT',5.00,0.00,NULL,NULL,1,40,'2026-12-03 19:30:52'),(2,'WHEEL10','PERCENT',10.00,0.00,NULL,NULL,1,20,'2026-12-03 19:30:52'),(3,'WHEEL20','PERCENT',20.00,500.00,NULL,NULL,1,5,'2026-12-03 19:30:52'),(4,'SAVE25','FIXED',25.00,0.00,NULL,NULL,1,25,'2026-12-03 19:30:52'),(5,'SAVE50','FIXED',50.00,300.00,NULL,NULL,1,10,'2026-12-03 19:30:52');
/*!40000 ALTER TABLE `coupons` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `order_items`
--

DROP TABLE IF EXISTS `order_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_items` (
  `order_item_id` int NOT NULL AUTO_INCREMENT,
  `order_id` int NOT NULL,
  `product_id` int NOT NULL,
  `product_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `quantity` int NOT NULL,
  `unit_price` decimal(10,2) NOT NULL,
  `vat_rate` decimal(5,2) NOT NULL,
  `line_total` decimal(10,2) NOT NULL,
  PRIMARY KEY (`order_item_id`),
  KEY `fk_order_items_order` (`order_id`),
  KEY `idx_order_items_product` (`product_id`),
  CONSTRAINT `fk_order_items_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`order_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_order_items_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_order_items_price` CHECK ((`unit_price` > 0)),
  CONSTRAINT `chk_order_items_quantity` CHECK ((`quantity` > 0)),
  CONSTRAINT `chk_order_items_vat` CHECK (((`vat_rate` >= 0) and (`vat_rate` <= 100)))
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `order_items`
--

LOCK TABLES `order_items` WRITE;
/*!40000 ALTER TABLE `order_items` DISABLE KEYS */;
INSERT INTO `order_items` VALUES (1,1,1,'Office Desk',1,2499.90,20.00,2999.88),(2,2,31,'Wireless Mouse',1,399.00,20.00,478.80);
/*!40000 ALTER TABLE `order_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `orders`
--

DROP TABLE IF EXISTS `orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `order_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `user_coupon_id` int DEFAULT NULL,
  `subtotal` decimal(10,2) NOT NULL,
  `vat_total` decimal(10,2) NOT NULL,
  `shipping_fee` decimal(10,2) NOT NULL DEFAULT '0.00',
  `coupon_discount` decimal(10,2) NOT NULL DEFAULT '0.00',
  `first_order_discount` decimal(10,2) NOT NULL DEFAULT '0.00',
  `grand_total` decimal(10,2) NOT NULL,
  `delivery_address` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `payment_method` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'COD',
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DELIVERED',
  `wheel_spun` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`order_id`),
  UNIQUE KEY `user_coupon_id` (`user_coupon_id`),
  KEY `fk_orders_user_coupon_owner` (`user_coupon_id`,`user_id`),
  KEY `idx_orders_user` (`user_id`),
  KEY `idx_orders_created_at` (`created_at`),
  CONSTRAINT `fk_orders_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_orders_user_coupon_owner` FOREIGN KEY (`user_coupon_id`, `user_id`) REFERENCES `user_coupons` (`user_coupon_id`, `user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_orders_amounts` CHECK (((`subtotal` >= 0) and (`vat_total` >= 0) and (`shipping_fee` >= 0) and (`coupon_discount` >= 0) and (`first_order_discount` >= 0) and (`grand_total` >= 0)))
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `orders`
--

LOCK TABLES `orders` WRITE;
/*!40000 ALTER TABLE `orders` DISABLE KEYS */;
INSERT INTO `orders` VALUES (1,1,NULL,2499.90,499.98,0.00,0.00,149.99,2849.89,'Example Street 10, Istanbul, Türkiye','COD','DELIVERED',1,'2026-11-28 11:30:00'),(2,1,1,399.00,79.80,49.90,25.00,0.00,503.70,'Example Avenue 25, Istanbul, Türkiye','COD','DELIVERED',0,'2026-11-29 13:45:00');
/*!40000 ALTER TABLE `orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `products`
--

DROP TABLE IF EXISTS `products`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `products` (
  `product_id` int NOT NULL AUTO_INCREMENT,
  `seller_id` int NOT NULL,
  `category_id` int NOT NULL,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `price` decimal(10,2) NOT NULL,
  `product_condition` enum('NEW','SECONDHAND') COLLATE utf8mb4_unicode_ci NOT NULL,
  `rating_avg` decimal(3,2) NOT NULL DEFAULT '0.00',
  `rating_count` int unsigned NOT NULL DEFAULT '0',
  `vat_rate` decimal(5,2) NOT NULL,
  `stock` int NOT NULL DEFAULT '0',
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`product_id`),
  KEY `idx_products_name` (`name`),
  KEY `idx_products_seller` (`seller_id`),
  KEY `idx_products_category` (`category_id`),
  CONSTRAINT `fk_products_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`category_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_products_seller` FOREIGN KEY (`seller_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_products_price` CHECK ((`price` > 0)),
  CONSTRAINT `chk_products_rating` CHECK (((`rating_avg` >= 0) and (`rating_avg` <= 5))),
  CONSTRAINT `chk_products_stock` CHECK ((`stock` >= 0)),
  CONSTRAINT `chk_products_vat` CHECK (((`vat_rate` >= 0) and (`vat_rate` <= 100)))
) ENGINE=InnoDB AUTO_INCREMENT=47 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `products`
--

LOCK TABLES `products` WRITE;
/*!40000 ALTER TABLE `products` DISABLE KEYS */;
INSERT INTO `products` VALUES (1,2,1,'Office Desk',2499.90,'NEW',5.00,1,20.00,11,1,'2026-12-03 19:30:52'),(2,2,1,'Ergonomic Office Chair',3299.00,'NEW',0.00,0,20.00,12,1,'2026-12-03 19:30:52'),(3,2,1,'Bookshelf',1899.50,'NEW',0.00,0,20.00,10,1,'2026-12-03 19:30:52'),(4,2,1,'Bedside Table',899.90,'NEW',0.00,0,20.00,18,1,'2026-12-03 19:30:52'),(5,2,1,'Dining Table',5499.00,'NEW',0.00,0,20.00,5,1,'2026-12-03 19:30:52'),(6,2,1,'TV Stand',2799.00,'NEW',0.00,0,20.00,7,1,'2026-12-03 19:30:52'),(7,2,1,'Three-Seater Sofa',12499.00,'NEW',0.00,0,20.00,3,1,'2026-12-03 19:30:52'),(8,2,1,'Floor Lamp',749.90,'NEW',0.00,0,20.00,20,1,'2026-12-03 19:30:52'),(9,2,1,'Rug 160x230',1599.00,'NEW',0.00,0,20.00,9,1,'2026-12-03 19:30:52'),(10,2,1,'Wall Shelf',399.90,'NEW',0.00,0,20.00,25,1,'2026-12-03 19:30:52'),(11,2,1,'Second-Hand Office Chair',950.00,'SECONDHAND',0.00,0,20.00,2,1,'2026-12-03 19:30:52'),(12,2,1,'Coffee Table',1199.00,'NEW',0.00,0,20.00,8,1,'2026-12-03 19:30:52'),(13,2,1,'Wardrobe',7999.00,'NEW',0.00,0,20.00,4,1,'2026-12-03 19:30:52'),(14,2,1,'Kitchen Chair',599.00,'NEW',0.00,0,20.00,16,1,'2026-12-03 19:30:52'),(15,2,1,'Table Lamp',349.90,'NEW',0.00,0,20.00,22,1,'2026-12-03 19:30:52'),(16,2,2,'A4 Copy Paper',179.90,'NEW',0.00,0,10.00,40,1,'2026-12-03 19:30:52'),(17,2,2,'Ballpoint Pen Set',89.90,'NEW',0.00,0,10.00,60,1,'2026-12-03 19:30:52'),(18,2,2,'Spiral Notebook',59.90,'NEW',0.00,0,10.00,75,1,'2026-12-03 19:30:52'),(19,2,2,'Desktop Organizer',249.00,'NEW',0.00,0,20.00,30,1,'2026-12-03 19:30:52'),(20,2,2,'Stapler',129.90,'NEW',0.00,0,20.00,24,1,'2026-12-03 19:30:52'),(21,2,2,'Highlighter Set',74.50,'NEW',0.00,0,10.00,50,1,'2026-12-03 19:30:52'),(22,2,2,'File Folder',39.90,'NEW',0.00,0,10.00,80,1,'2026-12-03 19:30:52'),(23,2,2,'Mechanical Pencil',49.90,'NEW',0.00,0,10.00,45,1,'2026-12-03 19:30:52'),(24,2,2,'Whiteboard',699.00,'NEW',0.00,0,20.00,11,1,'2026-12-03 19:30:52'),(25,2,2,'Desk Lamp',459.00,'NEW',0.00,0,20.00,14,1,'2026-12-03 19:30:52'),(26,2,2,'Calculator',299.00,'NEW',0.00,0,20.00,19,1,'2026-12-03 19:30:52'),(27,2,2,'Sticky Notes',34.90,'NEW',0.00,0,10.00,100,1,'2026-12-03 19:30:52'),(28,2,2,'Second-Hand Office Filing Cabinet',1200.00,'SECONDHAND',0.00,0,20.00,1,1,'2026-12-03 19:30:52'),(29,2,2,'Scissors',44.90,'NEW',0.00,0,10.00,35,1,'2026-12-03 19:30:52'),(30,2,2,'Packing Tape',29.90,'NEW',0.00,0,10.00,90,1,'2026-12-03 19:30:52'),(31,2,3,'Wireless Mouse',399.00,'NEW',4.00,1,20.00,34,1,'2026-12-03 19:30:52'),(32,2,3,'Mechanical Keyboard',1499.00,'NEW',0.00,0,20.00,13,1,'2026-12-03 19:30:52'),(33,2,3,'27-Inch Monitor',5999.00,'NEW',0.00,0,20.00,6,1,'2026-12-03 19:30:52'),(34,2,3,'USB-C Hub',799.00,'NEW',0.00,0,20.00,17,1,'2026-12-03 19:30:52'),(35,2,3,'Bluetooth Headphones',1299.00,'NEW',0.00,0,20.00,21,1,'2026-12-03 19:30:52'),(36,2,3,'External SSD 1TB',2799.00,'NEW',0.00,0,20.00,8,1,'2026-12-03 19:30:52'),(37,2,3,'Webcam',899.00,'NEW',0.00,0,20.00,15,1,'2026-12-03 19:30:52'),(38,2,3,'Laptop Stand',549.00,'NEW',0.00,0,20.00,23,1,'2026-12-03 19:30:52'),(39,2,3,'Powerbank 20000mAh',999.00,'NEW',0.00,0,20.00,18,1,'2026-12-03 19:30:52'),(40,2,3,'Wireless Charger',649.00,'NEW',0.00,0,20.00,12,1,'2026-12-03 19:30:52'),(41,2,3,'Second-Hand Tablet',3500.00,'SECONDHAND',0.00,0,20.00,2,1,'2026-12-03 19:30:52'),(42,2,3,'HDMI Kablosu',119.00,'NEW',0.00,0,20.00,40,1,'2026-12-03 19:30:52'),(43,2,3,'Portable Bluetooth Speaker',799.00,'NEW',0.00,0,20.00,16,1,'2026-12-03 19:30:52'),(44,2,3,'Wi-Fi Router',1599.00,'NEW',0.00,0,20.00,9,1,'2026-12-03 19:30:52'),(45,2,3,'Smart LED Bulb',199.00,'NEW',0.00,0,20.00,28,1,'2026-12-03 19:30:52'),(46,2,1,'Mona Lisa Portrait',14999.00,'NEW',0.00,0,20.00,5,1,'2026-12-03 19:30:52');
/*!40000 ALTER TABLE `products` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ratings`
--

DROP TABLE IF EXISTS `ratings`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ratings` (
  `rating_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `product_id` int NOT NULL,
  `score` tinyint unsigned NOT NULL,
  `comment` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`rating_id`),
  UNIQUE KEY `uq_ratings_user_product` (`user_id`,`product_id`),
  KEY `fk_ratings_product` (`product_id`),
  CONSTRAINT `fk_ratings_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_ratings_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `chk_ratings_score` CHECK ((`score` between 1 and 5))
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ratings`
--

LOCK TABLES `ratings` WRITE;
/*!40000 ALTER TABLE `ratings` DISABLE KEYS */;
INSERT INTO `ratings` VALUES (1,1,1,5,'A sturdy and practical desk.','2026-11-29 14:00:00'),(2,1,31,4,'Great value for money.','2026-11-29 14:05:00');
/*!40000 ALTER TABLE `ratings` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_coupons`
--

DROP TABLE IF EXISTS `user_coupons`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_coupons` (
  `user_coupon_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `coupon_id` int NOT NULL,
  `source_order_id` int DEFAULT NULL,
  `is_used` tinyint(1) NOT NULL DEFAULT '0',
  `won_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `used_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`user_coupon_id`),
  UNIQUE KEY `uq_user_coupon_owner` (`user_coupon_id`,`user_id`),
  UNIQUE KEY `source_order_id` (`source_order_id`),
  KEY `fk_user_coupons_user` (`user_id`),
  KEY `fk_user_coupons_coupon` (`coupon_id`),
  CONSTRAINT `fk_user_coupons_coupon` FOREIGN KEY (`coupon_id`) REFERENCES `coupons` (`coupon_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_user_coupons_source_order` FOREIGN KEY (`source_order_id`) REFERENCES `orders` (`order_id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_user_coupons_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_coupons`
--

LOCK TABLES `user_coupons` WRITE;
/*!40000 ALTER TABLE `user_coupons` DISABLE KEYS */;
INSERT INTO `user_coupons` VALUES (1,1,4,1,1,'2026-11-28 11:31:00','2026-11-29 13:45:00');
/*!40000 ALTER TABLE `user_coupons` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `user_id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `surname` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role` enum('CUSTOMER','SELLER','ADMIN') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'CUSTOMER',
  `seller_status` enum('NONE','PENDING','APPROVED','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NONE',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `username` (`username`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'cust','$2a$12$CfIppPSunQDLE7jpxZEcOeiN34QG7XkpC9UJlnFwVs1iKKsIw7/0u','Ada','Customer','cust@example.com','CUSTOMER','NONE','2026-12-03 19:30:52'),(2,'sell','$2a$12$/qURgDuWHJmUpc.G2VT2MOkOp5YqW2Eu1G1ucrf33379PBzbKo34m','Deniz','Seller','sell@example.com','SELLER','APPROVED','2026-12-03 19:30:52'),(3,'admin','$2a$12$QCzdosPSsmCrMbrLJgHDNOyjD6OtPlsAqNyDAYKP89SDc2jWHlz3e','Ece','Admin','admin@example.com','ADMIN','NONE','2026-12-03 19:30:52');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-03 22:31:01

-- Course database user setup (matches database/ecommerce_db.sql)
CREATE USER IF NOT EXISTS 'myuser'@'localhost' IDENTIFIED BY '1234';
GRANT SELECT, INSERT, UPDATE, DELETE ON ecommerce_db.* TO 'myuser'@'localhost';
FLUSH PRIVILEGES;
