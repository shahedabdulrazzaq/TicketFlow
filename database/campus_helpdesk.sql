-- MySQL dump 10.13  Distrib 8.4.7, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: campus_helpdesk
-- ------------------------------------------------------
-- Server version	8.4.7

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
-- Current Database: `campus_helpdesk`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `campus_helpdesk` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `campus_helpdesk`;

--
-- Table structure for table `department_users`
--

DROP TABLE IF EXISTS `department_users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `department_users` (
  `user_id` int NOT NULL AUTO_INCREMENT,
  `full_name` varchar(100) NOT NULL,
  `email` varchar(150) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `department_name` varchar(100) NOT NULL,
  `phone` varchar(20) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uq_users_email` (`email`),
  CONSTRAINT `chk_users_email` CHECK ((`email` like _utf8mb4'%_@_%'))
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `department_users`
--

LOCK TABLES `department_users` WRITE;
/*!40000 ALTER TABLE `department_users` DISABLE KEYS */;
INSERT INTO `department_users` VALUES (1,'Ahmed Ali','ahmed.test@uni.edu','TEST_HASH_ONLY','Computer Science','0912345678','2026-12-18 21:55:51');
/*!40000 ALTER TABLE `department_users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `it_technicians`
--

DROP TABLE IF EXISTS `it_technicians`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `it_technicians` (
  `technician_id` int NOT NULL AUTO_INCREMENT,
  `full_name` varchar(100) NOT NULL,
  `email` varchar(150) NOT NULL,
  `availability_status` varchar(20) NOT NULL DEFAULT 'AVAILABLE',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`technician_id`),
  UNIQUE KEY `uq_tech_email` (`email`),
  CONSTRAINT `chk_tech_availability` CHECK ((`availability_status` in (_utf8mb4'AVAILABLE',_utf8mb4'BUSY',_utf8mb4'OFFLINE'))),
  CONSTRAINT `chk_tech_email` CHECK ((`email` like _utf8mb4'%_@_%'))
) ENGINE=InnoDB AUTO_INCREMENT=103 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `it_technicians`
--

LOCK TABLES `it_technicians` WRITE;
/*!40000 ALTER TABLE `it_technicians` DISABLE KEYS */;
INSERT INTO `it_technicians` VALUES (1,'Sara Ahmed','sara.test@uni.edu','BUSY','2026-12-19 20:39:07'),(2,'Ali Mohamed','ali.tech@uni.edu','AVAILABLE','2026-12-19 20:48:15'),(3,'Concurrency Test Technician','concurrency.test@uni.edu','AVAILABLE','2026-12-25 20:19:17'),(101,'Race Tech A','race.a@uni.edu','AVAILABLE','2026-12-26 17:16:08'),(102,'Race Tech B','race.b@uni.edu','AVAILABLE','2026-12-26 17:16:08');
/*!40000 ALTER TABLE `it_technicians` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `support_tickets`
--

DROP TABLE IF EXISTS `support_tickets`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `support_tickets` (
  `ticket_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `technician_id` int DEFAULT NULL,
  `ticket_type` varchar(20) NOT NULL,
  `title` varchar(150) NOT NULL,
  `description` text NOT NULL,
  `device_type` varchar(50) DEFAULT NULL,
  `software_name` varchar(100) DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'OPEN',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `assigned_at` datetime DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`ticket_id`),
  KEY `fk_ticket_user` (`user_id`),
  KEY `idx_tickets_status_created` (`status`,`created_at`),
  KEY `idx_tickets_tech_status` (`technician_id`,`status`),
  CONSTRAINT `fk_ticket_technician` FOREIGN KEY (`technician_id`) REFERENCES `it_technicians` (`technician_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_ticket_user` FOREIGN KEY (`user_id`) REFERENCES `department_users` (`user_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `chk_ticket_assignment` CHECK ((((`status` = _utf8mb4'OPEN') and (`technician_id` is null) and (`assigned_at` is null)) or ((`status` <> _utf8mb4'OPEN') and (`technician_id` is not null) and (`assigned_at` is not null)))),
  CONSTRAINT `chk_ticket_status` CHECK ((`status` in (_utf8mb4'OPEN',_utf8mb4'ASSIGNED',_utf8mb4'IN_PROGRESS',_utf8mb4'RESOLVED',_utf8mb4'CLOSED'))),
  CONSTRAINT `chk_ticket_subtype` CHECK ((((`ticket_type` = _utf8mb4'HARDWARE') and (`device_type` is not null) and (`software_name` is null)) or ((`ticket_type` = _utf8mb4'SOFTWARE') and (`software_name` is not null) and (`device_type` is null)))),
  CONSTRAINT `chk_ticket_type` CHECK ((`ticket_type` in (_utf8mb4'HARDWARE',_utf8mb4'SOFTWARE')))
) ENGINE=InnoDB AUTO_INCREMENT=102 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `support_tickets`
--

LOCK TABLES `support_tickets` WRITE;
/*!40000 ALTER TABLE `support_tickets` DISABLE KEYS */;
INSERT INTO `support_tickets` VALUES (2,1,1,'HARDWARE','Printer Problem','Printer is not working','Printer',NULL,'IN_PROGRESS','2026-12-18 22:00:22','2026-12-19 20:42:28','2026-12-19 20:44:37'),(3,1,1,'SOFTWARE','MATLAB Problem','MATLAB is not opening',NULL,'MATLAB','ASSIGNED','2026-12-19 20:38:26','2026-12-19 20:52:10','2026-12-19 20:52:10'),(4,1,2,'HARDWARE','Transaction Test Ticket','Testing claimTicket transaction from Java','Computer',NULL,'ASSIGNED','2026-12-25 20:02:40','2026-12-25 20:04:22','2026-12-25 20:04:22'),(5,1,1,'HARDWARE','Rollback Test Ticket','Testing transaction rollback','Computer',NULL,'ASSIGNED','2026-12-25 20:08:10','2026-12-25 20:15:31','2026-12-25 20:15:31'),(6,1,2,'HARDWARE','Max Active Limit Test','Testing rejection of fourth active ticket','Computer',NULL,'ASSIGNED','2026-12-25 20:16:33','2026-12-25 23:45:54','2026-12-25 23:45:54'),(7,1,3,'HARDWARE','DAO Claim Test','Testing ticket assignment from Java','Computer',NULL,'ASSIGNED','2026-12-26 01:39:05','2026-12-26 01:58:38','2026-12-26 01:58:38'),(8,1,3,'HARDWARE','MAX Test 1','Testing technician active ticket limit','Computer',NULL,'ASSIGNED','2026-12-26 02:12:10','2026-12-26 02:13:45','2026-12-26 02:13:45'),(9,1,3,'SOFTWARE','MAX Test 2','Testing technician active ticket limit',NULL,'MATLAB','ASSIGNED','2026-12-26 02:12:10','2026-12-26 02:13:45','2026-12-26 02:13:45'),(10,1,NULL,'HARDWARE','MAX Test 4','Testing rejection of fourth active ticket','Computer',NULL,'OPEN','2026-12-26 02:15:17',NULL,'2026-12-26 02:15:17'),(11,1,NULL,'HARDWARE','Rollback Test','Testing transaction rollback','Computer',NULL,'OPEN','2026-12-26 02:19:25',NULL,'2026-12-26 17:11:05'),(101,1,101,'HARDWARE','Race Test','Two technicians, one ticket','Computer',NULL,'ASSIGNED','2026-12-26 17:17:49','2026-12-26 17:18:52','2026-12-26 17:18:52');
/*!40000 ALTER TABLE `support_tickets` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ticket_audit_logs`
--

DROP TABLE IF EXISTS `ticket_audit_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ticket_audit_logs` (
  `log_id` bigint NOT NULL AUTO_INCREMENT,
  `ticket_id` int NOT NULL,
  `actor_user_id` int DEFAULT NULL,
  `actor_technician_id` int DEFAULT NULL,
  `action_type` varchar(20) NOT NULL,
  `old_status` varchar(20) DEFAULT NULL,
  `new_status` varchar(20) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`log_id`),
  KEY `fk_log_user` (`actor_user_id`),
  KEY `fk_log_technician` (`actor_technician_id`),
  KEY `idx_logs_ticket_created` (`ticket_id`,`created_at`),
  CONSTRAINT `fk_log_technician` FOREIGN KEY (`actor_technician_id`) REFERENCES `it_technicians` (`technician_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_log_ticket` FOREIGN KEY (`ticket_id`) REFERENCES `support_tickets` (`ticket_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_log_user` FOREIGN KEY (`actor_user_id`) REFERENCES `department_users` (`user_id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `chk_log_action` CHECK ((`action_type` in (_utf8mb4'CREATED',_utf8mb4'ASSIGNED',_utf8mb4'STATUS_CHANGED'))),
  CONSTRAINT `chk_log_actor` CHECK ((((`actor_user_id` is not null) and (`actor_technician_id` is null)) or ((`actor_user_id` is null) and (`actor_technician_id` is not null)))),
  CONSTRAINT `chk_log_created_old` CHECK ((((`action_type` = _utf8mb4'CREATED') and (`old_status` is null)) or ((`action_type` <> _utf8mb4'CREATED') and (`old_status` is not null)))),
  CONSTRAINT `chk_log_new` CHECK ((`new_status` in (_utf8mb4'OPEN',_utf8mb4'ASSIGNED',_utf8mb4'IN_PROGRESS',_utf8mb4'RESOLVED',_utf8mb4'CLOSED'))),
  CONSTRAINT `chk_log_old` CHECK ((`old_status` in (_utf8mb4'OPEN',_utf8mb4'ASSIGNED',_utf8mb4'IN_PROGRESS',_utf8mb4'RESOLVED',_utf8mb4'CLOSED')))
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ticket_audit_logs`
--

LOCK TABLES `ticket_audit_logs` WRITE;
/*!40000 ALTER TABLE `ticket_audit_logs` DISABLE KEYS */;
INSERT INTO `ticket_audit_logs` VALUES (1,2,NULL,1,'ASSIGNED','OPEN','ASSIGNED','Ticket assigned to technician Sara','2026-12-19 20:42:59'),(2,4,NULL,2,'ASSIGNED','OPEN','ASSIGNED','Ticket claimed','2026-12-25 20:04:22'),(3,5,NULL,1,'ASSIGNED','OPEN','ASSIGNED','Ticket claimed','2026-12-25 20:15:31'),(4,6,NULL,2,'ASSIGNED','OPEN','ASSIGNED','Ticket claimed','2026-12-25 20:21:02'),(5,6,NULL,3,'ASSIGNED','OPEN','ASSIGNED','Ticket claimed','2026-12-25 22:44:06'),(6,6,NULL,2,'ASSIGNED','OPEN','ASSIGNED','Ticket claimed','2026-12-25 23:36:31'),(7,7,NULL,3,'ASSIGNED','OPEN','ASSIGNED','Technician claimed the ticket','2026-12-26 01:58:38'),(8,8,NULL,3,'ASSIGNED','OPEN','ASSIGNED','Technician claimed the ticket','2026-12-26 02:13:45'),(9,9,NULL,3,'ASSIGNED','OPEN','ASSIGNED','Technician claimed the ticket','2026-12-26 02:13:45'),(11,101,NULL,101,'ASSIGNED','OPEN','ASSIGNED','Technician claimed the ticket','2026-12-26 17:18:52');
/*!40000 ALTER TABLE `ticket_audit_logs` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-26 18:28:52
