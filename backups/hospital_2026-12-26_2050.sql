-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
--
-- Host: localhost    Database: hospital_db
-- ------------------------------------------------------
-- Server version	8.0.46-0ubuntu0.24.04.5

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
-- Table structure for table `admissions`
--

DROP TABLE IF EXISTS `admissions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admissions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `patient_id` bigint NOT NULL,
  `bed_id` bigint NOT NULL,
  `nurse_id` bigint DEFAULT NULL COMMENT 'پرستار مسئول (انتخاب هنگام بستری)',
  `admission_date` datetime(6) NOT NULL,
  `discharge_date` datetime(6) DEFAULT NULL,
  `admission_reason` varchar(500) NOT NULL,
  `status` enum('ADMITTED','DISCHARGED') NOT NULL,
  `active_bed_id` bigint GENERATED ALWAYS AS ((case when (`status` = _utf8mb4'ADMITTED') then `bed_id` else NULL end)) STORED,
  `active_patient_id` bigint GENERATED ALWAYS AS ((case when (`status` = _utf8mb4'ADMITTED') then `patient_id` else NULL end)) STORED,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_admissions_active_bed` (`active_bed_id`),
  UNIQUE KEY `uq_admissions_active_patient` (`active_patient_id`),
  KEY `fk_admissions_patient` (`patient_id`),
  KEY `fk_admissions_bed` (`bed_id`),
  KEY `idx_admissions_status` (`status`),
  KEY `idx_admissions_admission_date` (`admission_date`),
  KEY `idx_admissions_discharge_date` (`discharge_date`),
  KEY `idx_admissions_nurse` (`nurse_id`,`status`),
  CONSTRAINT `fk_admissions_bed` FOREIGN KEY (`bed_id`) REFERENCES `beds` (`id`),
  CONSTRAINT `fk_admissions_nurse` FOREIGN KEY (`nurse_id`) REFERENCES `nurses` (`id`),
  CONSTRAINT `fk_admissions_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`),
  CONSTRAINT `chk_admissions_dates` CHECK (((`discharge_date` is null) or (`discharge_date` > `admission_date`))),
  CONSTRAINT `chk_admissions_status` CHECK ((((`status` = _utf8mb4'ADMITTED') and (`discharge_date` is null)) or ((`status` = _utf8mb4'DISCHARGED') and (`discharge_date` is not null))))
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admissions`
--

LOCK TABLES `admissions` WRITE;
/*!40000 ALTER TABLE `admissions` DISABLE KEYS */;
INSERT INTO `admissions` (`id`, `patient_id`, `bed_id`, `nurse_id`, `admission_date`, `discharge_date`, `admission_reason`, `status`) VALUES (5,6,4,NULL,'2026-12-09 17:24:13.273221','2026-12-18 18:36:28.318314','گیر کردن فلاکس در مقعد','DISCHARGED'),(6,7,8,NULL,'2026-12-10 15:35:56.496473','2026-12-18 18:39:48.786493','مسمومیت','DISCHARGED'),(7,11,8,NULL,'2026-12-18 22:10:49.601807','2026-12-18 22:13:58.266172','IDK','DISCHARGED'),(8,12,8,NULL,'2026-12-18 23:21:26.693447','2026-12-18 23:45:15.865508','مریضه','DISCHARGED'),(9,13,4,NULL,'2026-12-19 15:05:06.749654',NULL,'مریض شده','ADMITTED'),(10,14,8,1,'2026-12-19 16:15:13.809157',NULL,'گ','ADMITTED');
/*!40000 ALTER TABLE `admissions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `appointments`
--

DROP TABLE IF EXISTS `appointments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `appointments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `patient_id` bigint NOT NULL,
  `doctor_id` bigint NOT NULL,
  `appointment_date_time` datetime(6) NOT NULL,
  `end_date_time` datetime(6) DEFAULT NULL,
  `status` enum('PENDING','CONFIRMED','COMPLETED','CANCELLED','NO_SHOW') NOT NULL,
  `reason` varchar(500) NOT NULL,
  `cancellation_reason` varchar(500) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `active_slot` tinyint GENERATED ALWAYS AS ((case when (`status` in (_utf8mb4'PENDING',_utf8mb4'CONFIRMED')) then 1 else NULL end)) STORED,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_appointments_doctor_slot` (`doctor_id`,`appointment_date_time`,`active_slot`),
  UNIQUE KEY `uq_appointments_patient_slot` (`patient_id`,`appointment_date_time`,`active_slot`),
  KEY `idx_appointments_doctor_time` (`doctor_id`,`appointment_date_time`),
  KEY `idx_appointments_status_time` (`status`,`appointment_date_time`),
  CONSTRAINT `fk_appointments_doctor` FOREIGN KEY (`doctor_id`) REFERENCES `doctors` (`id`),
  CONSTRAINT `fk_appointments_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`),
  CONSTRAINT `chk_appointments_end` CHECK (((`end_date_time` is null) or (`end_date_time` > `appointment_date_time`)))
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `appointments`
--

LOCK TABLES `appointments` WRITE;
/*!40000 ALTER TABLE `appointments` DISABLE KEYS */;
INSERT INTO `appointments` (`id`, `patient_id`, `doctor_id`, `appointment_date_time`, `end_date_time`, `status`, `reason`, `cancellation_reason`, `created_at`) VALUES (11,6,9,'2026-12-16 15:35:00.000000',NULL,'PENDING','بیمار خودش میدونه',NULL,'2026-12-09 17:37:17.631437'),(12,6,9,'2026-12-10 15:31:00.000000',NULL,'NO_SHOW','نیمیدونممم',NULL,'2026-12-09 18:31:38.400617'),(13,6,10,'2026-12-13 14:56:00.000000',NULL,'NO_SHOW','نییمییدوونننممم',NULL,'2026-12-10 00:56:47.334306'),(14,6,10,'2026-12-10 08:48:00.000000',NULL,'COMPLETED','دکتر خودش میدونه',NULL,'2026-12-10 03:49:01.747271'),(15,6,10,'2026-12-10 09:22:00.000000',NULL,'NO_SHOW','....',NULL,'2026-12-10 04:22:17.368192'),(16,6,10,'2026-12-11 09:23:00.000000',NULL,'COMPLETED','..',NULL,'2026-12-10 04:23:53.748718'),(17,8,9,'2026-12-11 15:24:00.000000',NULL,'COMPLETED','.',NULL,'2026-12-10 18:24:36.411588'),(18,8,10,'2026-12-11 18:26:00.000000',NULL,'NO_SHOW','...',NULL,'2026-12-10 18:26:47.624504'),(19,8,10,'2026-12-12 14:31:00.000000',NULL,'COMPLETED','...',NULL,'2026-12-11 02:31:42.513659'),(20,8,10,'2026-12-12 16:00:00.000000',NULL,'CONFIRMED','جق',NULL,'2026-12-11 04:00:55.109642'),(21,9,11,'2026-12-12 03:19:00.000000',NULL,'COMPLETED','.',NULL,'2026-12-11 18:26:10.650599'),(22,6,10,'2026-12-18 13:31:00.000000',NULL,'COMPLETED','.',NULL,'2026-12-18 13:30:06.225582'),(23,12,10,'2026-12-19 13:19:00.000000',NULL,'COMPLETED','نیمییدوننممم',NULL,'2026-12-18 23:19:57.323122');
/*!40000 ALTER TABLE `appointments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `beds`
--

DROP TABLE IF EXISTS `beds`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `beds` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `room_id` bigint NOT NULL,
  `bed_number` varchar(10) NOT NULL,
  `status` enum('AVAILABLE','OCCUPIED','MAINTENANCE') NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_beds_room_number` (`room_id`,`bed_number`),
  KEY `idx_beds_status` (`status`),
  CONSTRAINT `fk_beds_room` FOREIGN KEY (`room_id`) REFERENCES `rooms` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `beds`
--

LOCK TABLES `beds` WRITE;
/*!40000 ALTER TABLE `beds` DISABLE KEYS */;
INSERT INTO `beds` VALUES (1,3,'1','AVAILABLE',0),(2,4,'1','AVAILABLE',0),(3,2,'1','AVAILABLE',0),(4,1,'1','OCCUPIED',5),(5,3,'2','AVAILABLE',0),(6,4,'2','AVAILABLE',0),(7,2,'2','AVAILABLE',0),(8,1,'2','OCCUPIED',7);
/*!40000 ALTER TABLE `beds` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `departments`
--

DROP TABLE IF EXISTS `departments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `departments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `phone_number` varchar(15) DEFAULT NULL,
  `active` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_departments_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `departments`
--

LOCK TABLES `departments` WRITE;
/*!40000 ALTER TABLE `departments` DISABLE KEYS */;
INSERT INTO `departments` VALUES (9,'قلب','تشخیص و درمان بیماری‌های قلب و عروق',NULL,_binary ''),(10,'مغز و اعصاب','تشخیص و درمان بیماری‌های مغز و سیستم عصبی',NULL,_binary ''),(11,'اورژانس','پذیرش و درمان فوری بیماران حاد',NULL,_binary ''),(12,'داخلی','تشخیص و درمان بیماری‌های داخلی بزرگسالان',NULL,_binary ''),(13,'ارتوپدی','تشخیص و درمان بیماری‌های استخوان و مفاصل',NULL,_binary '');
/*!40000 ALTER TABLE `departments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `doctor_schedules`
--

DROP TABLE IF EXISTS `doctor_schedules`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `doctor_schedules` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `doctor_id` bigint NOT NULL,
  `day_of_week` enum('SATURDAY','SUNDAY','MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY') NOT NULL,
  `start_time` time NOT NULL,
  `end_time` time NOT NULL,
  `valid_from` date NOT NULL,
  `valid_until` date DEFAULT NULL,
  `active` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_schedules_doctor_active` (`doctor_id`,`active`),
  CONSTRAINT `fk_schedules_doctor` FOREIGN KEY (`doctor_id`) REFERENCES `doctors` (`id`),
  CONSTRAINT `chk_schedules_time` CHECK ((`start_time` < `end_time`)),
  CONSTRAINT `chk_schedules_valid` CHECK (((`valid_until` is null) or (`valid_until` >= `valid_from`)))
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `doctor_schedules`
--

LOCK TABLES `doctor_schedules` WRITE;
/*!40000 ALTER TABLE `doctor_schedules` DISABLE KEYS */;
INSERT INTO `doctor_schedules` VALUES (4,9,'SATURDAY','08:00:00','16:00:00','2026-12-09','2027-01-13',_binary ''),(5,9,'SUNDAY','08:00:00','16:00:00','2026-12-09','2027-01-13',_binary ''),(6,9,'MONDAY','08:00:00','16:00:00','2026-12-09','2027-01-13',_binary ''),(7,9,'TUESDAY','08:00:00','16:00:00','2026-12-09','2027-01-13',_binary ''),(8,9,'WEDNESDAY','08:00:00','16:00:00','2026-12-09','2027-01-13',_binary ''),(9,9,'THURSDAY','08:00:00','16:00:00','2026-12-09','2027-01-13',_binary ''),(10,9,'FRIDAY','08:00:00','16:00:00','2026-12-09','2027-01-13',_binary ''),(11,10,'SATURDAY','08:00:00','20:00:00','2026-12-10','2027-01-10',_binary ''),(12,10,'SUNDAY','08:00:00','20:00:00','2026-12-10','2027-01-10',_binary ''),(13,10,'MONDAY','08:00:00','20:00:00','2026-12-10','2027-01-10',_binary ''),(14,10,'TUESDAY','08:00:00','20:00:00','2026-12-10','2027-01-10',_binary ''),(15,10,'WEDNESDAY','08:00:00','20:00:00','2026-12-10','2027-01-10',_binary ''),(16,10,'THURSDAY','08:00:00','20:00:00','2026-12-10','2027-01-10',_binary ''),(17,10,'FRIDAY','08:00:00','20:00:00','2026-12-10','2027-01-10',_binary ''),(18,11,'SATURDAY','03:19:00','08:19:00','2026-12-11',NULL,_binary ''),(19,11,'SUNDAY','03:19:00','08:19:00','2026-12-11',NULL,_binary ''),(20,11,'MONDAY','03:19:00','08:19:00','2026-12-11',NULL,_binary ''),(21,11,'TUESDAY','03:19:00','08:19:00','2026-12-11',NULL,_binary ''),(22,11,'WEDNESDAY','03:19:00','08:19:00','2026-12-11',NULL,_binary ''),(23,11,'THURSDAY','03:19:00','08:19:00','2026-12-11',NULL,_binary ''),(24,11,'FRIDAY','03:19:00','08:19:00','2026-12-11',NULL,_binary '');
/*!40000 ALTER TABLE `doctor_schedules` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `doctors`
--

DROP TABLE IF EXISTS `doctors`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `doctors` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `medical_code` varchar(20) NOT NULL,
  `first_name` varchar(50) NOT NULL,
  `last_name` varchar(50) NOT NULL,
  `national_id` varchar(10) NOT NULL,
  `phone_number` varchar(15) DEFAULT NULL,
  `birth_date` date DEFAULT NULL,
  `gender` enum('FEMALE','MALE') DEFAULT NULL,
  `address` varchar(255) DEFAULT NULL,
  `specialization` varchar(100) NOT NULL,
  `visit_fee` decimal(12,2) NOT NULL,
  `active` bit(1) NOT NULL,
  `department_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_doctors_medical_code` (`medical_code`),
  UNIQUE KEY `uq_doctors_national_id` (`national_id`),
  KEY `idx_doctors_name` (`last_name`,`first_name`),
  KEY `fk_doctors_department` (`department_id`),
  CONSTRAINT `fk_doctors_department` FOREIGN KEY (`department_id`) REFERENCES `departments` (`id`),
  CONSTRAINT `chk_doctors_national_id` CHECK (regexp_like(`national_id`,_utf8mb4'^[0-9]{10}$')),
  CONSTRAINT `chk_doctors_visit_fee` CHECK ((`visit_fee` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `doctors`
--

LOCK TABLES `doctors` WRITE;
/*!40000 ALTER TABLE `doctors` DISABLE KEYS */;
INSERT INTO `doctors` VALUES (9,'8240725','هومایون','رئیسی','0428526689','0348243233','2003-05-14','MALE',',','زنان زایمان',400.00,_binary '',11),(10,'3213412','عرفان','سلیمانی نژاد','1000794532','09121119999','2004-12-13','MALE','تبریز','مغز و اعصاب',400.00,_binary '',10),(11,'1234567','معصومه','ذوالفقاری','0123456789',NULL,'2000-12-31','FEMALE',NULL,'قلب و عروق',500.00,_binary '',11);
/*!40000 ALTER TABLE `doctors` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `equipment_request_items`
--

DROP TABLE IF EXISTS `equipment_request_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipment_request_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `request_id` bigint NOT NULL,
  `equipment_id` bigint NOT NULL,
  `quantity` int NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  KEY `fk_eqitem_equipment` (`equipment_id`),
  KEY `idx_eqitem_request` (`request_id`),
  CONSTRAINT `fk_eqitem_equipment` FOREIGN KEY (`equipment_id`) REFERENCES `equipments` (`id`),
  CONSTRAINT `fk_eqitem_request` FOREIGN KEY (`request_id`) REFERENCES `equipment_requests` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `equipment_request_items`
--

LOCK TABLES `equipment_request_items` WRITE;
/*!40000 ALTER TABLE `equipment_request_items` DISABLE KEYS */;
INSERT INTO `equipment_request_items` VALUES (1,1,8,1);
/*!40000 ALTER TABLE `equipment_request_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `equipment_requests`
--

DROP TABLE IF EXISTS `equipment_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipment_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `patient_id` bigint NOT NULL COMMENT 'بیماری که تجهیزات برای او درخواست شده',
  `nurse_id` bigint NOT NULL COMMENT 'پرستار درخواست‌دهنده',
  `department_id` bigint NOT NULL COMMENT 'بخش درخواست‌دهنده (بخش پرستار در لحظه‌ی ثبت)',
  `request_date` datetime(6) NOT NULL,
  `printed_by` bigint DEFAULT NULL COMMENT 'کاربر انبار که درخواست را پرینت کرد',
  `printed_at` datetime(6) DEFAULT NULL COMMENT 'زمان پرینت (لحظه‌ی کاهش موجودی)',
  `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / DISPATCHED / DELIVERED',
  `dispatched_by` bigint DEFAULT NULL COMMENT 'کاربر انبار که ارسال را تایید کرد',
  `dispatched_at` datetime(6) DEFAULT NULL COMMENT 'زمان تایید ارسال توسط انبار',
  `delivered_by` bigint DEFAULT NULL COMMENT 'کاربر پرستار که تحویل را تایید کرد',
  `delivered_at` datetime(6) DEFAULT NULL COMMENT 'زمان تایید تحویل توسط پرستار',
  `not_received_at` datetime(6) DEFAULT NULL COMMENT 'زمان اعلام عدم دریافت توسط بخش',
  `version` bigint NOT NULL DEFAULT '0',
  `dispatch_count` int NOT NULL DEFAULT '0' COMMENT 'تعداد ارسال‌ها (شامل ارسال مجدد)',
  PRIMARY KEY (`id`),
  KEY `fk_eqreq_department` (`department_id`),
  KEY `fk_eqreq_dispatched_by` (`dispatched_by`),
  KEY `fk_eqreq_delivered_by` (`delivered_by`),
  KEY `idx_eqreq_nurse` (`nurse_id`,`request_date`),
  KEY `idx_eqreq_patient` (`patient_id`,`request_date`),
  KEY `idx_eqreq_status` (`status`),
  KEY `fk_eqreq_printed_by` (`printed_by`),
  KEY `idx_eqreq_status_date` (`status`,`request_date`),
  CONSTRAINT `fk_eqreq_delivered_by` FOREIGN KEY (`delivered_by`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_eqreq_department` FOREIGN KEY (`department_id`) REFERENCES `departments` (`id`),
  CONSTRAINT `fk_eqreq_dispatched_by` FOREIGN KEY (`dispatched_by`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_eqreq_nurse` FOREIGN KEY (`nurse_id`) REFERENCES `nurses` (`id`),
  CONSTRAINT `fk_eqreq_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`),
  CONSTRAINT `fk_eqreq_printed_by` FOREIGN KEY (`printed_by`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `equipment_requests`
--

LOCK TABLES `equipment_requests` WRITE;
/*!40000 ALTER TABLE `equipment_requests` DISABLE KEYS */;
INSERT INTO `equipment_requests` VALUES (1,14,1,11,'2026-12-20 16:14:51.992903',11,'2026-12-20 16:36:37.986694','RECEIVED',11,'2026-12-20 16:58:59.355537',5,'2026-12-20 16:59:36.603667',NULL,5,2);
/*!40000 ALTER TABLE `equipment_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `equipments`
--

DROP TABLE IF EXISTS `equipments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(120) NOT NULL,
  `unit` varchar(30) DEFAULT NULL COMMENT 'واحد شمارش: عدد، ست، بسته، ...',
  `stock_quantity` int NOT NULL DEFAULT '0' COMMENT 'موجودی انبار؛ با پرینت درخواست کسر می‌شود',
  `price` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT 'قیمت واحد برای بیمار (تومان)؛ 0 = رایگان',
  `active` bit(1) NOT NULL DEFAULT b'1',
  `version` bigint NOT NULL DEFAULT '0',
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_equipments_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `equipments`
--

LOCK TABLES `equipments` WRITE;
/*!40000 ALTER TABLE `equipments` DISABLE KEYS */;
INSERT INTO `equipments` VALUES (1,'سرم‌تراپی','ست',100,0.00,_binary '',0,'2026-12-20 13:58:56.546204'),(2,'پالس اکسیمتر','عدد',100,0.00,_binary '',0,'2026-12-20 13:58:56.546204'),(3,'فشارسنج دیجیتال','عدد',100,0.00,_binary '',0,'2026-12-20 13:58:56.546204'),(4,'ترمومتر دیجیتال','عدد',100,0.00,_binary '',0,'2026-12-20 13:58:56.546204'),(5,'کپسول اکسیژن','عدد',100,0.00,_binary '',0,'2026-12-20 13:58:56.546204'),(6,'ساکشن','عدد',100,0.00,_binary '',0,'2026-12-20 13:58:56.546204'),(7,'تخت بیمارستانی','عدد',100,0.00,_binary '',0,'2026-12-20 13:58:56.546204'),(8,'وینیل دستکش','بسته',99,0.00,_binary '',1,'2026-12-20 13:58:56.546204'),(9,'ماسک جراحی','بسته',100,5000.00,_binary '',1,'2026-12-20 13:58:56.546204'),(10,'سرنگ ۵ سی‌سی','بسته',100,0.00,_binary '',0,'2026-12-20 13:58:56.546204');
/*!40000 ALTER TABLE `equipments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `invoice_items`
--

DROP TABLE IF EXISTS `invoice_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `invoice_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `invoice_id` bigint NOT NULL,
  `description` varchar(200) NOT NULL,
  `quantity` int NOT NULL,
  `unit_price` decimal(12,2) NOT NULL,
  `source` varchar(30) NOT NULL DEFAULT 'MANUAL' COMMENT 'MANUAL/APPOINTMENT/ADMISSION/INPATIENT_DAYS/PRESCRIPTION',
  `reference_id` bigint DEFAULT NULL COMMENT 'شناسه‌ی نوبت/بستری/نسخه برای جلوگیری از قلم تکراری',
  PRIMARY KEY (`id`),
  KEY `idx_invoice_items_source` (`invoice_id`,`source`,`reference_id`),
  CONSTRAINT `fk_invoice_items_invoice` FOREIGN KEY (`invoice_id`) REFERENCES `invoices` (`id`),
  CONSTRAINT `chk_invoice_items_price` CHECK ((`unit_price` >= 0)),
  CONSTRAINT `chk_invoice_items_quantity` CHECK ((`quantity` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `invoice_items`
--

LOCK TABLES `invoice_items` WRITE;
/*!40000 ALTER TABLE `invoice_items` DISABLE KEYS */;
INSERT INTO `invoice_items` VALUES (3,2,'ویزیت',3,400.00,'MANUAL',NULL),(4,2,'خدمات',10,4500.00,'MANUAL',NULL),(5,6,'ویزیت',1,100.00,'MANUAL',NULL),(6,8,'بستری',5,700.00,'MANUAL',NULL),(7,8,'ویزیت',1,1.00,'MANUAL',NULL),(8,9,'ویزیت',1,100.00,'MANUAL',NULL),(9,11,'بستری',5,5000.00,'MANUAL',NULL),(10,12,'ط',11,500.00,'MANUAL',NULL),(11,13,'ویزیت — دکتر عرفان سلیمانی نژاد',1,5000.00,'APPOINTMENT',23),(12,13,'پایه‌ی بستری',1,20000.00,'ADMISSION',8),(13,13,'دارو: استامینوفن ۵۰۰ میلی‌گرم (10 قرص)',10,500.00,'PRESCRIPTION',5),(14,13,'اقامت بستری — 1 شب',1,10000.00,'INPATIENT_DAYS',8),(15,19,'پایه‌ی بستری',1,20000.00,'ADMISSION',9),(16,20,'پایه‌ی بستری',1,20000.00,'ADMISSION',10);
/*!40000 ALTER TABLE `invoice_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `invoices`
--

DROP TABLE IF EXISTS `invoices`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `invoices` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `patient_id` bigint NOT NULL,
  `issue_date` datetime(6) NOT NULL,
  `status` enum('DRAFT','ISSUED','PARTIALLY_PAID','PAID','CANCELLED') NOT NULL,
  `closed_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_invoices_patient` (`patient_id`),
  KEY `idx_invoices_status_date` (`status`,`issue_date`),
  KEY `idx_invoices_patient` (`patient_id`),
  CONSTRAINT `fk_invoices_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `invoices`
--

LOCK TABLES `invoices` WRITE;
/*!40000 ALTER TABLE `invoices` DISABLE KEYS */;
INSERT INTO `invoices` VALUES (2,6,'2026-12-09 17:27:32.774729','PAID','2026-12-18 18:36:28.318314'),(6,7,'2026-12-18 18:38:41.280011','PAID','2026-12-18 18:39:48.786493'),(8,9,'2026-12-18 19:05:07.883994','PAID',NULL),(9,8,'2026-12-18 19:21:42.699310','PAID',NULL),(11,10,'2026-12-18 19:40:02.749231','PAID',NULL),(12,11,'2026-12-18 20:48:11.196417','PAID','2026-12-18 22:13:58.284520'),(13,12,'2026-12-18 23:19:57.489613','PAID','2026-12-18 23:45:15.873491'),(19,13,'2026-12-19 15:05:06.794938','DRAFT',NULL),(20,14,'2026-12-19 16:15:13.889785','DRAFT',NULL);
/*!40000 ALTER TABLE `invoices` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `medical_records`
--

DROP TABLE IF EXISTS `medical_records`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `medical_records` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `patient_id` bigint NOT NULL,
  `doctor_id` bigint NOT NULL,
  `appointment_id` bigint DEFAULT NULL,
  `visit_date` datetime(6) NOT NULL,
  `symptoms` text,
  `medical_history` text,
  `diagnosis` text,
  `doctor_notes` text,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_medical_records_appointment` (`appointment_id`),
  KEY `fk_records_patient` (`patient_id`),
  KEY `fk_records_doctor` (`doctor_id`),
  CONSTRAINT `fk_records_appointment` FOREIGN KEY (`appointment_id`) REFERENCES `appointments` (`id`),
  CONSTRAINT `fk_records_doctor` FOREIGN KEY (`doctor_id`) REFERENCES `doctors` (`id`),
  CONSTRAINT `fk_records_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `medical_records`
--

LOCK TABLES `medical_records` WRITE;
/*!40000 ALTER TABLE `medical_records` DISABLE KEYS */;
INSERT INTO `medical_records` VALUES (2,6,10,13,'2026-12-10 02:19:04.424494','علائم خاصی نداشت!','ندارد','تشخیص نداشتم','هیچی'),(3,6,10,14,'2026-12-10 03:50:08.110941','سرماخوردگی','ندارد','سرماخوردگی','همین'),(4,8,10,18,'2026-12-11 02:33:13.716775',NULL,NULL,NULL,NULL),(6,9,11,21,'2026-12-11 18:29:20.349246',NULL,NULL,NULL,NULL),(7,8,10,19,'2026-12-18 13:26:19.661105',NULL,NULL,NULL,NULL),(8,6,10,22,'2026-12-18 13:33:25.214955','/','/','/','/'),(9,12,10,23,'2026-12-18 23:24:43.795176','مریضه','ندارد','خیلی خوشگله',NULL),(10,14,11,NULL,'2026-12-20 16:14:06.550353','.',',','.','='),(11,14,9,NULL,'2026-12-20 16:14:27.372700','/','/','/','/');
/*!40000 ALTER TABLE `medical_records` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `medicines`
--

DROP TABLE IF EXISTS `medicines`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `medicines` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(150) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `unit` varchar(30) NOT NULL,
  `manufacture_year` int DEFAULT NULL COMMENT 'سال ساخت (میلادی)',
  `stock_quantity` int NOT NULL DEFAULT '0' COMMENT 'موجودی فعلی انبار',
  `medicine_type` varchar(30) NOT NULL DEFAULT 'OTHER' COMMENT 'شکل دارویی (enum MedicineType)',
  `price` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT 'قیمت هر واحد (تومان)',
  `version` bigint NOT NULL DEFAULT '0' COMMENT 'قفل هم‌زمانی JPA @Version',
  `active` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_medicines_name` (`name`),
  CONSTRAINT `chk_medicines_stock` CHECK ((`stock_quantity` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `medicines`
--

LOCK TABLES `medicines` WRITE;
/*!40000 ALTER TABLE `medicines` DISABLE KEYS */;
INSERT INTO `medicines` VALUES (6,'استامینوفن ۵۰۰ میلی‌گرم','مسکن و تب‌بر','قرص',2026,30,'TABLET',500.00,6,_binary ''),(7,'ایبوپروفن ۴۰۰ میلی‌گرم','ضدالتهاب غیراستروئیدی','قرص',2026,0,'TABLET',0.00,0,_binary ''),(8,'آموکسی‌سیلین ۵۰۰ میلی‌گرم','آنتی‌بیوتیک','کپسول',2026,0,'CAPSULE',500.00,1,_binary ''),(9,'امپرازول ۲۰ میلی‌گرم','کاهنده‌ی ترشح اسید معده','کپسول',2026,0,'CAPSULE',0.00,0,_binary ''),(10,'متفورمین ۵۰۰ میلی‌گرم','کاهنده‌ی قند خون','قرص',2026,0,'TABLET',0.00,0,_binary ''),(11,'دیکلوفناک ۷۵ میلی‌گرم','ضدالتهاب و مسکن','آمپول',2026,0,'INJECTION',0.00,0,_binary ''),(12,'سرم نمکی ۰٫۹٪','محلول وریدی','کیسه',2026,0,'OTHER',0.00,0,_binary ''),(13,'شربت سرماخوردگی بزرگسالان','ضدسرفه و خلط‌آور','شیشه',2026,60,'SYRUP',0.00,0,_binary ''),(14,'پماد سیدالامل','ضدعفونی و ترمیم زخم','تیوب',2026,70,'OINTMENT',0.00,0,_binary '');
/*!40000 ALTER TABLE `medicines` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `nurses`
--

DROP TABLE IF EXISTS `nurses`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `nurses` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT 'حساب کاربری پرستار (ساخته‌شده در صفحه‌ی کاربران)',
  `first_name` varchar(100) NOT NULL,
  `last_name` varchar(100) NOT NULL,
  `national_id` varchar(10) NOT NULL COMMENT 'کد ملی',
  `phone_number` varchar(20) DEFAULT NULL,
  `license_number` varchar(30) NOT NULL COMMENT 'شماره نظام پرستاری',
  `department_id` bigint NOT NULL,
  `shift_type` varchar(20) NOT NULL DEFAULT 'MORNING' COMMENT 'MORNING/EVENING/NIGHT',
  `active` bit(1) NOT NULL DEFAULT b'1',
  `version` bigint NOT NULL DEFAULT '0',
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_nurses_user` (`user_id`),
  UNIQUE KEY `uq_nurses_national_id` (`national_id`),
  UNIQUE KEY `uq_nurses_license` (`license_number`),
  KEY `idx_nurses_department` (`department_id`,`active`),
  CONSTRAINT `fk_nurses_department` FOREIGN KEY (`department_id`) REFERENCES `departments` (`id`),
  CONSTRAINT `fk_nurses_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `nurses`
--

LOCK TABLES `nurses` WRITE;
/*!40000 ALTER TABLE `nurses` DISABLE KEYS */;
INSERT INTO `nurses` VALUES (1,10,'ستاره','انصاری','1112223344',NULL,'654321',11,'MORNING',_binary '',0,'2026-12-19 16:13:08.630519');
/*!40000 ALTER TABLE `nurses` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `patients`
--

DROP TABLE IF EXISTS `patients`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `patients` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `patient_code` varchar(20) NOT NULL,
  `first_name` varchar(50) NOT NULL,
  `last_name` varchar(50) NOT NULL,
  `national_id` varchar(10) NOT NULL,
  `phone_number` varchar(15) DEFAULT NULL,
  `birth_date` date DEFAULT NULL,
  `gender` enum('FEMALE','MALE') DEFAULT NULL,
  `address` varchar(255) DEFAULT NULL,
  `blood_type` varchar(3) DEFAULT NULL,
  `emergency_contact` varchar(15) DEFAULT NULL,
  `father_name` varchar(50) DEFAULT NULL,
  `marital_status` enum('SINGLE','MARRIED','DIVORCED','WIDOWED') DEFAULT NULL,
  `birth_place` varchar(100) DEFAULT NULL,
  `companion_name` varchar(100) DEFAULT NULL,
  `registration_date` datetime(6) NOT NULL,
  `active` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_patients_code` (`patient_code`),
  UNIQUE KEY `uq_patients_national_id` (`national_id`),
  KEY `idx_patients_name` (`last_name`,`first_name`),
  CONSTRAINT `chk_patients_blood_type` CHECK (((`blood_type` is null) or (`blood_type` in (_utf8mb4'A+',_utf8mb4'A-',_utf8mb4'B+',_utf8mb4'B-',_utf8mb4'AB+',_utf8mb4'AB-',_utf8mb4'O+',_utf8mb4'O-')))),
  CONSTRAINT `chk_patients_national_id` CHECK (regexp_like(`national_id`,_utf8mb4'^[0-9]{10}$'))
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `patients`
--

LOCK TABLES `patients` WRITE;
/*!40000 ALTER TABLE `patients` DISABLE KEYS */;
INSERT INTO `patients` VALUES (6,'342523423','نیما','شیر محمدی اسطرخی','0200345908','09390085090','2004-09-08','FEMALE','تبریز - خیابان 29 بهمن - دانوشگاه تبریز - میدان عروج - خوابگاه فجر 2 - طبقه 3 - پلاک 322','AB+','04132755536','دیوید','WIDOWED','کف لس آنجلس','عرفان','2026-12-09 17:22:38.016704',_binary '\0'),(7,'P-000001','علی','علیزاده','0110668090','09121211212','2012-12-12','MALE','علی آباد - میدان امام علی - خیابان امام علی - کوچه شهید علی نژاد - پلاک 12','A+','09122121212','علیرضا','SINGLE','علی آباد','محمدعلی','2026-12-10 15:34:05.352395',_binary '\0'),(8,'P-000002','محمد','محمدی','1010101010','09011110011','2001-01-01','MALE','تهران','O+','09010001111','محمدعلی','MARRIED','تهران','محمدحسین','2026-12-10 18:06:13.937227',_binary '\0'),(9,'P-000003','مرتضی','نظری','0110663748',NULL,'2005-03-26','MALE',NULL,'O-',NULL,'کریم','SINGLE','اردبیل',NULL,'2026-12-11 18:24:02.194410',_binary '\0'),(10,'P-000004','مرتضی','نظری','0110663749',NULL,'2005-03-26','MALE',NULL,'O-',NULL,'کریم','SINGLE','اردبیل',NULL,'2026-12-18 19:39:59.892394',_binary '\0'),(11,'P-000005','علی','محمدزاده','1122334455',NULL,'1999-01-01','MALE',NULL,'O-',NULL,'محمدعلی','SINGLE','گیلان',NULL,'2026-12-18 20:46:28.233796',_binary '\0'),(12,'P-000006','آنی','حسینی','1621458746',NULL,'2005-03-09','FEMALE',NULL,'O-',NULL,'موری','DIVORCED','تهران',NULL,'2026-12-18 23:19:21.394427',_binary '\0'),(13,'P-000007','مریض','مریض زاده','1456783241',NULL,'2011-11-11','MALE',NULL,'AB+',NULL,'ابومریض','SINGLE','مریض خونه',NULL,'2026-12-19 13:52:02.198237',_binary ''),(14,'P-000008','بیمار','بیماری','9998886655',NULL,'1999-11-22','MALE',NULL,'A-',NULL,'ابوبیمار','MARRIED',NULL,NULL,'2026-12-19 16:14:52.273096',_binary '');
/*!40000 ALTER TABLE `patients` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payments`
--

DROP TABLE IF EXISTS `payments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `invoice_id` bigint NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `payment_date` datetime(6) NOT NULL,
  `payment_method` enum('CASH','CARD','TRANSFER') NOT NULL,
  `transaction_reference` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_payments_reference` (`transaction_reference`),
  KEY `fk_payments_invoice` (`invoice_id`),
  KEY `idx_payments_date` (`payment_date`),
  CONSTRAINT `fk_payments_invoice` FOREIGN KEY (`invoice_id`) REFERENCES `invoices` (`id`),
  CONSTRAINT `chk_payments_amount` CHECK ((`amount` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payments`
--

LOCK TABLES `payments` WRITE;
/*!40000 ALTER TABLE `payments` DISABLE KEYS */;
INSERT INTO `payments` VALUES (3,2,45000.00,'2026-12-18 16:29:55.508970','CARD','7774383'),(4,2,1200.00,'2026-12-18 18:09:42.331257','CASH',NULL),(5,6,100.00,'2026-12-18 18:39:24.832209','CASH',NULL),(6,8,3500.00,'2026-12-18 19:05:41.577742','CASH',NULL),(7,8,1.00,'2026-12-18 19:07:11.764403','CASH',NULL),(8,9,100.00,'2026-12-18 19:22:10.680695','CASH',NULL),(9,11,25000.00,'2026-12-18 19:40:37.924822','CASH',NULL),(10,12,5500.00,'2026-12-18 20:50:10.342761','CASH',NULL),(11,13,40000.00,'2026-12-18 23:26:41.836196','CASH',NULL);
/*!40000 ALTER TABLE `payments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `prescription_items`
--

DROP TABLE IF EXISTS `prescription_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `prescription_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `prescription_id` bigint NOT NULL,
  `medicine_id` bigint NOT NULL,
  `quantity` int NOT NULL,
  `instructions` varchar(500) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_items_prescription` (`prescription_id`),
  KEY `fk_items_medicine` (`medicine_id`),
  CONSTRAINT `fk_items_medicine` FOREIGN KEY (`medicine_id`) REFERENCES `medicines` (`id`),
  CONSTRAINT `fk_items_prescription` FOREIGN KEY (`prescription_id`) REFERENCES `prescriptions` (`id`),
  CONSTRAINT `chk_items_quantity` CHECK ((`quantity` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `prescription_items`
--

LOCK TABLES `prescription_items` WRITE;
/*!40000 ALTER TABLE `prescription_items` DISABLE KEYS */;
INSERT INTO `prescription_items` VALUES (3,2,6,1,'.'),(4,3,6,10,'.'),(5,4,6,10,'ه'),(6,5,6,10,'هر وقت احساس زشتی کرد');
/*!40000 ALTER TABLE `prescription_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `prescriptions`
--

DROP TABLE IF EXISTS `prescriptions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `prescriptions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `medical_record_id` bigint NOT NULL,
  `prescription_date` datetime(6) NOT NULL,
  `notes` varchar(1000) DEFAULT NULL,
  `finalized` bit(1) NOT NULL,
  `printed` bit(1) NOT NULL DEFAULT b'0' COMMENT 'با چاپ نسخه، موجودی کسر می‌شود (فقط یک‌بار)',
  `printed_at` datetime(6) DEFAULT NULL,
  `printed_by` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_prescriptions_record` (`medical_record_id`),
  CONSTRAINT `fk_prescriptions_record` FOREIGN KEY (`medical_record_id`) REFERENCES `medical_records` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `prescriptions`
--

LOCK TABLES `prescriptions` WRITE;
/*!40000 ALTER TABLE `prescriptions` DISABLE KEYS */;
INSERT INTO `prescriptions` VALUES (2,4,'2026-12-11 02:33:13.728587',NULL,_binary '',_binary '','2026-12-11 02:35:18.837152','pharmacy'),(3,6,'2026-12-11 18:29:20.356772',NULL,_binary '',_binary '','2026-12-11 18:31:55.580541','pharmacy'),(4,8,'2026-12-18 13:33:25.223615',NULL,_binary '',_binary '\0',NULL,NULL),(5,9,'2026-12-18 23:24:43.804930',NULL,_binary '',_binary '','2026-12-18 23:25:07.435388','pharmacy');
/*!40000 ALTER TABLE `prescriptions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rooms`
--

DROP TABLE IF EXISTS `rooms`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rooms` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `room_number` varchar(20) NOT NULL,
  `department_id` bigint NOT NULL,
  `floor` int NOT NULL,
  `room_type` enum('GENERAL','PRIVATE','ICU','EMERGENCY','OPERATING') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_rooms_number` (`room_number`),
  KEY `fk_rooms_department` (`department_id`),
  CONSTRAINT `fk_rooms_department` FOREIGN KEY (`department_id`) REFERENCES `departments` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rooms`
--

LOCK TABLES `rooms` WRITE;
/*!40000 ALTER TABLE `rooms` DISABLE KEYS */;
INSERT INTO `rooms` VALUES (1,'E-101',11,1,'EMERGENCY'),(2,'G-201',12,2,'GENERAL'),(3,'P-202',9,2,'PRIVATE'),(4,'I-301',9,3,'ICU'),(5,'O-401',13,4,'OPERATING');
/*!40000 ALTER TABLE `rooms` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tariffs`
--

DROP TABLE IF EXISTS `tariffs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tariffs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(40) NOT NULL COMMENT 'کد ثابت تعرفه (VISIT/ADMISSION_BASE/INPATIENT_DAY/…)',
  `title` varchar(150) NOT NULL COMMENT 'عنوان نمایشی',
  `amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT 'مبلغ (تومان)',
  `active` bit(1) NOT NULL DEFAULT b'1' COMMENT 'تعرفه‌ی غیرفعال = صفر حساب می‌شود',
  `updated_at` datetime(6) DEFAULT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_tariffs_code` (`code`),
  CONSTRAINT `chk_tariffs_amount` CHECK ((`amount` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tariffs`
--

LOCK TABLES `tariffs` WRITE;
/*!40000 ALTER TABLE `tariffs` DISABLE KEYS */;
INSERT INTO `tariffs` VALUES (1,'VISIT','ویزیت سرپایی (هنگام ثبت نوبت)',5000.00,_binary '','2026-12-18 23:12:13.105756',1),(2,'ADMISSION_BASE','پایه‌ی بستری (هنگام بستری کردن)',20000.00,_binary '','2026-12-18 23:11:46.356319',1),(3,'INPATIENT_DAY','اقامت شبانه‌ی بستری (هر شب)',10000.00,_binary '','2026-12-18 23:11:57.297619',1);
/*!40000 ALTER TABLE `tariffs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password_hash` varchar(60) NOT NULL,
  `role` enum('ADMIN','RECEPTIONIST','DOCTOR','ACCOUNTANT','PHARMACY','NURSE','WAREHOUSE') NOT NULL,
  `enabled` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `doctor_id` bigint DEFAULT NULL,
  `department_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_users_username` (`username`),
  UNIQUE KEY `uq_users_doctor_id` (`doctor_id`),
  KEY `idx_users_role` (`role`),
  KEY `idx_users_department` (`department_id`),
  CONSTRAINT `fk_users_department` FOREIGN KEY (`department_id`) REFERENCES `departments` (`id`),
  CONSTRAINT `fk_users_doctor` FOREIGN KEY (`doctor_id`) REFERENCES `doctors` (`id`),
  CONSTRAINT `chk_users_bcrypt` CHECK (((char_length(`password_hash`) = 60) and regexp_like(`password_hash`,_utf8mb4'^\\$2[aby]\\$'))),
  CONSTRAINT `chk_users_doctor_link` CHECK ((((`role` = _utf8mb4'DOCTOR') and (`doctor_id` is not null)) or ((`role` <> _utf8mb4'DOCTOR') and (`doctor_id` is null))))
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (3,'admin','$2a$10$4WhJ9ZDsF/mTVAalHrmKHeObQ48DNIlcy6reEw4KUOKe0.CngMkTm','ADMIN',_binary '','2026-11-28 22:05:58.156210',NULL,NULL),(4,'accountant','$2a$10$83rYfx9vQiJdTJFXdMUJTOppcZsLAsILC4RDBFBpelHDi4h5W8eUe','ACCOUNTANT',_binary '','2026-11-30 01:29:35.230277',NULL,NULL),(5,'admission','$2a$10$GEwKVbyB1pxVck5b7Yv8YOCcogRoWid4DcJsjlQueaG0QnDsb4MPm','RECEPTIONIST',_binary '','2026-11-30 01:33:46.823847',NULL,11),(6,'doctor','$2a$10$V5dAPXkAz3mwlE1ZaL/x0.wibJwDK7Mcex1p4NiUPSUs3DqU1Nvou','PHARMACY',_binary '\0','2026-12-09 17:38:19.010223',NULL,NULL),(7,'3213412','$2a$10$Eyfpzf5a5VdAjXdJvgU8bOe3pqJaB6CwbL0Butg2R9t9/m8xrVoMO','DOCTOR',_binary '','2026-12-10 00:53:28.900011',10,NULL),(8,'pharmacy','$2a$10$f/Est1p8zbjClSuEOvsuGOuIKxl0z/iHBIw5P/ESkYLz5C/rIuUtK','PHARMACY',_binary '','2026-12-11 02:30:25.899391',NULL,NULL),(9,'1234567','$2a$10$1EAIE7MuRvwyGGnPNlATHOgQk6PulEUjqr5JjFqdbe2uY/Gb.tzmu','DOCTOR',_binary '','2026-12-11 18:19:21.632480',11,NULL),(10,'nurse1','$2a$10$Bp1v7QgE5uY5pBREKOfU8OpVRnYDJUzQS6vXpTrjWSbzQwj3k1Luq','NURSE',_binary '','2026-12-19 16:13:08.518588',NULL,11),(11,'warehouse','$2a$10$Vs6Rz2c3ECASEX4Zs6sEt.HRqFySJjAscngvn8H9T3Xq8B8v2Nphy','WAREHOUSE',_binary '','2026-12-20 16:33:28.673665',NULL,NULL);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ward_reports`
--

DROP TABLE IF EXISTS `ward_reports`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ward_reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `patient_id` bigint NOT NULL,
  `author_id` bigint NOT NULL,
  `report_date` datetime(6) NOT NULL,
  `symptoms` text NOT NULL,
  `notes` text,
  PRIMARY KEY (`id`),
  KEY `fk_ward_reports_author` (`author_id`),
  KEY `idx_ward_reports_patient` (`patient_id`),
  CONSTRAINT `fk_ward_reports_author` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_ward_reports_patient` FOREIGN KEY (`patient_id`) REFERENCES `patients` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ward_reports`
--

LOCK TABLES `ward_reports` WRITE;
/*!40000 ALTER TABLE `ward_reports` DISABLE KEYS */;
/*!40000 ALTER TABLE `ward_reports` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-26 20:50:55
