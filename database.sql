-- VietMarket Java Assignment: IMPORT ONLY INTO A NEW vietmarket_java_sample SCHEMA.
-- Do not use --force. Never import over an existing database.
-- MySQL dump 10.13  Distrib 8.0.45, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: vietmarket_java_sample
-- ------------------------------------------------------
-- Server version	8.0.45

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
-- Current Database: `vietmarket_java_sample`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `vietmarket_java_sample` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `vietmarket_java_sample`;

--
-- Table structure for table `addresses`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `addresses` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `is_default` bit(1) NOT NULL,
  `detail` varchar(300) COLLATE utf8mb4_unicode_ci NOT NULL,
  `district` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `province` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `ward` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_address_user` (`user_id`),
  CONSTRAINT `FK1fa36y2oqhao3wgg2rw1pi459` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `addresses`
--

LOCK TABLES `addresses` WRITE;
/*!40000 ALTER TABLE `addresses` DISABLE KEYS */;
/*!40000 ALTER TABLE `addresses` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_audit_logs`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_audit_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `action` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `actor_email` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `actor_id` bigint DEFAULT NULL,
  `actor_name` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `summary` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `target_id` varchar(60) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `target_type` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_admin_audit_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_audit_logs`
--

LOCK TABLES `admin_audit_logs` WRITE;
/*!40000 ALTER TABLE `admin_audit_logs` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_audit_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categories`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categories` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `icon` varchar(60) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `slug` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `sort_order` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKt8o6pivur7nn124jehx7cygw5` (`name`),
  UNIQUE KEY `UKoul14ho7bctbefv8jywp5v3i2` (`slug`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categories`
--

LOCK TABLES `categories` WRITE;
/*!40000 ALTER TABLE `categories` DISABLE KEYS */;
INSERT INTO `categories` VALUES (1,_binary '','bi-phone','Điện thoại','dien-thoai',1),(2,_binary '','bi-laptop','Laptop','laptop',2),(3,_binary '','bi-tablet','Máy tính bảng','may-tinh-bang',3),(4,_binary '','bi-headphones','Phụ kiện','phu-kien',4),(5,_binary '','bi-smartwatch','Đồng hồ','dong-ho',5),(6,_binary '','bi-camera','Máy ảnh','may-anh',6),(7,_binary '','bi-house','Gia dụng','gia-dung',7),(8,_binary '','bi-bag','Thời trang','thoi-trang',8),(9,_binary '','bi-book','Sách','sach',9),(10,_binary '','bi-bicycle','Thể thao','the-thao',10);
/*!40000 ALTER TABLE `categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `complaints`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `complaints` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `accused_statement` text COLLATE utf8mb4_unicode_ci,
  `closed_at` datetime(6) DEFAULT NULL,
  `code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `complainant_statement` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime(6) NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `escalated_at` datetime(6) DEFAULT NULL,
  `evidence_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `resolution` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('CLOSED','COLLECTING','ESCALATED','NEW','PROCESSING','PROPOSED','RESOLVED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `subject` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `accused_id` bigint DEFAULT NULL,
  `complainant_id` bigint NOT NULL,
  `escalated_to` bigint DEFAULT NULL,
  `handled_by` bigint DEFAULT NULL,
  `order_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK4qh8y24fq3k37yqmvuwsgapfl` (`code`),
  KEY `idx_complaint_status` (`status`),
  KEY `FKog8xhy0scusy48kop3j6w89c4` (`accused_id`),
  KEY `FKdslo86yhaf654rli2g96sol2e` (`complainant_id`),
  KEY `FK11as29i9afrtwvtl75vqkk37j` (`escalated_to`),
  KEY `FKsop0l8er74x05rlnxkabgkjj3` (`handled_by`),
  KEY `FKr32fabkp363nyst1byc5txf9u` (`order_id`),
  CONSTRAINT `FK11as29i9afrtwvtl75vqkk37j` FOREIGN KEY (`escalated_to`) REFERENCES `users` (`id`),
  CONSTRAINT `FKdslo86yhaf654rli2g96sol2e` FOREIGN KEY (`complainant_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKog8xhy0scusy48kop3j6w89c4` FOREIGN KEY (`accused_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKr32fabkp363nyst1byc5txf9u` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `FKsop0l8er74x05rlnxkabgkjj3` FOREIGN KEY (`handled_by`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `complaints`
--

LOCK TABLES `complaints` WRITE;
/*!40000 ALTER TABLE `complaints` DISABLE KEYS */;
/*!40000 ALTER TABLE `complaints` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `conversations`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conversations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `last_message_at` datetime(6) DEFAULT NULL,
  `product_id` bigint DEFAULT NULL,
  `user1_id` bigint NOT NULL,
  `user2_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_conversation_pair` (`user1_id`,`user2_id`),
  KEY `FKqy0ufa6yoqyqsqkdfll9hp24a` (`product_id`),
  KEY `FKe7w0k1xem21pp85wxh5moodnk` (`user2_id`),
  CONSTRAINT `FK8wv0rmd8jb3cqcbyng15ubrmk` FOREIGN KEY (`user1_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKe7w0k1xem21pp85wxh5moodnk` FOREIGN KEY (`user2_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKqy0ufa6yoqyqsqkdfll9hp24a` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `conversations`
--

LOCK TABLES `conversations` WRITE;
/*!40000 ALTER TABLE `conversations` DISABLE KEYS */;
/*!40000 ALTER TABLE `conversations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `customer_notes`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `customer_notes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `note` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `customer_id` bigint NOT NULL,
  `staff_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_cnote_customer` (`customer_id`),
  KEY `FKkati4hgjqucr1wd6iumsa94is` (`staff_id`),
  CONSTRAINT `FKkati4hgjqucr1wd6iumsa94is` FOREIGN KEY (`staff_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKkn345x4gar4l8v546ugctak8w` FOREIGN KEY (`customer_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `customer_notes`
--

LOCK TABLES `customer_notes` WRITE;
/*!40000 ALTER TABLE `customer_notes` DISABLE KEYS */;
/*!40000 ALTER TABLE `customer_notes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `exchange_items`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `exchange_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `note` varchar(300) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `side` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `exchange_request_id` bigint NOT NULL,
  `product_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKig6egtys7hc0lxv206of64jdi` (`exchange_request_id`),
  KEY `FKsttt0140ob8iklelefu1cheqq` (`product_id`),
  CONSTRAINT `FKig6egtys7hc0lxv206of64jdi` FOREIGN KEY (`exchange_request_id`) REFERENCES `exchange_requests` (`id`),
  CONSTRAINT `FKsttt0140ob8iklelefu1cheqq` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `exchange_items`
--

LOCK TABLES `exchange_items` WRITE;
/*!40000 ALTER TABLE `exchange_items` DISABLE KEYS */;
/*!40000 ALTER TABLE `exchange_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `exchange_requests`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `exchange_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cash_difference` decimal(15,2) DEFAULT NULL,
  `code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `message` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `negotiation_note` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('ACCEPTED','CANCELLED','COMPLETED','NEGOTIATING','PENDING','REJECTED','SHIPPING') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `offered_product_id` bigint DEFAULT NULL,
  `owner_id` bigint NOT NULL,
  `requester_id` bigint NOT NULL,
  `target_product_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKp1c4c18r6367ar13yl9vnvhgb` (`code`),
  KEY `idx_ex_requester` (`requester_id`),
  KEY `idx_ex_owner` (`owner_id`),
  KEY `FKpahyrs8276mie6rqkshg4kgyo` (`offered_product_id`),
  KEY `FKm13l0afeahi2bfa7w2cmcsire` (`target_product_id`),
  CONSTRAINT `FKh9kxuhqg71bnyiycu3nt8fwm5` FOREIGN KEY (`requester_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKm13l0afeahi2bfa7w2cmcsire` FOREIGN KEY (`target_product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `FKpahyrs8276mie6rqkshg4kgyo` FOREIGN KEY (`offered_product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `FKrftmvirm0wklp3t5g30fv3099` FOREIGN KEY (`owner_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `exchange_requests`
--

LOCK TABLES `exchange_requests` WRITE;
/*!40000 ALTER TABLE `exchange_requests` DISABLE KEYS */;
/*!40000 ALTER TABLE `exchange_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `faq`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `faq` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `answer` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `category` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `question` varchar(300) COLLATE utf8mb4_unicode_ci NOT NULL,
  `sort_order` int NOT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `created_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_faq_active` (`active`),
  KEY `FKpt6hlg4adp6hd9arqovq8mtb5` (`created_by`),
  CONSTRAINT `FKpt6hlg4adp6hd9arqovq8mtb5` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `faq`
--

LOCK TABLES `faq` WRITE;
/*!40000 ALTER TABLE `faq` DISABLE KEYS */;
INSERT INTO `faq` VALUES (1,_binary '','Bạn vào Đơn hàng của tôi, chọn đơn đã giao, bấm \"Yêu cầu đổi trả\" trong vòng 7 ngày kể từ khi nhận hàng. Nhân viên CSKH sẽ liên hệ trong 24 giờ.','Đổi trả','2026-12-08 22:22:48.111858','Làm sao để đổi trả hàng?',1,'PUBLISHED','2026-12-08 22:22:48.111858',NULL),(2,_binary '','Thời gian giao hàng từ 2-5 ngày làm việc tuỳ khu vực. Bạn có thể theo dõi trạng thái trong mục Đơn hàng của tôi.','Đơn hàng','2026-12-08 22:22:48.116875','Bao lâu thì tôi nhận được hàng?',2,'PUBLISHED','2026-12-08 22:22:48.116875',NULL),(3,_binary '','Có. VietMarket hỗ trợ thanh toán khi nhận hàng (COD), chuyển khoản ngân hàng và ví điện tử MoMo.','Thanh toán','2026-12-08 22:22:48.122813','Tôi có thể thanh toán khi nhận hàng không?',3,'PUBLISHED','2026-12-08 22:22:48.122813',NULL),(4,_binary '','Bạn bấm \"Đăng ký bán\" trên thanh menu, điền thông tin gian hàng và chờ quản trị viên duyệt.','Người bán','2026-12-08 22:22:48.130813','Làm sao để trở thành người bán?',4,'PUBLISHED','2026-12-08 22:22:48.130813',NULL),(5,_binary '','Vào trang Đăng nhập, bấm \"Quên mật khẩu\", nhập email đã đăng ký để đặt lại mật khẩu mới.','Tài khoản','2026-12-08 22:22:48.134808','Tôi quên mật khẩu thì phải làm sao?',5,'PUBLISHED','2026-12-08 22:22:48.134808',NULL);
/*!40000 ALTER TABLE `faq` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `favorites`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `favorites` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `product_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_favorite` (`user_id`,`product_id`),
  KEY `FK6sgu5npe8ug4o42bf9j71x20c` (`product_id`),
  CONSTRAINT `FK6sgu5npe8ug4o42bf9j71x20c` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `FKk7du8b8ewipawnnpg76d55fus` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `favorites`
--

LOCK TABLES `favorites` WRITE;
/*!40000 ALTER TABLE `favorites` DISABLE KEYS */;
/*!40000 ALTER TABLE `favorites` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `messages`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` varchar(2000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `is_read` bit(1) NOT NULL,
  `conversation_id` bigint NOT NULL,
  `sender_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_message_conversation` (`conversation_id`),
  KEY `FK4ui4nnwntodh6wjvck53dbk9m` (`sender_id`),
  CONSTRAINT `FK4ui4nnwntodh6wjvck53dbk9m` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKt492th6wsovh1nush5yl5jj8e` FOREIGN KEY (`conversation_id`) REFERENCES `conversations` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `messages`
--

LOCK TABLES `messages` WRITE;
/*!40000 ALTER TABLE `messages` DISABLE KEYS */;
/*!40000 ALTER TABLE `messages` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notifications`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notifications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `link` varchar(300) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_read` bit(1) NOT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_notification_user` (`user_id`),
  CONSTRAINT `FK9y21adhxn0ayjhfocscqox7bh` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notifications`
--

LOCK TABLES `notifications` WRITE;
/*!40000 ALTER TABLE `notifications` DISABLE KEYS */;
/*!40000 ALTER TABLE `notifications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `order_details`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_details` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `product_image` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `product_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `quantity` int NOT NULL,
  `unit_price` decimal(15,2) NOT NULL,
  `order_id` bigint NOT NULL,
  `product_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKjyu2qbqt8gnvno9oe9j2s2ldk` (`order_id`),
  KEY `FK4q98utpd73imf4yhttm3w0eax` (`product_id`),
  CONSTRAINT `FK4q98utpd73imf4yhttm3w0eax` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `FKjyu2qbqt8gnvno9oe9j2s2ldk` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `order_details`
--

LOCK TABLES `order_details` WRITE;
/*!40000 ALTER TABLE `order_details` DISABLE KEYS */;
/*!40000 ALTER TABLE `order_details` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `orders`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `note` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `payment_method` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `receiver_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `receiver_phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `shipping_address` varchar(400) COLLATE utf8mb4_unicode_ci NOT NULL,
  `shipping_fee` decimal(15,2) NOT NULL,
  `status` enum('CANCELLED','COMPLETED','CONFIRMED','DELIVERED','PENDING','SHIPPING') COLLATE utf8mb4_unicode_ci NOT NULL,
  `total_amount` decimal(15,2) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `buyer_id` bigint NOT NULL,
  `seller_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKgt3o4a5bqj59e9y6wakgk926t` (`code`),
  KEY `idx_order_buyer` (`buyer_id`),
  KEY `idx_order_seller` (`seller_id`),
  CONSTRAINT `FKhtx3insd5ge6w486omk4fnk54` FOREIGN KEY (`buyer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKsb9w6305d2be0rwbtifi7wymp` FOREIGN KEY (`seller_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `orders`
--

LOCK TABLES `orders` WRITE;
/*!40000 ALTER TABLE `orders` DISABLE KEYS */;
/*!40000 ALTER TABLE `orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `product_images`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `product_images` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `sort_order` int DEFAULT NULL,
  `url` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `product_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKqnq71xsohugpqwf3c9gxmsuy` (`product_id`),
  CONSTRAINT `FKqnq71xsohugpqwf3c9gxmsuy` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=51 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `product_images`
--

LOCK TABLES `product_images` WRITE;
/*!40000 ALTER TABLE `product_images` DISABLE KEYS */;
INSERT INTO `product_images` VALUES (1,0,'/images/products/catalog50/sp001.jpg',1),(2,0,'/images/products/catalog50/sp002.jpg',2),(3,0,'/images/products/catalog50/sp003.jpg',3),(4,0,'/images/products/catalog50/sp004.jpg',4),(5,0,'/images/products/catalog50/sp005.jpg',5),(6,0,'/images/products/catalog50/sp006.jpg',6),(7,0,'/images/products/catalog50/sp007.jpg',7),(8,0,'/images/products/catalog50/sp008.jpg',8),(9,0,'/images/products/catalog50/sp009.jpg',9),(10,0,'/images/products/catalog50/sp010.jpg',10),(11,0,'/images/products/catalog50/sp011.jpg',11),(12,0,'/images/products/catalog50/sp012.jpg',12),(13,0,'/images/products/catalog50/sp013.jpg',13),(14,0,'/images/products/catalog50/sp014.jpg',14),(15,0,'/images/products/catalog50/sp015.jpg',15),(16,0,'/images/products/catalog50/sp016.jpg',16),(17,0,'/images/products/catalog50/sp017.jpg',17),(18,0,'/images/products/catalog50/sp018.jpg',18),(19,0,'/images/products/catalog50/sp019.jpg',19),(20,0,'/images/products/catalog50/sp020.jpg',20),(21,0,'/images/products/catalog50/sp021.jpg',21),(22,0,'/images/products/catalog50/sp022.jpg',22),(23,0,'/images/products/catalog50/sp023.jpg',23),(24,0,'/images/products/catalog50/sp024.jpg',24),(25,0,'/images/products/catalog50/sp025.jpg',25),(26,0,'/images/products/catalog50/sp026.jpg',26),(27,0,'/images/products/catalog50/sp027.jpg',27),(28,0,'/images/products/catalog50/sp028.jpg',28),(29,0,'/images/products/catalog50/sp029.jpg',29),(30,0,'/images/products/catalog50/sp030.jpg',30),(31,0,'/images/products/catalog50/sp031.jpg',31),(32,0,'/images/products/catalog50/sp032.jpg',32),(33,0,'/images/products/catalog50/sp033.jpg',33),(34,0,'/images/products/catalog50/sp034.jpg',34),(35,0,'/images/products/catalog50/sp035.jpg',35),(36,0,'/images/products/catalog50/sp036.jpg',36),(37,0,'/images/products/catalog50/sp037.jpg',37),(38,0,'/images/products/catalog50/sp038.jpg',38),(39,0,'/images/products/catalog50/sp039.jpg',39),(40,0,'/images/products/catalog50/sp040.jpg',40),(41,0,'/images/products/catalog50/sp041.jpg',41),(42,0,'/images/products/catalog50/sp042.jpg',42),(43,0,'/images/products/catalog50/sp043.jpg',43),(44,0,'/images/products/catalog50/sp044.jpg',44),(45,0,'/images/products/catalog50/sp045.jpg',45),(46,0,'/images/products/catalog50/sp046.jpg',46),(47,0,'/images/products/catalog50/sp047.jpg',47),(48,0,'/images/products/catalog50/sp048.jpg',48),(49,0,'/images/products/catalog50/sp049.jpg',49),(50,0,'/images/products/catalog50/sp050.jpg',50);
/*!40000 ALTER TABLE `product_images` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `product_information`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `product_information` (
  `product_id` bigint NOT NULL,
  `highlights` text COLLATE utf8mb4_unicode_ci,
  `package_contents` text COLLATE utf8mb4_unicode_ci,
  `return_policy` text COLLATE utf8mb4_unicode_ci,
  `specifications` json DEFAULT NULL,
  `usage_and_care` text COLLATE utf8mb4_unicode_ci,
  `video_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `warranty` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`product_id`),
  CONSTRAINT `FK57jntq90x8gq0alwm86rkbsiu` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `product_information`
--

LOCK TABLES `product_information` WRITE;
/*!40000 ALTER TABLE `product_information` DISABLE KEYS */;
INSERT INTO `product_information` VALUES (1,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Chip A16 Bionic; OLED 6,1 inch; camera chính 48MP; Dynamic Island; 5G.\"}',NULL,NULL,NULL),(2,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Snapdragon 8 Gen 3; RAM 12GB; bộ nhớ 256GB; Dynamic AMOLED 2X 6,8 inch; camera chính 200MP; S Pen.\"}',NULL,NULL,NULL),(3,NULL,NULL,NULL,'{\"Thông số mẫu\": \"RAM 8GB; ROM 256GB; camera chính 200MP; AMOLED 120Hz; pin 5.100mAh; 5G.\"}',NULL,NULL,NULL),(4,NULL,NULL,NULL,'{\"Thông số mẫu\": \"RAM 8GB; ROM 256GB; camera chân dung 32MP; AMOLED; sạc nhanh 67W; 5G.\"}',NULL,NULL,NULL),(5,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Chip A15 Bionic; OLED 6,1 inch; camera kép 12MP; Face ID; pin mẫu từ 90% trở lên.\"}',NULL,NULL,NULL),(6,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Apple M2; RAM 8GB; SSD 256GB; Liquid Retina 13,6 inch; webcam FaceTime HD.\"}',NULL,NULL,NULL),(7,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Intel Core i5; RAM 16GB; SSD 512GB; màn hình Full HD 15,6 inch.\"}',NULL,NULL,NULL),(8,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Intel Core i5; RAM 16GB; SSD 512GB; NVIDIA GeForce RTX 4050; màn hình 144Hz.\"}',NULL,NULL,NULL),(9,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Intel Core i5; RAM 16GB; SSD 512GB; màn hình 14 inch.\"}',NULL,NULL,NULL),(10,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Intel Core i5; RAM 16GB; SSD 512GB; RTX 4050; màn hình 144Hz.\"}',NULL,NULL,NULL),(11,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Apple A14 Bionic; Liquid Retina 10,9 inch; camera 12MP; hỗ trợ Apple Pencil USB-C.\"}',NULL,NULL,NULL),(12,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Exynos 1380; RAM 6GB; ROM 128GB; màn hình 10,9 inch; kèm S Pen theo cấu hình mẫu.\"}',NULL,NULL,NULL),(13,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Snapdragon 870; RAM 8GB; ROM 128GB; màn hình 11 inch 144Hz; pin 8.840mAh.\"}',NULL,NULL,NULL),(14,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Apple M1; màn hình 10,9 inch; hỗ trợ Apple Pencil thế hệ 2; bộ nhớ 64GB.\"}',NULL,NULL,NULL),(15,NULL,NULL,NULL,'{\"Thông số mẫu\": \"MediaTek Dimensity 7050; RAM 8GB; ROM 128GB; màn hình 12,7 inch 3K.\"}',NULL,NULL,NULL),(16,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Chống ồn chủ động; âm thanh không gian; hộp sạc MagSafe USB-C; kết nối Bluetooth.\"}',NULL,NULL,NULL),(17,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Cảm biến tối đa 8.000 DPI; Bluetooth; cuộn MagSpeed; sạc USB-C.\"}',NULL,NULL,NULL),(18,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Dung lượng 24.000mAh; công suất tối đa 140W; cổng USB-C; màn hình hiển thị.\"}',NULL,NULL,NULL),(19,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Layout 75%; Bluetooth và USB-C; đèn RGB tùy phiên bản; tương thích Windows/macOS.\"}',NULL,NULL,NULL),(20,NULL,NULL,NULL,'{\"Thông số mẫu\": \"HDMI 4K; USB 3.0; USB-C PD; đầu đọc thẻ; vỏ hợp kim.\"}',NULL,NULL,NULL),(21,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Chip S9; màn hình Retina Always-On; theo dõi nhịp tim, giấc ngủ và luyện tập; GPS.\"}',NULL,NULL,NULL),(22,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Super AMOLED; viền xoay vật lý; theo dõi nhịp tim, giấc ngủ và hoạt động.\"}',NULL,NULL,NULL),(23,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Carbon Core Guard; chống sốc; chống nước 200m; hiển thị kim và điện tử.\"}',NULL,NULL,NULL),(24,NULL,NULL,NULL,'{\"Thông số mẫu\": \"AMOLED 1,62 inch; theo dõi nhịp tim, SpO2, giấc ngủ; hơn 150 chế độ thể thao.\"}',NULL,NULL,NULL),(25,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Máy cơ tự động; mặt kính cong; mặt số cổ điển; dây da.\"}',NULL,NULL,NULL),(26,NULL,NULL,NULL,'{\"Thông số mẫu\": \"APS-C 24,2MP; video 4K; Dual Pixel CMOS AF II; ngàm RF.\"}',NULL,NULL,NULL),(27,NULL,NULL,NULL,'{\"Thông số mẫu\": \"APS-C 24,2MP; video 4K; Real-time Eye AF; màn hình lật 180 độ.\"}',NULL,NULL,NULL),(28,NULL,NULL,NULL,'{\"Thông số mẫu\": \"APS-C 26,1MP; ống kính 23mm F2; kính ngắm lai; thiết kế retro.\"}',NULL,NULL,NULL),(29,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Video 5.3K; HyperSmooth 6.0; chống nước 10m khi không dùng vỏ bảo vệ.\"}',NULL,NULL,NULL),(30,NULL,NULL,NULL,'{\"Thông số mẫu\": \"CMOS 1 inch; video 4K/120fps; chống rung cơ học 3 trục; màn hình xoay 2 inch.\"}',NULL,NULL,NULL),(31,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Dung tích 6,2 lít; công nghệ Rapid Air; điều chỉnh nhiệt độ và hẹn giờ.\"}',NULL,NULL,NULL),(32,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Dung tích 1,8 lít; lòng nồi chống dính; tự động giữ ấm.\"}',NULL,NULL,NULL),(33,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Không dây; bộ lọc nhiều lớp; thời gian sử dụng tối đa khoảng 40 phút tùy chế độ.\"}',NULL,NULL,NULL),(34,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Công nghệ Plasmacluster; màng lọc HEPA; phù hợp phòng ngủ/phòng khách tùy model.\"}',NULL,NULL,NULL),(35,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Dung tích 1,7 lít; ruột inox; tự ngắt khi sôi; bảo vệ khi cạn nước.\"}',NULL,NULL,NULL),(36,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Thân giày da; đế cao su; màu trắng; nhiều size tùy tồn kho.\"}',NULL,NULL,NULL),(37,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Cotton pha polyester; form rộng; mũ trùm đầu; nhiều size.\"}',NULL,NULL,NULL),(38,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Denim; form straight fit; kiểu dáng 5 túi; nhiều size.\"}',NULL,NULL,NULL),(39,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Da tổng hợp; nhiều ngăn thẻ; màu đen; thiết kế gọn.\"}',NULL,NULL,NULL),(40,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Chất liệu kaki; màu be; form dài; có thắt lưng.\"}',NULL,NULL,NULL),(41,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Tác giả James Clear; chủ đề thói quen và phát triển bản thân; bìa mềm tùy ấn bản.\"}',NULL,NULL,NULL),(42,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Tác giả Robert C. Martin; chủ đề lập trình và kỹ thuật phần mềm; sách tiếng Anh.\"}',NULL,NULL,NULL),(43,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Tác giả Morgan Housel; chủ đề tài chính cá nhân và đầu tư; bản tiếng Việt.\"}',NULL,NULL,NULL),(44,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Tác giả Dale Carnegie; chủ đề kỹ năng giao tiếp; bản tiếng Việt.\"}',NULL,NULL,NULL),(45,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Tác giả J.K. Rowling; thể loại giả tưởng; sách đã qua sử dụng, tình trạng cần kiểm tra khi đăng.\"}',NULL,NULL,NULL),(46,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Đế TF; thân giày tổng hợp; hỗ trợ di chuyển và tăng tốc; nhiều size.\"}',NULL,NULL,NULL),(47,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Size 5; da tổng hợp; cấu trúc nhiều lớp; dùng trong tập luyện.\"}',NULL,NULL,NULL),(48,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Khung carbon; thiết kế hỗ trợ tấn công; thông số cân nặng và độ căng tùy phiên bản.\"}',NULL,NULL,NULL),(49,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Chất liệu TPE; dày khoảng 6mm; bề mặt chống trượt.\"}',NULL,NULL,NULL),(50,NULL,NULL,NULL,'{\"Thông số mẫu\": \"Tổng trọng lượng bộ 20kg; tay cầm chống trượt; đĩa tạ tháo lắp.\"}',NULL,NULL,NULL);
/*!40000 ALTER TABLE `product_information` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `product_reports`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `product_reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `product_id` bigint NOT NULL,
  `product_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `reason` varchar(450) COLLATE utf8mb4_unicode_ci NOT NULL,
  `reporter_id` bigint NOT NULL,
  `resolution` varchar(450) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `resolved_at` datetime(6) DEFAULT NULL,
  `resolved_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKptwhe8khq21ekgyfd37xiirbe` (`product_id`,`reporter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `product_reports`
--

LOCK TABLES `product_reports` WRITE;
/*!40000 ALTER TABLE `product_reports` DISABLE KEYS */;
/*!40000 ALTER TABLE `product_reports` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `product_variants`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `product_variants` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `label` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `item_id` bigint NOT NULL,
  `product_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_variant_item` (`item_id`),
  UNIQUE KEY `uk_product_variant_label` (`product_id`,`label`),
  CONSTRAINT `FKe01x1aabrf7076reey0yeqt56` FOREIGN KEY (`item_id`) REFERENCES `products` (`id`) ON DELETE CASCADE,
  CONSTRAINT `FKosqitn4s405cynmhb87lkvuau` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `product_variants`
--

LOCK TABLES `product_variants` WRITE;
/*!40000 ALTER TABLE `product_variants` DISABLE KEYS */;
/*!40000 ALTER TABLE `product_variants` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `products`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `products` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `product_condition` enum('FAIR','GOOD','LIKE_NEW','NEW') COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `demo_catalog_key` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `featured` bit(1) NOT NULL,
  `moderation_reason` varchar(450) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `original_price` decimal(15,2) DEFAULT NULL,
  `price` decimal(15,2) NOT NULL,
  `province` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `quantity` int NOT NULL,
  `status` enum('AVAILABLE','EXCHANGING','HIDDEN','PENDING','REJECTED','SOLD') COLLATE utf8mb4_unicode_ci NOT NULL,
  `trade_type` enum('BOTH','EXCHANGE','SALE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `view_count` int NOT NULL,
  `ward` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `category_id` bigint NOT NULL,
  `seller_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKcawgnhki0e9ol37fsfsh2he04` (`demo_catalog_key`),
  KEY `idx_product_status` (`status`),
  KEY `idx_product_province` (`province`),
  KEY `idx_product_price` (`price`),
  KEY `FKog2rp4qthbtt2lfyhfo32lsw9` (`category_id`),
  KEY `FKbgw3lyxhsml3kfqnfr45o0vbj` (`seller_id`),
  CONSTRAINT `FKbgw3lyxhsml3kfqnfr45o0vbj` FOREIGN KEY (`seller_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKog2rp4qthbtt2lfyhfo32lsw9` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=51 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `products`
--

LOCK TABLES `products` WRITE;
/*!40000 ALTER TABLE `products` DISABLE KEYS */;
INSERT INTO `products` VALUES (1,'NEW','2026-12-08 22:22:48.611575','SP001','Điện thoại Apple thiết kế hiện đại, phù hợp chụp ảnh, liên lạc, giải trí và làm việc hằng ngày.',_binary '',NULL,'iPhone 15 128GB',NULL,17490000.00,'TP. Hồ Chí Minh',15,'AVAILABLE','SALE','2026-12-08 22:22:48.611575',0,NULL,1,5),(2,'NEW','2026-12-08 22:22:48.659718','SP002','Điện thoại cao cấp có màn hình lớn, hệ thống camera đa dụng và bút S Pen phục vụ công việc.',_binary '',NULL,'Samsung Galaxy S24 Ultra 256GB',NULL,24990000.00,'TP. Hồ Chí Minh',8,'AVAILABLE','SALE','2026-12-08 22:22:48.659718',0,NULL,1,5),(3,'NEW','2026-12-08 22:22:48.666718','SP003','Điện thoại tầm trung có màn hình tần số quét cao, camera độ phân giải lớn và pin dung lượng tốt.',_binary '',NULL,'Xiaomi Redmi Note 13 Pro 5G',NULL,7290000.00,'TP. Hồ Chí Minh',20,'AVAILABLE','SALE','2026-12-08 22:22:48.666718',0,NULL,1,5),(4,'NEW','2026-12-08 22:22:48.671731','SP004','Điện thoại tập trung vào trải nghiệm chụp chân dung, thiết kế mỏng nhẹ và sạc nhanh.',_binary '',NULL,'OPPO Reno11 5G',NULL,8990000.00,'TP. Hồ Chí Minh',12,'AVAILABLE','SALE','2026-12-08 22:22:48.671731',0,NULL,1,5),(5,'GOOD','2026-12-08 22:22:48.680718','SP005','Máy đã qua sử dụng, ngoại hình đẹp theo mô tả mẫu; phù hợp người cần iPhone với chi phí thấp hơn.',_binary '',NULL,'iPhone 13 128GB',NULL,9490000.00,'TP. Hồ Chí Minh',4,'AVAILABLE','SALE','2026-12-08 22:22:48.680718',0,NULL,1,5),(6,'NEW','2026-12-08 22:22:48.693721','SP006','Laptop mỏng nhẹ phù hợp học tập, văn phòng, lập trình cơ bản và làm việc di động.',_binary '',NULL,'MacBook Air M2 2022',NULL,21990000.00,'TP. Hồ Chí Minh',6,'AVAILABLE','SALE','2026-12-08 22:22:48.693721',0,NULL,2,5),(7,'NEW','2026-12-08 22:22:48.698717','SP007','Laptop phổ thông màn hình lớn, phù hợp học tập, làm việc văn phòng và giải trí.',_binary '',NULL,'ASUS Vivobook 15',NULL,13490000.00,'TP. Hồ Chí Minh',10,'AVAILABLE','SALE','2026-12-08 22:22:48.698717',0,NULL,2,5),(8,'NEW','2026-12-08 22:22:48.702718','SP008','Laptop hiệu năng cao cho lập trình, thiết kế cơ bản và chơi game; có màn hình tần số quét cao.',_binary '',NULL,'Lenovo LOQ Gaming',NULL,22990000.00,'TP. Hồ Chí Minh',7,'AVAILABLE','SALE','2026-12-08 22:22:48.702718',0,NULL,2,5),(9,'NEW','2026-12-08 22:22:48.713717','SP009','Laptop gọn nhẹ phục vụ học tập và công việc văn phòng, dễ mang theo.',_binary '\0',NULL,'Dell Inspiron 14',NULL,15990000.00,'TP. Hồ Chí Minh',9,'AVAILABLE','SALE','2026-12-08 22:22:48.713717',0,NULL,2,5),(10,'GOOD','2026-12-08 22:22:48.718717','SP010','Laptop gaming đã qua sử dụng, mô tả mẫu là ngoại hình đẹp và hoạt động tốt.',_binary '\0',NULL,'Acer Nitro V 15',NULL,19490000.00,'TP. Hồ Chí Minh',3,'AVAILABLE','SALE','2026-12-08 22:22:48.718717',0,NULL,2,5),(11,'NEW','2026-12-08 22:22:48.727485','SP011','Máy tính bảng phù hợp học online, ghi chú, xem phim và sử dụng ứng dụng hằng ngày.',_binary '\0',NULL,'iPad Gen 10 64GB',NULL,9990000.00,'TP. Hồ Chí Minh',10,'AVAILABLE','SALE','2026-12-08 22:22:48.727485',0,NULL,3,5),(12,'NEW','2026-12-08 22:22:48.732420','SP012','Máy tính bảng Android phục vụ học tập, giải trí và ghi chú bằng bút cảm ứng.',_binary '\0',NULL,'Samsung Galaxy Tab S9 FE',NULL,10490000.00,'TP. Hồ Chí Minh',8,'AVAILABLE','SALE','2026-12-08 22:22:48.732420',0,NULL,3,5),(13,'NEW','2026-12-08 22:22:48.737423','SP013','Máy tính bảng màn hình 144Hz, phù hợp xem phim, học tập và chơi game.',_binary '\0',NULL,'Xiaomi Pad 6 128GB',NULL,7990000.00,'TP. Hồ Chí Minh',12,'AVAILABLE','SALE','2026-12-08 22:22:48.737423',0,NULL,3,5),(14,'GOOD','2026-12-08 22:22:48.746419','SP014','Máy tính bảng đã qua sử dụng, phù hợp học tập, thiết kế và làm việc với ứng dụng sáng tạo.',_binary '\0',NULL,'iPad Air 5 64GB',NULL,11490000.00,'TP. Hồ Chí Minh',5,'AVAILABLE','SALE','2026-12-08 22:22:48.746419',0,NULL,3,5),(15,'NEW','2026-12-08 22:22:48.751420','SP015','Máy tính bảng màn hình lớn, phù hợp học online, đọc tài liệu và giải trí.',_binary '\0',NULL,'Lenovo Tab P12',NULL,8490000.00,'TP. Hồ Chí Minh',6,'AVAILABLE','SALE','2026-12-08 22:22:48.751420',0,NULL,3,5),(16,'NEW','2026-12-08 22:22:48.762420','SP016','Tai nghe không dây có chống ồn chủ động, chế độ xuyên âm và hộp sạc tiện lợi.',_binary '\0',NULL,'Apple AirPods Pro 2',NULL,5490000.00,'TP. Hồ Chí Minh',15,'AVAILABLE','SALE','2026-12-08 22:22:48.762420',0,NULL,4,5),(17,'NEW','2026-12-08 22:22:48.767422','SP017','Chuột không dây công thái học, phù hợp làm việc văn phòng và thao tác trên nhiều thiết bị.',_binary '\0',NULL,'Logitech MX Master 3S',NULL,2490000.00,'TP. Hồ Chí Minh',20,'AVAILABLE','SALE','2026-12-08 22:22:48.767422',0,NULL,4,5),(18,'NEW','2026-12-08 22:22:48.777419','SP018','Pin sạc dự phòng dung lượng lớn, hỗ trợ sạc nhanh cho điện thoại, máy tính bảng và thiết bị tương thích.',_binary '\0',NULL,'Anker 737 Power Bank',NULL,2790000.00,'TP. Hồ Chí Minh',10,'AVAILABLE','SALE','2026-12-08 22:22:48.777419',0,NULL,4,5),(19,'NEW','2026-12-08 22:22:48.783418','SP019','Bàn phím cơ layout nhỏ gọn, phù hợp góc làm việc và người thích cảm giác gõ cơ học.',_binary '\0',NULL,'Keychron K2',NULL,1790000.00,'TP. Hồ Chí Minh',12,'AVAILABLE','SALE','2026-12-08 22:22:48.783418',0,NULL,4,5),(20,'NEW','2026-12-08 22:22:48.788426','SP020','Hub chuyển đổi mở rộng cổng kết nối cho laptop và máy tính bảng tương thích.',_binary '\0',NULL,'Baseus Hub 8-in-1',NULL,890000.00,'TP. Hồ Chí Minh',25,'AVAILABLE','SALE','2026-12-08 22:22:48.788426',0,NULL,4,5),(21,'NEW','2026-12-08 22:22:48.797423','SP021','Đồng hồ thông minh hỗ trợ theo dõi hoạt động, sức khỏe và thông báo từ điện thoại.',_binary '\0',NULL,'Apple Watch Series 9 45mm',NULL,8990000.00,'TP. Hồ Chí Minh',7,'AVAILABLE','SALE','2026-12-08 22:22:48.797423',0,NULL,5,5),(22,'NEW','2026-12-08 22:22:48.802422','SP022','Đồng hồ thông minh có thiết kế cổ điển, viền xoay và các tính năng theo dõi sức khỏe.',_binary '\0',NULL,'Samsung Galaxy Watch 6 Classic',NULL,6490000.00,'TP. Hồ Chí Minh',8,'AVAILABLE','SALE','2026-12-08 22:22:48.802422',0,NULL,5,5),(23,'NEW','2026-12-08 22:22:48.812437','SP023','Đồng hồ phong cách thể thao, thiết kế bền bỉ, phù hợp sử dụng hằng ngày.',_binary '\0',NULL,'Casio G-Shock GA-2100',NULL,2890000.00,'TP. Hồ Chí Minh',14,'AVAILABLE','SALE','2026-12-08 22:22:48.812437',0,NULL,5,5),(24,'NEW','2026-12-08 22:22:48.816422','SP024','Vòng đeo thông minh theo dõi vận động và các chỉ số sức khỏe cơ bản.',_binary '\0',NULL,'Xiaomi Smart Band 8',NULL,890000.00,'TP. Hồ Chí Minh',30,'AVAILABLE','SALE','2026-12-08 22:22:48.816422',0,NULL,5,5),(25,'GOOD','2026-12-08 22:22:48.821423','SP025','Đồng hồ cơ phong cách cổ điển, phù hợp trang phục công sở và lịch sự.',_binary '\0',NULL,'Orient Bambino Automatic',NULL,5290000.00,'TP. Hồ Chí Minh',3,'AVAILABLE','SALE','2026-12-08 22:22:48.821423',0,NULL,5,5),(26,'NEW','2026-12-08 22:22:48.831419','SP026','Máy ảnh mirrorless phù hợp người mới làm nội dung, chụp ảnh đời thường và quay video.',_binary '\0',NULL,'Canon EOS R50',NULL,18990000.00,'TP. Hồ Chí Minh',5,'AVAILABLE','SALE','2026-12-08 22:22:48.831419',0,NULL,6,5),(27,'NEW','2026-12-08 22:22:48.834421','SP027','Máy ảnh mirrorless nhỏ gọn, có khả năng lấy nét nhanh và quay video 4K.',_binary '\0',NULL,'Sony Alpha A6400',NULL,17490000.00,'TP. Hồ Chí Minh',4,'AVAILABLE','SALE','2026-12-08 22:22:48.834421',0,NULL,6,5),(28,'GOOD','2026-12-08 22:22:48.843421','SP028','Máy ảnh compact cao cấp với ống kính cố định, phù hợp chụp đường phố và du lịch.',_binary '\0',NULL,'Fujifilm X100V',NULL,28990000.00,'TP. Hồ Chí Minh',2,'AVAILABLE','SALE','2026-12-08 22:22:48.843421',0,NULL,6,5),(29,'NEW','2026-12-08 22:22:48.847420','SP029','Camera hành động dành cho du lịch, thể thao và ghi hình ngoài trời.',_binary '\0',NULL,'GoPro HERO12 Black',NULL,8990000.00,'TP. Hồ Chí Minh',9,'AVAILABLE','SALE','2026-12-08 22:22:48.847420',0,NULL,6,5),(30,'NEW','2026-12-08 22:22:48.851437','SP030','Camera cầm tay có gimbal cơ học, phù hợp quay vlog và video di chuyển.',_binary '\0',NULL,'DJI Osmo Pocket 3',NULL,13490000.00,'TP. Hồ Chí Minh',6,'AVAILABLE','SALE','2026-12-08 22:22:48.851437',0,NULL,6,5),(31,'NEW','2026-12-08 22:22:48.859437','SP031','Nồi chiên không dầu phục vụ chế biến món ăn tại nhà, giảm nhu cầu sử dụng dầu chiên.',_binary '\0',NULL,'Nồi chiên không dầu Philips',NULL,3290000.00,'TP. Hồ Chí Minh',10,'AVAILABLE','SALE','2026-12-08 22:22:48.859437',0,NULL,7,5),(32,'NEW','2026-12-08 22:22:48.863420','SP032','Nồi cơm điện dung tích gia đình, có chức năng nấu và giữ ấm tự động.',_binary '\0',NULL,'Nồi cơm điện Panasonic 1.8L',NULL,1590000.00,'TP. Hồ Chí Minh',15,'AVAILABLE','SALE','2026-12-08 22:22:48.863420',0,NULL,7,5),(33,'NEW','2026-12-08 22:22:48.867420','SP033','Máy hút bụi không dây thiết kế linh hoạt, hỗ trợ vệ sinh sàn và các khu vực trong nhà.',_binary '\0',NULL,'Máy hút bụi Dyson V8',NULL,7990000.00,'TP. Hồ Chí Minh',5,'AVAILABLE','SALE','2026-12-08 22:22:48.867420',0,NULL,7,5),(34,'NEW','2026-12-08 22:22:48.877423','SP034','Máy lọc không khí hỗ trợ lọc bụi trong không gian sinh hoạt gia đình.',_binary '\0',NULL,'Máy lọc không khí Sharp',NULL,4290000.00,'TP. Hồ Chí Minh',8,'AVAILABLE','SALE','2026-12-08 22:22:48.877423',0,NULL,7,5),(35,'NEW','2026-12-08 22:22:48.882421','SP035','Ấm đun nước dung tích lớn, có chức năng tự ngắt khi nước sôi.',_binary '\0',NULL,'Ấm siêu tốc LocknLock',NULL,690000.00,'TP. Hồ Chí Minh',20,'AVAILABLE','SALE','2026-12-08 22:22:48.882421',0,NULL,7,5),(36,'NEW','2026-12-08 22:22:48.892432','SP036','Giày sneaker kiểu dáng cổ điển, dễ phối đồ khi đi học, đi làm và đi chơi.',_binary '\0',NULL,'Giày Nike Air Force 1',NULL,2790000.00,'TP. Hồ Chí Minh',12,'AVAILABLE','SALE','2026-12-08 22:22:48.892432',0,NULL,8,5),(37,'NEW','2026-12-08 22:22:48.897419','SP037','Áo hoodie phong cách thể thao, phù hợp mặc thường ngày và thời tiết mát.',_binary '\0',NULL,'Áo hoodie Adidas Originals',NULL,1290000.00,'TP. Hồ Chí Minh',18,'AVAILABLE','SALE','2026-12-08 22:22:48.897419',0,NULL,8,5),(38,'NEW','2026-12-08 22:22:48.902421','SP038','Quần jean dáng straight fit cổ điển, dễ phối với áo thun và áo sơ mi.',_binary '\0',NULL,'Quần jean Levi\'s 501',NULL,1690000.00,'TP. Hồ Chí Minh',10,'AVAILABLE','SALE','2026-12-08 22:22:48.902421',0,NULL,8,5),(39,'NEW','2026-12-08 22:22:48.911420','SP039','Ví nhỏ gọn có nhiều ngăn, phù hợp đựng tiền mặt và thẻ cá nhân.',_binary '\0',NULL,'Ví da nam tối giản',NULL,490000.00,'TP. Hồ Chí Minh',25,'AVAILABLE','SALE','2026-12-08 22:22:48.911420',0,NULL,8,5),(40,'NEW','2026-12-08 22:22:48.915450','SP040','Áo khoác dáng dài phong cách thanh lịch, phù hợp phối đồ công sở và dạo phố.',_binary '\0',NULL,'Áo khoác trench coat nữ',NULL,1490000.00,'TP. Hồ Chí Minh',8,'AVAILABLE','SALE','2026-12-08 22:22:48.915450',0,NULL,8,5),(41,'NEW','2026-12-08 22:22:48.919420','SP041','Sách phát triển bản thân về cách hình thành thói quen tốt và cải thiện từng bước nhỏ.',_binary '\0',NULL,'Atomic Habits – James Clear',NULL,129000.00,'TP. Hồ Chí Minh',30,'AVAILABLE','SALE','2026-12-08 22:22:48.919420',0,NULL,9,5),(42,'NEW','2026-12-08 22:22:48.930420','SP042','Sách chuyên ngành phần mềm về cách viết mã nguồn dễ đọc, dễ bảo trì và có cấu trúc tốt.',_binary '\0',NULL,'Clean Code – Robert C. Martin',NULL,285000.00,'TP. Hồ Chí Minh',15,'AVAILABLE','SALE','2026-12-08 22:22:48.930420',0,NULL,9,5),(43,'NEW','2026-12-08 22:22:48.935419','SP043','Sách bàn về hành vi, tư duy và quyết định tài chính cá nhân.',_binary '\0',NULL,'Tâm Lý Học Về Tiền – Morgan Housel',NULL,119000.00,'TP. Hồ Chí Minh',22,'AVAILABLE','SALE','2026-12-08 22:22:48.935419',0,NULL,9,5),(44,'NEW','2026-12-08 22:22:48.943420','SP044','Sách về giao tiếp, ứng xử và xây dựng mối quan hệ trong cuộc sống.',_binary '\0',NULL,'Đắc Nhân Tâm – Dale Carnegie',NULL,86000.00,'TP. Hồ Chí Minh',35,'AVAILABLE','SALE','2026-12-08 22:22:48.943420',0,NULL,9,5),(45,'GOOD','2026-12-08 22:22:48.948421','SP045','Tiểu thuyết giả tưởng kể về hành trình khám phá thế giới phép thuật của Harry Potter.',_binary '\0',NULL,'Harry Potter và Hòn Đá Phù Thủy',NULL,145000.00,'TP. Hồ Chí Minh',6,'AVAILABLE','SALE','2026-12-08 22:22:48.948421',0,NULL,9,5),(46,'NEW','2026-12-08 22:22:48.951422','SP046','Giày đá bóng thiết kế ôm chân, phù hợp luyện tập và thi đấu trên sân cỏ nhân tạo.',_binary '\0',NULL,'Giày đá bóng Nike Mercurial',NULL,2490000.00,'TP. Hồ Chí Minh',10,'AVAILABLE','SALE','2026-12-08 22:22:48.951422',0,NULL,10,5),(47,'NEW','2026-12-08 22:22:48.960435','SP047','Bóng chuyền size tiêu chuẩn phục vụ luyện tập và thi đấu phong trào.',_binary '\0',NULL,'Bóng chuyền Mikasa',NULL,890000.00,'TP. Hồ Chí Minh',15,'AVAILABLE','SALE','2026-12-08 22:22:48.960435',0,NULL,10,5),(48,'NEW','2026-12-08 22:22:48.966183','SP048','Vợt cầu lông thiên công, phù hợp người chơi phong trào có kỹ thuật trung cấp.',_binary '\0',NULL,'Vợt cầu lông Yonex Astrox',NULL,2190000.00,'TP. Hồ Chí Minh',7,'AVAILABLE','SALE','2026-12-08 22:22:48.966183',0,NULL,10,5),(49,'NEW','2026-12-08 22:22:48.971044','SP049','Thảm tập hỗ trợ yoga, giãn cơ và bài tập thể dục tại nhà.',_binary '\0',NULL,'Thảm tập Yoga Adidas',NULL,790000.00,'TP. Hồ Chí Minh',18,'AVAILABLE','SALE','2026-12-08 22:22:48.971044',0,NULL,10,5),(50,'NEW','2026-12-08 22:22:48.979175','SP050','Bộ tạ điều chỉnh trọng lượng, phù hợp tập luyện cơ tay, vai và ngực tại nhà.',_binary '\0',NULL,'Bộ tạ tay điều chỉnh 20kg',NULL,1590000.00,'TP. Hồ Chí Minh',9,'AVAILABLE','SALE','2026-12-08 22:22:48.979175',0,NULL,10,5);
/*!40000 ALTER TABLE `products` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_requests`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `amount` decimal(15,2) NOT NULL,
  `approved_at` datetime(6) DEFAULT NULL,
  `code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `note` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `paid_at` datetime(6) DEFAULT NULL,
  `reason` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('APPROVED','NONE','PAID','PENDING','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `approved_by` bigint DEFAULT NULL,
  `customer_id` bigint NOT NULL,
  `order_id` bigint NOT NULL,
  `requested_by` bigint NOT NULL,
  `return_request_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKecppp4tv02sw110pu5oajgjs1` (`code`),
  KEY `idx_refund_order` (`order_id`),
  KEY `idx_refund_status` (`status`),
  KEY `FKtbd0hil9deg0nwj8ifoatsyab` (`approved_by`),
  KEY `FKjwngad3fycxpdn3ma9287u7ot` (`customer_id`),
  KEY `FKvqqjrp6lluxf3vku9rpkj3qk` (`requested_by`),
  KEY `FKbet3x9vlhobxb4b16h9wm066w` (`return_request_id`),
  CONSTRAINT `FK452xm7hwgngbanwkdgs3601b1` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `FKbet3x9vlhobxb4b16h9wm066w` FOREIGN KEY (`return_request_id`) REFERENCES `return_requests` (`id`),
  CONSTRAINT `FKjwngad3fycxpdn3ma9287u7ot` FOREIGN KEY (`customer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKtbd0hil9deg0nwj8ifoatsyab` FOREIGN KEY (`approved_by`) REFERENCES `users` (`id`),
  CONSTRAINT `FKvqqjrp6lluxf3vku9rpkj3qk` FOREIGN KEY (`requested_by`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_requests`
--

LOCK TABLES `refund_requests` WRITE;
/*!40000 ALTER TABLE `refund_requests` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `return_requests`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `return_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `decided_at` datetime(6) DEFAULT NULL,
  `decision_note` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `evidence_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `quantity` int NOT NULL,
  `reason` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `refund_amount` decimal(15,2) DEFAULT NULL,
  `refund_status` enum('APPROVED','NONE','PAID','PENDING','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('APPROVED','CANCELLED','COMPLETED','PENDING','RECEIVED','REJECTED','RETURNING') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `customer_id` bigint NOT NULL,
  `decided_by` bigint DEFAULT NULL,
  `order_id` bigint NOT NULL,
  `order_detail_id` bigint DEFAULT NULL,
  `seller_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK2bkmdtgq1vioet0rvocs5tfse` (`code`),
  KEY `idx_return_order` (`order_id`),
  KEY `idx_return_status` (`status`),
  KEY `FKj8p930ntqh3nxl7jtc1xoxwy9` (`customer_id`),
  KEY `FKobdfpbacwqkh0yfhi8nplp205` (`decided_by`),
  KEY `FKchd0thli7nmuccsg3kjj6ec4x` (`order_detail_id`),
  KEY `FK2qsp1rpmxbb3hpr6t3i2sdvdk` (`seller_id`),
  CONSTRAINT `FK2qsp1rpmxbb3hpr6t3i2sdvdk` FOREIGN KEY (`seller_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKbski88d6kewx0cbj5pk7nes01` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `FKchd0thli7nmuccsg3kjj6ec4x` FOREIGN KEY (`order_detail_id`) REFERENCES `order_details` (`id`),
  CONSTRAINT `FKj8p930ntqh3nxl7jtc1xoxwy9` FOREIGN KEY (`customer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKobdfpbacwqkh0yfhi8nplp205` FOREIGN KEY (`decided_by`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `return_requests`
--

LOCK TABLES `return_requests` WRITE;
/*!40000 ALTER TABLE `return_requests` DISABLE KEYS */;
/*!40000 ALTER TABLE `return_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reviews`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reviews` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `comment` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `rating` int NOT NULL,
  `order_id` bigint DEFAULT NULL,
  `product_id` bigint DEFAULT NULL,
  `reviewer_id` bigint NOT NULL,
  `seller_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_review_seller` (`seller_id`),
  KEY `FKqwgq1lxgahsxdspnwqfac6sv6` (`order_id`),
  KEY `FKpl51cejpw4gy5swfar8br9ngi` (`product_id`),
  KEY `FKd1isgfajhtdl8mgg29up6mofi` (`reviewer_id`),
  CONSTRAINT `FKd1isgfajhtdl8mgg29up6mofi` FOREIGN KEY (`reviewer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKouykkgwv4jl9590w2neamcktb` FOREIGN KEY (`seller_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKpl51cejpw4gy5swfar8br9ngi` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `FKqwgq1lxgahsxdspnwqfac6sv6` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reviews`
--

LOCK TABLES `reviews` WRITE;
/*!40000 ALTER TABLE `reviews` DISABLE KEYS */;
/*!40000 ALTER TABLE `reviews` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `roles`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `name` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKofx66keruapi6vyqpv6f2or37` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `roles`
--

LOCK TABLES `roles` WRITE;
/*!40000 ALTER TABLE `roles` DISABLE KEYS */;
INSERT INTO `roles` VALUES (1,'Quản trị viên hệ thống','ADMIN'),(2,'Khách hàng mua và bán','CUSTOMER'),(3,'Nhân viên chăm sóc khách hàng','CUSTOMER_SERVICE');
/*!40000 ALTER TABLE `roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `seller_application_histories`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `seller_application_histories` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `action` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `note` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('APPROVED','PENDING','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `actor_id` bigint DEFAULT NULL,
  `application_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_seller_app_hist_app` (`application_id`),
  KEY `FK3wnw3rian356c7ird75nglwfb` (`actor_id`),
  CONSTRAINT `FK3wnw3rian356c7ird75nglwfb` FOREIGN KEY (`actor_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FK83wc0oi1kg815383ooqh3n24t` FOREIGN KEY (`application_id`) REFERENCES `seller_applications` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `seller_application_histories`
--

LOCK TABLES `seller_application_histories` WRITE;
/*!40000 ALTER TABLE `seller_application_histories` DISABLE KEYS */;
/*!40000 ALTER TABLE `seller_application_histories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `seller_application_products`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `seller_application_products` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `description` varchar(1500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `image_url` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `price` decimal(15,0) NOT NULL,
  `quantity` int NOT NULL,
  `sort_order` int NOT NULL,
  `application_id` bigint NOT NULL,
  `category_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_seller_app_prod_app` (`application_id`),
  KEY `FK1tqh3rjfwq8eirpg33b3ch5kg` (`category_id`),
  CONSTRAINT `FK1tqh3rjfwq8eirpg33b3ch5kg` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`),
  CONSTRAINT `FKfu2x1gjl0g3xpeikxyyw62n4j` FOREIGN KEY (`application_id`) REFERENCES `seller_applications` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `seller_application_products`
--

LOCK TABLES `seller_application_products` WRITE;
/*!40000 ALTER TABLE `seller_application_products` DISABLE KEYS */;
/*!40000 ALTER TABLE `seller_application_products` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `seller_applications`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `seller_applications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `business_address` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `last_submitted_at` datetime(6) NOT NULL,
  `rejection_reason` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reviewed_at` datetime(6) DEFAULT NULL,
  `seller_address` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `seller_email` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `seller_full_name` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `seller_phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('APPROVED','PENDING','REJECTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `store_description` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `store_name` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `submitted_count` int NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint DEFAULT NULL,
  `reviewed_by` bigint DEFAULT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_seller_app_user` (`user_id`),
  KEY `idx_seller_app_status` (`status`),
  KEY `idx_seller_app_submitted` (`last_submitted_at`),
  KEY `FK18f247gqrpn0yljsrqmpltjpa` (`reviewed_by`),
  CONSTRAINT `FK18f247gqrpn0yljsrqmpltjpa` FOREIGN KEY (`reviewed_by`) REFERENCES `users` (`id`),
  CONSTRAINT `FK69gdam04mx3lfr82sok9cb4ba` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `seller_applications`
--

LOCK TABLES `seller_applications` WRITE;
/*!40000 ALTER TABLE `seller_applications` DISABLE KEYS */;
/*!40000 ALTER TABLE `seller_applications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `support_tickets`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `support_tickets` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `closed_at` datetime(6) DEFAULT NULL,
  `code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `due_at` datetime(6) DEFAULT NULL,
  `priority` enum('HIGH','LOW','NORMAL','URGENT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `resolved_at` datetime(6) DEFAULT NULL,
  `satisfaction_comment` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `satisfaction_rating` int DEFAULT NULL,
  `status` enum('ASSIGNED','CLOSED','ESCALATED','IN_PROGRESS','NEW','RESOLVED','WAITING_CUSTOMER','WAITING_SELLER') COLLATE utf8mb4_unicode_ci NOT NULL,
  `subject` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `assigned_to` bigint DEFAULT NULL,
  `category_id` bigint NOT NULL,
  `customer_id` bigint NOT NULL,
  `order_id` bigint DEFAULT NULL,
  `product_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKgje7e44b8p2kc7w8nqeldvmmj` (`code`),
  KEY `idx_ticket_customer` (`customer_id`),
  KEY `idx_ticket_status` (`status`),
  KEY `idx_ticket_assigned` (`assigned_to`),
  KEY `FKt9hih4k16u1p01fkpk3atsqvb` (`category_id`),
  KEY `FK2pfke41vk09im3nw335v84m06` (`order_id`),
  KEY `FKjlvt9bch3uh6rlp0xrcqssprh` (`product_id`),
  CONSTRAINT `FK1tmbsselat6ceyejefrvdeis9` FOREIGN KEY (`customer_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FK2pfke41vk09im3nw335v84m06` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `FK8dtobc1tqyif0xuv09uty3eht` FOREIGN KEY (`assigned_to`) REFERENCES `users` (`id`),
  CONSTRAINT `FKjlvt9bch3uh6rlp0xrcqssprh` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `FKt9hih4k16u1p01fkpk3atsqvb` FOREIGN KEY (`category_id`) REFERENCES `ticket_categories` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `support_tickets`
--

LOCK TABLES `support_tickets` WRITE;
/*!40000 ALTER TABLE `support_tickets` DISABLE KEYS */;
/*!40000 ALTER TABLE `support_tickets` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `system_states`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `system_states` (
  `state_key` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `state_value` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`state_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `system_states`
--

LOCK TABLES `system_states` WRITE;
/*!40000 ALTER TABLE `system_states` DISABLE KEYS */;
INSERT INTO `system_states` VALUES ('FIRST_ADMIN_ASSIGNED','false','2026-12-08 22:22:45.896269');
/*!40000 ALTER TABLE `system_states` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ticket_assignments`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ticket_assignments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `note` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `assigned_by` bigint NOT NULL,
  `assigned_to` bigint NOT NULL,
  `ticket_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_tassign_ticket` (`ticket_id`),
  KEY `FKhoia3fxsbvwhckhxuj3tytc18` (`assigned_by`),
  KEY `FK50r3w4kuqyfsvbjvxmqcc5j03` (`assigned_to`),
  CONSTRAINT `FK50r3w4kuqyfsvbjvxmqcc5j03` FOREIGN KEY (`assigned_to`) REFERENCES `users` (`id`),
  CONSTRAINT `FKhoia3fxsbvwhckhxuj3tytc18` FOREIGN KEY (`assigned_by`) REFERENCES `users` (`id`),
  CONSTRAINT `FKm3y7dga0ixe2jxq66ovt3ojsa` FOREIGN KEY (`ticket_id`) REFERENCES `support_tickets` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ticket_assignments`
--

LOCK TABLES `ticket_assignments` WRITE;
/*!40000 ALTER TABLE `ticket_assignments` DISABLE KEYS */;
/*!40000 ALTER TABLE `ticket_assignments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ticket_attachments`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ticket_attachments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content_type` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `file_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `file_url` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `message_id` bigint DEFAULT NULL,
  `ticket_id` bigint NOT NULL,
  `uploaded_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_tatt_ticket` (`ticket_id`),
  KEY `FKteqtwhnv6kkbkgubkq20ivw4d` (`message_id`),
  KEY `FK3bvc6hcwg85wf2r857yq5l0sw` (`uploaded_by`),
  CONSTRAINT `FK3bvc6hcwg85wf2r857yq5l0sw` FOREIGN KEY (`uploaded_by`) REFERENCES `users` (`id`),
  CONSTRAINT `FKmrfvvnwsoboiut9d1luuwy9b9` FOREIGN KEY (`ticket_id`) REFERENCES `support_tickets` (`id`),
  CONSTRAINT `FKteqtwhnv6kkbkgubkq20ivw4d` FOREIGN KEY (`message_id`) REFERENCES `ticket_messages` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ticket_attachments`
--

LOCK TABLES `ticket_attachments` WRITE;
/*!40000 ALTER TABLE `ticket_attachments` DISABLE KEYS */;
/*!40000 ALTER TABLE `ticket_attachments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ticket_categories`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ticket_categories` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `code` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `name` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `sort_order` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKnh2cw2hwiwp85gwdu974b3afg` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ticket_categories`
--

LOCK TABLES `ticket_categories` WRITE;
/*!40000 ALTER TABLE `ticket_categories` DISABLE KEYS */;
INSERT INTO `ticket_categories` VALUES (1,_binary '','PRODUCT_ADVICE','Hỏi thông tin, so sánh, chọn sản phẩm phù hợp','Tư vấn sản phẩm',1),(2,_binary '','ORDER_ISSUE','Kiểm tra tình trạng, thay đổi thông tin đơn','Hỏi về đơn hàng',2),(3,_binary '','NOT_DELIVERED','Đơn báo đã giao nhưng khách chưa nhận','Không nhận được hàng',3),(4,_binary '','DEFECTIVE_PRODUCT','Hàng hỏng, sai mẫu, thiếu phụ kiện','Sản phẩm bị lỗi',4),(5,_binary '','PAYMENT_FAILED','Giao dịch lỗi, trừ tiền nhưng chưa ghi nhận','Thanh toán thất bại',5),(6,_binary '','RETURN_REQUEST','Yêu cầu đổi hoặc trả lại hàng','Đổi trả sản phẩm',6),(7,_binary '','REFUND_REQUEST','Đề nghị hoàn lại tiền đã thanh toán','Hoàn tiền',7),(8,_binary '','SELLER_COMPLAINT','Thái độ, hàng giả, không giao hàng','Khiếu nại người bán',8),(9,_binary '','ACCOUNT_ISSUE','Đăng nhập, đổi mật khẩu, khoá tài khoản','Vấn đề tài khoản',9),(10,_binary '','SERVICE_FEEDBACK','Góp ý chất lượng website và dịch vụ','Góp ý dịch vụ',10);
/*!40000 ALTER TABLE `ticket_categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ticket_history`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ticket_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `action` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `from_value` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `note` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `to_value` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `actor_id` bigint DEFAULT NULL,
  `ticket_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_thist_ticket` (`ticket_id`),
  KEY `FKp5d123h7r82b8mm66eocib2xy` (`actor_id`),
  CONSTRAINT `FK18rmmn0n720m3tx6n1xo0qnpg` FOREIGN KEY (`ticket_id`) REFERENCES `support_tickets` (`id`),
  CONSTRAINT `FKp5d123h7r82b8mm66eocib2xy` FOREIGN KEY (`actor_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ticket_history`
--

LOCK TABLES `ticket_history` WRITE;
/*!40000 ALTER TABLE `ticket_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `ticket_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ticket_messages`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ticket_messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `internal_note` bit(1) NOT NULL,
  `sender_id` bigint NOT NULL,
  `ticket_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_tmsg_ticket` (`ticket_id`),
  KEY `FK3cdue8h4un44cfo9q4tq4mt4n` (`sender_id`),
  CONSTRAINT `FK3cdue8h4un44cfo9q4tq4mt4n` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKf95vo0g1fx8hddsno1j8jtd4o` FOREIGN KEY (`ticket_id`) REFERENCES `support_tickets` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ticket_messages`
--

LOCK TABLES `ticket_messages` WRITE;
/*!40000 ALTER TABLE `ticket_messages` DISABLE KEYS */;
/*!40000 ALTER TABLE `ticket_messages` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `account_status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'APPROVED',
  `avatar` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `bio` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `business_address` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `enabled` bit(1) NOT NULL,
  `full_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_reset_expires` datetime(6) DEFAULT NULL,
  `password_reset_hash` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `province` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `rejection_reason` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reviewed_at` datetime(6) DEFAULT NULL,
  `reviewed_by` bigint DEFAULT NULL,
  `selling_approved` tinyint(1) NOT NULL DEFAULT '0',
  `store_name` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK6dotkott2kjsp8vw4d0m25fb7` (`email`),
  UNIQUE KEY `UKdu5v5sr43g5bfnji4vb8hg5s3` (`phone`),
  KEY `FKp56c1712k691lhsyewcssf40f` (`role_id`),
  CONSTRAINT `FKp56c1712k691lhsyewcssf40f` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'APPROVED',NULL,NULL,NULL,'2026-12-08 22:22:48.308484','admin@example.com',_binary '','Quản trị viên','$2a$10$qHyN2W0FAHkW3f5iKjQZW.4bxNoGOXe9A/DDe8bLzsBsgUmoI/FG.',NULL,NULL,'0900000001',NULL,NULL,NULL,NULL,0,NULL,'2026-12-08 22:22:48.308484',1),(2,'APPROVED',NULL,NULL,NULL,'2026-12-08 22:22:48.386684','customer1@example.com',_binary '','Khách hàng Một','$2a$10$cEww2KYQaWNjDnrWopFvputODNk5aZ9TDRC8jfgB/Tnuw7PtxSZhC',NULL,NULL,'0900000002',NULL,NULL,NULL,NULL,0,NULL,'2026-12-08 22:22:48.386684',2),(3,'APPROVED',NULL,NULL,NULL,'2026-12-08 22:22:48.457419','customer2@example.com',_binary '','Khách hàng Hai','$2a$10$B123HkCCCnf/r4/XNCCqDeOqrbIHKXKzMgdDfFAcj9xZ4dqpdH/BW',NULL,NULL,'0900000003',NULL,NULL,NULL,NULL,0,NULL,'2026-12-08 22:22:48.457419',2),(4,'APPROVED',NULL,NULL,NULL,'2026-12-08 22:22:48.524645','support@example.com',_binary '','Nhân viên CSKH','$2a$10$f9KVAtkfVuEZkXuDJfJz8eta7syTqDt6AD3gXxlaABeOkZbSdfNnG',NULL,NULL,'0900000004',NULL,NULL,NULL,NULL,0,NULL,'2026-12-08 22:22:48.524645',3),(5,'APPROVED',NULL,'Gian hàng minh họa phục vụ trình diễn các chức năng của VietMarket.',NULL,'2026-12-08 22:22:48.600613','seller.demo@example.com',_binary '','VietMarket Demo Store','$2a$10$vmlMWMDB74AsIfTAPbp0oePSAJD8Miktby9zCZBH0syTQGbTV0bwG',NULL,NULL,'0900000010','TP. Hồ Chí Minh',NULL,NULL,NULL,1,'VietMarket Official Store','2026-12-08 22:22:48.600613',2);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'vietmarket_java_sample'
--

--
-- Dumping routines for database 'vietmarket_java_sample'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-08 22:36:57
