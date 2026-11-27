-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: ninja3_family
-- ------------------------------------------------------
-- Server version	8.0.46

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
-- Current Database: `ninja3_family`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `ninja3_family` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `ninja3_family`;

--
-- Table structure for table `t_abyss_report`
--

DROP TABLE IF EXISTS `t_abyss_report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_abyss_report` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `title` varchar(128) DEFAULT NULL,
  `file` varchar(255) DEFAULT NULL,
  `week` varchar(32) DEFAULT NULL,
  `date` varchar(32) DEFAULT NULL,
  `uploaded_at` datetime DEFAULT NULL,
  `uploaded_by` varchar(64) DEFAULT NULL,
  `rows_json` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_abyss_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='娣辨笂鎴樻姤';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_abyss_report`
--

LOCK TABLES `t_abyss_report` WRITE;
/*!40000 ALTER TABLE `t_abyss_report` DISABLE KEYS */;
INSERT INTO `t_abyss_report` VALUES ('AR001','T001','深渊战报 · 第 46 周','abyss-week46.xlsx','2026-W46','2026-11-13','2026-11-13 10:00:00','烟火','[{\"uid\": \"715805542\", \"name\": \"烟火\", \"rank\": 1, \"absent\": false, \"damage\": 500000, \"points\": null, \"qualified\": true, \"challenges\": 20, \"nameDisplay\": \"烟火\", \"unregistered\": false}, {\"uid\": \"610466469\", \"name\": \"麋鹿不迷路\", \"rank\": 2, \"absent\": false, \"damage\": 495800, \"points\": null, \"qualified\": true, \"challenges\": 19, \"nameDisplay\": \"麋鹿不迷路\", \"unregistered\": false}, {\"uid\": \"200116265\", \"name\": \"凉白开\", \"rank\": 3, \"absent\": false, \"damage\": 491600, \"points\": null, \"qualified\": true, \"challenges\": 18, \"nameDisplay\": \"凉白开\", \"unregistered\": false}, {\"uid\": \"900000005\", \"name\": \"星野\", \"rank\": 4, \"absent\": false, \"damage\": 487400, \"points\": null, \"qualified\": true, \"challenges\": 17, \"nameDisplay\": \"星野\", \"unregistered\": false}, {\"uid\": \"900000006\", \"name\": \"流光\", \"rank\": 5, \"absent\": false, \"damage\": 483200, \"points\": null, \"qualified\": true, \"challenges\": 16, \"nameDisplay\": \"流光\", \"unregistered\": false}, {\"uid\": \"900000007\", \"name\": \"浅蓝\", \"rank\": 6, \"absent\": false, \"damage\": 479000, \"points\": null, \"qualified\": true, \"challenges\": 15, \"nameDisplay\": \"浅蓝\", \"unregistered\": false}, {\"uid\": \"900000008\", \"name\": \"南國战神\", \"rank\": 7, \"absent\": false, \"damage\": 474800, \"points\": null, \"qualified\": true, \"challenges\": 14, \"nameDisplay\": \"南國战神\", \"unregistered\": false}, {\"uid\": \"429108139\", \"name\": \"大明子呦i\", \"rank\": 8, \"absent\": false, \"damage\": 470600, \"points\": null, \"qualified\": true, \"challenges\": 13, \"nameDisplay\": \"大明子呦i\", \"unregistered\": false}, {\"uid\": \"900000009\", \"name\": \"成员9\", \"rank\": 9, \"absent\": false, \"damage\": 466400, \"points\": null, \"qualified\": true, \"challenges\": 12, \"nameDisplay\": \"成员9\", \"unregistered\": false}, {\"uid\": \"900000010\", \"name\": \"成员10\", \"rank\": 10, \"absent\": false, \"damage\": 462200, \"points\": null, \"qualified\": true, \"challenges\": 11, \"nameDisplay\": \"成员10\", \"unregistered\": false}, {\"uid\": \"900000011\", \"name\": \"成员11\", \"rank\": 11, \"absent\": false, \"damage\": 458000, \"points\": null, \"qualified\": true, \"challenges\": 20, \"nameDisplay\": \"成员11\", \"unregistered\": false}, {\"uid\": \"900000012\", \"name\": \"成员12\", \"rank\": 12, \"absent\": false, \"damage\": 453800, \"points\": null, \"qualified\": true, \"challenges\": 19, \"nameDisplay\": \"成员12\", \"unregistered\": false}, {\"uid\": \"900000013\", \"name\": \"成员13\", \"rank\": 13, \"absent\": false, \"damage\": 449600, \"points\": null, \"qualified\": true, \"challenges\": 18, \"nameDisplay\": \"成员13\", \"unregistered\": false}, {\"uid\": \"900000014\", \"name\": \"成员14\", \"rank\": 14, \"absent\": false, \"damage\": 445400, \"points\": null, \"qualified\": true, \"challenges\": 17, \"nameDisplay\": \"成员14\", \"unregistered\": false}, {\"uid\": \"900000015\", \"name\": \"成员15\", \"rank\": 15, \"absent\": false, \"damage\": 441200, \"points\": null, \"qualified\": true, \"challenges\": 16, \"nameDisplay\": \"成员15\", \"unregistered\": false}, {\"uid\": \"900000016\", \"name\": \"成员16\", \"rank\": 16, \"absent\": false, \"damage\": 437000, \"points\": null, \"qualified\": true, \"challenges\": 15, \"nameDisplay\": \"成员16\", \"unregistered\": false}, {\"uid\": \"900000017\", \"name\": \"成员17\", \"rank\": 17, \"absent\": false, \"damage\": 432800, \"points\": null, \"qualified\": true, \"challenges\": 14, \"nameDisplay\": \"成员17\", \"unregistered\": false}, {\"uid\": \"900000018\", \"name\": \"成员18\", \"rank\": 18, \"absent\": false, \"damage\": 428600, \"points\": null, \"qualified\": true, \"challenges\": 13, \"nameDisplay\": \"成员18\", \"unregistered\": false}, {\"uid\": \"900000019\", \"name\": \"成员19\", \"rank\": 19, \"absent\": false, \"damage\": 424400, \"points\": null, \"qualified\": true, \"challenges\": 12, \"nameDisplay\": \"成员19\", \"unregistered\": false}, {\"uid\": \"900000020\", \"name\": \"成员20\", \"rank\": 20, \"absent\": false, \"damage\": 420200, \"points\": null, \"qualified\": true, \"challenges\": 11, \"nameDisplay\": \"成员20\", \"unregistered\": false}, {\"uid\": \"900000021\", \"name\": \"成员21\", \"rank\": 21, \"absent\": false, \"damage\": 416000, \"points\": null, \"qualified\": true, \"challenges\": 20, \"nameDisplay\": \"成员21\", \"unregistered\": false}, {\"uid\": \"900000022\", \"name\": \"成员22\", \"rank\": 22, \"absent\": false, \"damage\": 411800, \"points\": null, \"qualified\": true, \"challenges\": 19, \"nameDisplay\": \"成员22\", \"unregistered\": false}, {\"uid\": \"900000023\", \"name\": \"成员23\", \"rank\": 23, \"absent\": false, \"damage\": 407600, \"points\": null, \"qualified\": true, \"challenges\": 18, \"nameDisplay\": \"成员23\", \"unregistered\": false}, {\"uid\": \"900000024\", \"name\": \"成员24\", \"rank\": 24, \"absent\": false, \"damage\": 403400, \"points\": null, \"qualified\": true, \"challenges\": 17, \"nameDisplay\": \"成员24\", \"unregistered\": false}, {\"uid\": \"900000025\", \"name\": \"成员25\", \"rank\": 25, \"absent\": false, \"damage\": 399200, \"points\": null, \"qualified\": true, \"challenges\": 16, \"nameDisplay\": \"成员25\", \"unregistered\": false}, {\"uid\": \"900000026\", \"name\": \"成员26\", \"rank\": 26, \"absent\": false, \"damage\": 395000, \"points\": null, \"qualified\": true, \"challenges\": 15, \"nameDisplay\": \"成员26\", \"unregistered\": false}, {\"uid\": \"900000027\", \"name\": \"成员27\", \"rank\": 27, \"absent\": false, \"damage\": 390800, \"points\": null, \"qualified\": true, \"challenges\": 14, \"nameDisplay\": \"成员27\", \"unregistered\": false}, {\"uid\": \"900000028\", \"name\": \"成员28\", \"rank\": 28, \"absent\": false, \"damage\": 386600, \"points\": null, \"qualified\": true, \"challenges\": 13, \"nameDisplay\": \"成员28\", \"unregistered\": false}, {\"uid\": \"900000029\", \"name\": \"成员29\", \"rank\": 29, \"absent\": false, \"damage\": 382400, \"points\": null, \"qualified\": true, \"challenges\": 12, \"nameDisplay\": \"成员29\", \"unregistered\": false}, {\"uid\": \"900000030\", \"name\": \"成员30\", \"rank\": 30, \"absent\": false, \"damage\": 378200, \"points\": null, \"qualified\": true, \"challenges\": 11, \"nameDisplay\": \"成员30\", \"unregistered\": false}, {\"uid\": \"900000031\", \"name\": \"成员31\", \"rank\": 31, \"absent\": false, \"damage\": 374000, \"points\": null, \"qualified\": true, \"challenges\": 20, \"nameDisplay\": \"成员31\", \"unregistered\": false}, {\"uid\": \"900000032\", \"name\": \"成员32\", \"rank\": 32, \"absent\": false, \"damage\": 369800, \"points\": null, \"qualified\": true, \"challenges\": 19, \"nameDisplay\": \"成员32\", \"unregistered\": false}, {\"uid\": \"900000033\", \"name\": \"成员33\", \"rank\": 33, \"absent\": false, \"damage\": 365600, \"points\": null, \"qualified\": true, \"challenges\": 18, \"nameDisplay\": \"成员33\", \"unregistered\": false}, {\"uid\": \"900000034\", \"name\": \"成员34\", \"rank\": 34, \"absent\": false, \"damage\": 361400, \"points\": null, \"qualified\": true, \"challenges\": 17, \"nameDisplay\": \"成员34\", \"unregistered\": false}, {\"uid\": \"900000035\", \"name\": \"成员35\", \"rank\": 35, \"absent\": false, \"damage\": 357200, \"points\": null, \"qualified\": true, \"challenges\": 16, \"nameDisplay\": \"成员35\", \"unregistered\": false}, {\"uid\": \"900000036\", \"name\": \"成员36\", \"rank\": 36, \"absent\": false, \"damage\": 353000, \"points\": null, \"qualified\": true, \"challenges\": 15, \"nameDisplay\": \"成员36\", \"unregistered\": false}, {\"uid\": \"900000037\", \"name\": \"成员37\", \"rank\": 37, \"absent\": false, \"damage\": 348800, \"points\": null, \"qualified\": true, \"challenges\": 14, \"nameDisplay\": \"成员37\", \"unregistered\": false}, {\"uid\": \"900000038\", \"name\": \"成员38\", \"rank\": 38, \"absent\": false, \"damage\": 344600, \"points\": null, \"qualified\": true, \"challenges\": 13, \"nameDisplay\": \"成员38\", \"unregistered\": false}, {\"uid\": \"900000039\", \"name\": \"成员39\", \"rank\": 39, \"absent\": false, \"damage\": 340400, \"points\": null, \"qualified\": true, \"challenges\": 12, \"nameDisplay\": \"成员39\", \"unregistered\": false}, {\"uid\": \"900000040\", \"name\": \"成员40\", \"rank\": 40, \"absent\": false, \"damage\": 336200, \"points\": null, \"qualified\": true, \"challenges\": 11, \"nameDisplay\": \"成员40\", \"unregistered\": false}, {\"uid\": \"900000041\", \"name\": \"成员41\", \"rank\": 41, \"absent\": false, \"damage\": 332000, \"points\": null, \"qualified\": true, \"challenges\": 20, \"nameDisplay\": \"成员41\", \"unregistered\": false}, {\"uid\": \"900000042\", \"name\": \"成员42\", \"rank\": 42, \"absent\": false, \"damage\": 327800, \"points\": null, \"qualified\": true, \"challenges\": 19, \"nameDisplay\": \"成员42\", \"unregistered\": false}, {\"uid\": \"900000043\", \"name\": \"成员43\", \"rank\": 43, \"absent\": false, \"damage\": 323600, \"points\": null, \"qualified\": true, \"challenges\": 18, \"nameDisplay\": \"成员43\", \"unregistered\": false}, {\"uid\": \"900000044\", \"name\": \"成员44\", \"rank\": 44, \"absent\": false, \"damage\": 319400, \"points\": null, \"qualified\": true, \"challenges\": 17, \"nameDisplay\": \"成员44\", \"unregistered\": false}, {\"uid\": \"900000045\", \"name\": \"成员45\", \"rank\": 45, \"absent\": false, \"damage\": 315200, \"points\": null, \"qualified\": true, \"challenges\": 16, \"nameDisplay\": \"成员45\", \"unregistered\": false}, {\"uid\": \"900000046\", \"name\": \"成员46\", \"rank\": 46, \"absent\": false, \"damage\": 311000, \"points\": null, \"qualified\": true, \"challenges\": 15, \"nameDisplay\": \"成员46\", \"unregistered\": false}, {\"uid\": \"900000047\", \"name\": \"成员47\", \"rank\": 47, \"absent\": false, \"damage\": 306800, \"points\": null, \"qualified\": true, \"challenges\": 14, \"nameDisplay\": \"成员47\", \"unregistered\": false}, {\"uid\": \"900000048\", \"name\": \"成员48\", \"rank\": 48, \"absent\": false, \"damage\": 302600, \"points\": null, \"qualified\": true, \"challenges\": 13, \"nameDisplay\": \"成员48\", \"unregistered\": false}, {\"uid\": \"900000049\", \"name\": \"成员49\", \"rank\": 49, \"absent\": false, \"damage\": 298400, \"points\": null, \"qualified\": true, \"challenges\": 12, \"nameDisplay\": \"成员49\", \"unregistered\": false}, {\"uid\": \"900000050\", \"name\": \"成员50\", \"rank\": 50, \"absent\": false, \"damage\": 294200, \"points\": null, \"qualified\": true, \"challenges\": 11, \"nameDisplay\": \"成员50\", \"unregistered\": false}, {\"uid\": \"900000051\", \"name\": \"成员51\", \"rank\": 51, \"absent\": false, \"damage\": 290000, \"points\": null, \"qualified\": true, \"challenges\": 20, \"nameDisplay\": \"成员51\", \"unregistered\": false}, {\"uid\": \"900000052\", \"name\": \"成员52\", \"rank\": 52, \"absent\": false, \"damage\": 285800, \"points\": null, \"qualified\": true, \"challenges\": 19, \"nameDisplay\": \"成员52\", \"unregistered\": false}, {\"uid\": \"900000053\", \"name\": \"成员53\", \"rank\": 53, \"absent\": false, \"damage\": 281600, \"points\": null, \"qualified\": true, \"challenges\": 18, \"nameDisplay\": \"成员53\", \"unregistered\": false}, {\"uid\": \"900000054\", \"name\": \"成员54\", \"rank\": 54, \"absent\": false, \"damage\": 277400, \"points\": null, \"qualified\": true, \"challenges\": 17, \"nameDisplay\": \"成员54\", \"unregistered\": false}, {\"uid\": \"900000055\", \"name\": \"成员55\", \"rank\": 55, \"absent\": false, \"damage\": 273200, \"points\": null, \"qualified\": true, \"challenges\": 16, \"nameDisplay\": \"成员55\", \"unregistered\": false}, {\"uid\": \"900000056\", \"name\": \"成员56\", \"rank\": 56, \"absent\": false, \"damage\": 269000, \"points\": null, \"qualified\": true, \"challenges\": 15, \"nameDisplay\": \"成员56\", \"unregistered\": false}, {\"uid\": \"900000057\", \"name\": \"成员57\", \"rank\": 57, \"absent\": false, \"damage\": 264800, \"points\": null, \"qualified\": true, \"challenges\": 14, \"nameDisplay\": \"成员57\", \"unregistered\": false}, {\"uid\": \"900000058\", \"name\": \"成员58\", \"rank\": 58, \"absent\": false, \"damage\": 260600, \"points\": null, \"qualified\": true, \"challenges\": 13, \"nameDisplay\": \"成员58\", \"unregistered\": false}, {\"uid\": \"900000059\", \"name\": \"成员59\", \"rank\": 59, \"absent\": false, \"damage\": 256400, \"points\": null, \"qualified\": true, \"challenges\": 12, \"nameDisplay\": \"成员59\", \"unregistered\": false}, {\"uid\": \"900000060\", \"name\": \"成员60\", \"rank\": 60, \"absent\": false, \"damage\": 252200, \"points\": null, \"qualified\": true, \"challenges\": 11, \"nameDisplay\": \"成员60\", \"unregistered\": false}, {\"uid\": \"900000061\", \"name\": \"成员61\", \"rank\": 61, \"absent\": false, \"damage\": 248000, \"points\": null, \"qualified\": false, \"challenges\": 20, \"nameDisplay\": \"成员61\", \"unregistered\": false}, {\"uid\": \"900000062\", \"name\": \"成员62\", \"rank\": 62, \"absent\": false, \"damage\": 243800, \"points\": null, \"qualified\": false, \"challenges\": 19, \"nameDisplay\": \"成员62\", \"unregistered\": false}, {\"uid\": \"900000063\", \"name\": \"成员63\", \"rank\": 63, \"absent\": false, \"damage\": 239600, \"points\": null, \"qualified\": false, \"challenges\": 18, \"nameDisplay\": \"成员63\", \"unregistered\": false}, {\"uid\": \"900000064\", \"name\": \"成员64\", \"rank\": 64, \"absent\": false, \"damage\": 235400, \"points\": null, \"qualified\": false, \"challenges\": 17, \"nameDisplay\": \"成员64\", \"unregistered\": false}, {\"uid\": \"900000065\", \"name\": \"成员65\", \"rank\": 65, \"absent\": false, \"damage\": 231200, \"points\": null, \"qualified\": false, \"challenges\": 16, \"nameDisplay\": \"成员65\", \"unregistered\": false}, {\"uid\": \"900000066\", \"name\": \"成员66\", \"rank\": 66, \"absent\": false, \"damage\": 227000, \"points\": null, \"qualified\": false, \"challenges\": 15, \"nameDisplay\": \"成员66\", \"unregistered\": false}, {\"uid\": \"900000067\", \"name\": \"成员67\", \"rank\": 67, \"absent\": false, \"damage\": 222800, \"points\": null, \"qualified\": false, \"challenges\": 14, \"nameDisplay\": \"成员67\", \"unregistered\": false}, {\"uid\": \"900000068\", \"name\": \"成员68\", \"rank\": 68, \"absent\": false, \"damage\": 218600, \"points\": null, \"qualified\": false, \"challenges\": 13, \"nameDisplay\": \"成员68\", \"unregistered\": false}, {\"uid\": \"900000069\", \"name\": \"成员69\", \"rank\": 69, \"absent\": false, \"damage\": 214400, \"points\": null, \"qualified\": false, \"challenges\": 12, \"nameDisplay\": \"成员69\", \"unregistered\": false}, {\"uid\": \"900000070\", \"name\": \"成员70\", \"rank\": 70, \"absent\": false, \"damage\": 210200, \"points\": null, \"qualified\": false, \"challenges\": 11, \"nameDisplay\": \"成员70\", \"unregistered\": false}, {\"uid\": \"900000071\", \"name\": \"成员71\", \"rank\": 71, \"absent\": false, \"damage\": 206000, \"points\": null, \"qualified\": false, \"challenges\": 20, \"nameDisplay\": \"成员71\", \"unregistered\": false}, {\"uid\": \"900000072\", \"name\": \"成员72\", \"rank\": 72, \"absent\": false, \"damage\": 201800, \"points\": null, \"qualified\": false, \"challenges\": 19, \"nameDisplay\": \"成员72\", \"unregistered\": false}, {\"uid\": \"900000073\", \"name\": \"成员73\", \"rank\": 73, \"absent\": false, \"damage\": 197600, \"points\": null, \"qualified\": false, \"challenges\": 18, \"nameDisplay\": \"成员73\", \"unregistered\": false}, {\"uid\": \"900000074\", \"name\": \"成员74\", \"rank\": 74, \"absent\": false, \"damage\": 193400, \"points\": null, \"qualified\": false, \"challenges\": 17, \"nameDisplay\": \"成员74\", \"unregistered\": false}, {\"uid\": \"900000075\", \"name\": \"成员75\", \"rank\": 75, \"absent\": false, \"damage\": 189200, \"points\": null, \"qualified\": false, \"challenges\": 16, \"nameDisplay\": \"成员75\", \"unregistered\": false}, {\"uid\": \"900000076\", \"name\": \"成员76\", \"rank\": 76, \"absent\": false, \"damage\": 185000, \"points\": null, \"qualified\": false, \"challenges\": 15, \"nameDisplay\": \"成员76\", \"unregistered\": false}, {\"uid\": \"900000077\", \"name\": \"成员77\", \"rank\": 77, \"absent\": false, \"damage\": 180800, \"points\": null, \"qualified\": false, \"challenges\": 14, \"nameDisplay\": \"成员77\", \"unregistered\": false}, {\"uid\": \"900000078\", \"name\": \"成员78\", \"rank\": 78, \"absent\": false, \"damage\": 176600, \"points\": null, \"qualified\": false, \"challenges\": 13, \"nameDisplay\": \"成员78\", \"unregistered\": false}, {\"uid\": \"900000079\", \"name\": \"成员79\", \"rank\": 79, \"absent\": false, \"damage\": 172400, \"points\": null, \"qualified\": false, \"challenges\": 12, \"nameDisplay\": \"成员79\", \"unregistered\": false}, {\"uid\": \"900000080\", \"name\": \"成员80\", \"rank\": 80, \"absent\": false, \"damage\": 168200, \"points\": null, \"qualified\": false, \"challenges\": 11, \"nameDisplay\": \"成员80\", \"unregistered\": false}, {\"uid\": \"900000081\", \"name\": \"成员81\", \"rank\": 81, \"absent\": false, \"damage\": 164000, \"points\": null, \"qualified\": false, \"challenges\": 20, \"nameDisplay\": \"成员81\", \"unregistered\": false}, {\"uid\": \"900000082\", \"name\": \"成员82\", \"rank\": 82, \"absent\": false, \"damage\": 159800, \"points\": null, \"qualified\": false, \"challenges\": 19, \"nameDisplay\": \"成员82\", \"unregistered\": false}, {\"uid\": \"900000083\", \"name\": \"成员83\", \"rank\": 83, \"absent\": false, \"damage\": 155600, \"points\": null, \"qualified\": false, \"challenges\": 18, \"nameDisplay\": \"成员83\", \"unregistered\": false}, {\"uid\": \"900000084\", \"name\": \"成员84\", \"rank\": 84, \"absent\": false, \"damage\": 151400, \"points\": null, \"qualified\": false, \"challenges\": 17, \"nameDisplay\": \"成员84\", \"unregistered\": false}, {\"uid\": \"900000085\", \"name\": \"成员85\", \"rank\": 85, \"absent\": false, \"damage\": 147200, \"points\": null, \"qualified\": false, \"challenges\": 16, \"nameDisplay\": \"成员85\", \"unregistered\": false}, {\"uid\": \"900000086\", \"name\": \"成员86\", \"rank\": 86, \"absent\": false, \"damage\": 143000, \"points\": null, \"qualified\": false, \"challenges\": 15, \"nameDisplay\": \"成员86\", \"unregistered\": false}, {\"uid\": \"900000087\", \"name\": \"成员87\", \"rank\": 87, \"absent\": false, \"damage\": 138800, \"points\": null, \"qualified\": false, \"challenges\": 14, \"nameDisplay\": \"成员87\", \"unregistered\": false}, {\"uid\": \"900000088\", \"name\": \"成员88\", \"rank\": 88, \"absent\": false, \"damage\": 134600, \"points\": null, \"qualified\": false, \"challenges\": 13, \"nameDisplay\": \"成员88\", \"unregistered\": false}, {\"uid\": \"900000089\", \"name\": \"成员89\", \"rank\": 89, \"absent\": false, \"damage\": 130400, \"points\": null, \"qualified\": false, \"challenges\": 12, \"nameDisplay\": \"成员89\", \"unregistered\": false}, {\"uid\": \"900000090\", \"name\": \"成员90\", \"rank\": 90, \"absent\": false, \"damage\": 126200, \"points\": null, \"qualified\": false, \"challenges\": 11, \"nameDisplay\": \"成员90\", \"unregistered\": false}, {\"uid\": \"900000091\", \"name\": \"成员91\", \"rank\": 91, \"absent\": false, \"damage\": 122000, \"points\": null, \"qualified\": false, \"challenges\": 20, \"nameDisplay\": \"成员91\", \"unregistered\": false}, {\"uid\": \"900000092\", \"name\": \"成员92\", \"rank\": 92, \"absent\": false, \"damage\": 117800, \"points\": null, \"qualified\": false, \"challenges\": 19, \"nameDisplay\": \"成员92\", \"unregistered\": false}, {\"uid\": \"900000093\", \"name\": \"成员93\", \"rank\": 93, \"absent\": true, \"damage\": 0, \"points\": null, \"qualified\": false, \"challenges\": 0, \"nameDisplay\": \"成员93\", \"unregistered\": false}, {\"uid\": \"900000094\", \"name\": \"成员94\", \"rank\": 94, \"absent\": true, \"damage\": 0, \"points\": null, \"qualified\": false, \"challenges\": 0, \"nameDisplay\": \"成员94\", \"unregistered\": false}, {\"uid\": \"900000095\", \"name\": \"成员95\", \"rank\": 95, \"absent\": true, \"damage\": 0, \"points\": null, \"qualified\": false, \"challenges\": 0, \"nameDisplay\": \"成员95\", \"unregistered\": false}, {\"uid\": \"900000096\", \"name\": \"成员96\", \"rank\": 96, \"absent\": true, \"damage\": 0, \"points\": null, \"qualified\": false, \"challenges\": 0, \"nameDisplay\": \"成员96\", \"unregistered\": false}, {\"uid\": \"900000097\", \"name\": \"成员97\", \"rank\": 97, \"absent\": true, \"damage\": 0, \"points\": null, \"qualified\": false, \"challenges\": 0, \"nameDisplay\": \"成员97\", \"unregistered\": false}, {\"uid\": \"900000098\", \"name\": \"成员98\", \"rank\": 98, \"absent\": true, \"damage\": 0, \"points\": null, \"qualified\": false, \"challenges\": 0, \"nameDisplay\": \"成员98\", \"unregistered\": false}, {\"uid\": \"900000099\", \"name\": \"成员99\", \"rank\": 99, \"absent\": true, \"damage\": 0, \"points\": null, \"qualified\": false, \"challenges\": 0, \"nameDisplay\": \"成员99\", \"unregistered\": false}, {\"uid\": \"702084278\", \"name\": \"成员100\", \"rank\": 100, \"absent\": true, \"damage\": 0, \"points\": null, \"qualified\": false, \"challenges\": 0, \"nameDisplay\": \"成员100\", \"unregistered\": true}]');
/*!40000 ALTER TABLE `t_abyss_report` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_announcement`
--

DROP TABLE IF EXISTS `t_announcement`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_announcement` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `kind` varchar(16) DEFAULT NULL,
  `title` varchar(128) DEFAULT NULL,
  `content` text,
  `image` varchar(255) DEFAULT NULL,
  `pinned` tinyint DEFAULT '0',
  `status` varchar(16) DEFAULT NULL,
  `published_at` datetime DEFAULT NULL,
  `publisher` varchar(64) DEFAULT NULL,
  `auto` tinyint DEFAULT '0',
  `tag` varchar(32) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_ann_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鍏?憡涓庨?鐭';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_announcement`
--

LOCK TABLES `t_announcement` WRITE;
/*!40000 ALTER TABLE `t_announcement` DISABLE KEYS */;
INSERT INTO `t_announcement` VALUES ('A001','T001','公告','家族招募公告','欢迎加入箱庭·潇湘雨轩，一起征战星渊！',NULL,1,'published','2026-11-20 09:00:00','烟火',0,NULL);
/*!40000 ALTER TABLE `t_announcement` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_audit_record`
--

DROP TABLE IF EXISTS `t_audit_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_audit_record` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `time` datetime DEFAULT NULL,
  `who` varchar(64) DEFAULT NULL,
  `role` varchar(16) DEFAULT NULL,
  `action` varchar(128) DEFAULT NULL,
  `target` varchar(128) DEFAULT NULL,
  `ip` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_audit_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鎿嶄綔瀹¤?';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_audit_record`
--

LOCK TABLES `t_audit_record` WRITE;
/*!40000 ALTER TABLE `t_audit_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_audit_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_change_record`
--

DROP TABLE IF EXISTS `t_change_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_change_record` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `time` datetime DEFAULT NULL,
  `member_id` varchar(64) DEFAULT NULL,
  `name` varchar(128) DEFAULT NULL,
  `type` varchar(16) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `source` varchar(32) DEFAULT NULL,
  `operator` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_chg_tenant_time` (`tenant_id`,`time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鎴愬憳鍙樺姩璁板綍';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_change_record`
--

LOCK TABLES `t_change_record` WRITE;
/*!40000 ALTER TABLE `t_change_record` DISABLE KEYS */;
INSERT INTO `t_change_record` VALUES ('C41609','T001','2026-11-24 15:08:24','M41608','成员100','join','战报结算补建未登记 UID 702084278','import-abyss','系统'),('C63595','T615432','2026-11-24 17:30:43','M63594','新成员·星野','join','导入新增成员','import-user','admin1@jumengzhe'),('C63597','T615432','2026-11-24 17:30:43','M63596','新成员·流光','join','导入新增成员','import-user','admin1@jumengzhe'),('C63600','T615432','2026-11-24 17:31:31','M63599','新成员·星野','join','导入新增成员','import-user','admin1@jumengzhe'),('C63602','T615432','2026-11-24 17:31:31','M63601','新成员·流光','join','导入新增成员','import-user','admin1@jumengzhe'),('C63605','T615432','2026-11-24 17:31:34','M63604','新成员·星野','join','导入新增成员','import-user','admin1@jumengzhe'),('C63607','T615432','2026-11-24 17:31:34','M63606','新成员·流光','join','导入新增成员','import-user','admin1@jumengzhe'),('C7784','T001','2026-11-24 17:38:44','M7783','测试·甲','join','导入新增成员','import-user','715805542'),('C7786','T001','2026-11-24 17:38:44','M7785','测试·乙','join','导入新增成员','import-user','715805542');
/*!40000 ALTER TABLE `t_change_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_family_user`
--

DROP TABLE IF EXISTS `t_family_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_family_user` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `account` varchar(64) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `name` varchar(64) DEFAULT NULL,
  `role` varchar(16) DEFAULT NULL,
  `member_id` varchar(64) DEFAULT NULL,
  `status` varchar(16) DEFAULT NULL,
  `last_login` datetime DEFAULT NULL,
  `created_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_account` (`account`),
  KEY `idx_user_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鏈?湴鐧诲綍璐﹀彿锛堝紑鍙戣嚜娴嬶紱鐢熶骇绠＄悊鍛樿处鍙风敱骞冲彴鍒嗗彂锛';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_family_user`
--

LOCK TABLES `t_family_user` WRITE;
/*!40000 ALTER TABLE `t_family_user` DISABLE KEYS */;
INSERT INTO `t_family_user` VALUES ('0ac82d9e-b833-4465-a483-2eccf468efbc','T001','dev@xingyuan','pbkdf2$sVClDBT2huvt8kpny8E/tQ==$wrlHBoJMN9QzL1KUPgMCGuVQ9U/BilcKOAz2YSet3NE=','平台管理员','admin',NULL,'active','2026-11-24 15:08:35','2026-11-24 15:07:23'),('0d4feaa4-59ca-419b-a64b-84d3ac4d903e','T001','200116265','pbkdf2$sVClDBT2huvt8kpny8E/tQ==$wrlHBoJMN9QzL1KUPgMCGuVQ9U/BilcKOAz2YSet3NE=','凉白开','member','M004','active','2026-11-24 15:38:22','2026-11-24 15:07:23'),('2125159494186610689','T615432','admin1@jumengzhe','platform$1d4cec0f-7ef8-486c-a438-dbc3ef10d332','测试管理员','admin',NULL,'active','2026-11-24 17:30:31','2026-11-24 17:28:02'),('382db091-4025-4ea5-b1eb-5dc8601375f8','T001','715805542','pbkdf2$sVClDBT2huvt8kpny8E/tQ==$wrlHBoJMN9QzL1KUPgMCGuVQ9U/BilcKOAz2YSet3NE=','烟火','leader','M002','active','2026-11-24 17:38:43','2026-11-24 15:07:23'),('4fe50495-0d4a-4b42-b075-6e49a82d1ea7','T001','429108139','pbkdf2$sVClDBT2huvt8kpny8E/tQ==$wrlHBoJMN9QzL1KUPgMCGuVQ9U/BilcKOAz2YSet3NE=','大明子呦i','admin','M001','active','2026-11-24 15:09:44','2026-11-24 15:07:23'),('d279b63b-5b18-4b73-ba7e-22e603019d2c','T001','610466469','pbkdf2$sVClDBT2huvt8kpny8E/tQ==$wrlHBoJMN9QzL1KUPgMCGuVQ9U/BilcKOAz2YSet3NE=','麋鹿不迷路','elder','M003','active',NULL,'2026-11-24 15:07:23');
/*!40000 ALTER TABLE `t_family_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_import_record`
--

DROP TABLE IF EXISTS `t_import_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_import_record` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `type` varchar(16) DEFAULT NULL,
  `file` varchar(255) DEFAULT NULL,
  `row_count` int DEFAULT NULL,
  `ok_count` int DEFAULT NULL,
  `warn_count` int DEFAULT NULL,
  `err_count` int DEFAULT NULL,
  `time` datetime DEFAULT NULL,
  `status` varchar(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_imp_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='瀵煎叆璁板綍';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_import_record`
--

LOCK TABLES `t_import_record` WRITE;
/*!40000 ALTER TABLE `t_import_record` DISABLE KEYS */;
INSERT INTO `t_import_record` VALUES ('IP63598','T615432','user','家族成员导入.xlsx',2,2,0,0,'2026-11-24 17:30:43','success'),('IP63603','T615432','user','家族成员导入.xlsx',2,2,0,0,'2026-11-24 17:31:31','success'),('IP63608','T615432','user','家族成员导入.xlsx',2,2,0,0,'2026-11-24 17:31:34','success'),('IP7787','T001','user','成员表测试.xlsx',5,2,1,0,'2026-11-24 17:38:44','success');
/*!40000 ALTER TABLE `t_import_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_member`
--

DROP TABLE IF EXISTS `t_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_member` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `account` varchar(64) NOT NULL,
  `name` varchar(128) DEFAULT NULL,
  `name_display` varchar(128) DEFAULT NULL,
  `role` varchar(16) DEFAULT NULL,
  `job` varchar(64) DEFAULT NULL,
  `level` int DEFAULT NULL,
  `title` varchar(64) DEFAULT NULL,
  `points` int DEFAULT '0',
  `frozen` int DEFAULT '0',
  `status` varchar(16) DEFAULT NULL,
  `join_date` date DEFAULT NULL,
  `last_active` varchar(32) DEFAULT NULL,
  `team` varchar(32) DEFAULT NULL,
  `captain` tinyint DEFAULT '0',
  `province` varchar(32) DEFAULT NULL,
  `city` varchar(32) DEFAULT NULL,
  `district` varchar(32) DEFAULT NULL,
  `account_status` varchar(16) DEFAULT NULL,
  `last_login` varchar(32) DEFAULT NULL,
  `challenge_count` int DEFAULT '0',
  `source_json` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_tenant_account` (`tenant_id`,`account`),
  KEY `idx_member_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='瀹舵棌鎴愬憳';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_member`
--

LOCK TABLES `t_member` WRITE;
/*!40000 ALTER TABLE `t_member` DISABLE KEYS */;
INSERT INTO `t_member` VALUES ('M001','T001','429108139','大明子呦i','大明子呦i','admin',NULL,NULL,'豪杰',0,0,'active','2025-01-01',NULL,NULL,0,NULL,NULL,NULL,'active',NULL,0,NULL),('M002','T001','715805542','烟火','烟火','leader',NULL,NULL,'豪杰',0,0,'active','2025-01-01',NULL,NULL,0,NULL,NULL,NULL,'active',NULL,0,NULL),('M003','T001','610466469','麋鹿不迷路','麋鹿不迷路','elder',NULL,NULL,'新锐',224,0,'active','2025-01-10',NULL,'T3',0,'四川省','成都市','武侯区','active',NULL,46,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M004','T001','200116265','凉白开','凉白开','member',NULL,NULL,'豪杰',261,0,'active','2025-01-11',NULL,'T4',0,'浙江省','杭州市','西湖区','active',NULL,59,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M005','T001','900000005','星野','星野','member',NULL,NULL,'精英',298,0,'active','2025-01-12',NULL,'T5',0,'江苏省','南京市','鼓楼区','active',NULL,72,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M006','T001','900000006','流光','流光','vice',NULL,NULL,'新锐',335,0,'active','2025-01-13',NULL,'T6',0,'湖北省','武汉市','洪山区','active',NULL,85,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M007','T001','900000007','浅蓝','浅蓝','member',NULL,NULL,'豪杰',372,0,'active','2025-01-14',NULL,'T1',1,'北京市','北京市','朝阳区','active',NULL,98,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M008','T001','900000008','南國战神','南國战神','elder',NULL,NULL,'精英',409,0,'active','2025-01-15',NULL,'T2',0,'上海市','上海市','浦东新区','active',NULL,31,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M009','T001','900000009','成员9','成员9','member',NULL,NULL,'新锐',446,0,'active','2025-01-16',NULL,'T3',0,'广东省','深圳市','南山区','active',NULL,44,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M010','T001','900000010','成员10','成员10','member',NULL,NULL,'豪杰',483,0,'active','2025-01-17',NULL,'T4',0,'四川省','成都市','武侯区','active',NULL,57,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M011','T001','900000011','成员11','成员11','member',NULL,NULL,'精英',500,0,'active','2025-01-18',NULL,'T5',0,'浙江省','杭州市','西湖区','active',NULL,70,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M012','T001','900000012','成员12','成员12','member',NULL,NULL,'新锐',537,0,'active','2025-01-19',NULL,'T6',0,'江苏省','南京市','鼓楼区','active',NULL,83,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M013','T001','900000013','成员13','成员13','member',NULL,NULL,'豪杰',574,0,'active','2025-01-20',NULL,'T1',1,'湖北省','武汉市','洪山区','active',NULL,96,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M014','T001','900000014','成员14','成员14','member',NULL,NULL,'精英',611,0,'active','2025-01-21',NULL,'T2',0,'北京市','北京市','朝阳区','active',NULL,29,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M015','T001','900000015','成员15','成员15','member',NULL,NULL,'新锐',648,0,'active','2025-01-22',NULL,'T3',0,'上海市','上海市','浦东新区','active',NULL,42,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M016','T001','900000016','成员16','成员16','member',NULL,NULL,'豪杰',685,0,'active','2025-01-23',NULL,'T4',0,'广东省','深圳市','南山区','active',NULL,55,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M017','T001','900000017','成员17','成员17','member',NULL,NULL,'精英',722,0,'active','2025-01-24',NULL,'T5',0,'四川省','成都市','武侯区','active',NULL,68,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M018','T001','900000018','成员18','成员18','member',NULL,NULL,'新锐',759,0,'active','2025-01-25',NULL,'T6',0,'浙江省','杭州市','西湖区','active',NULL,81,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M019','T001','900000019','成员19','成员19','member',NULL,NULL,'豪杰',796,0,'active','2025-01-26',NULL,'T1',1,'江苏省','南京市','鼓楼区','active',NULL,94,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M020','T001','900000020','成员20','成员20','member',NULL,NULL,'精英',833,0,'active','2025-01-27',NULL,'T2',0,'湖北省','武汉市','洪山区','active',NULL,27,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M021','T001','900000021','成员21','成员21','member',NULL,NULL,'新锐',870,0,'active','2025-01-28',NULL,'T3',0,'北京市','北京市','朝阳区','active',NULL,40,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M022','T001','900000022','成员22','成员22','member',NULL,NULL,'豪杰',907,0,'active','2025-01-29',NULL,'T4',0,'上海市','上海市','浦东新区','active',NULL,53,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M023','T001','900000023','成员23','成员23','member',NULL,NULL,'精英',944,0,'active','2025-01-30',NULL,'T5',0,'广东省','深圳市','南山区','active',NULL,66,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M024','T001','900000024','成员24','成员24','member',NULL,NULL,'新锐',981,0,'active','2025-01-31',NULL,'T6',0,'四川省','成都市','武侯区','active',NULL,79,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M025','T001','900000025','成员25','成员25','member',NULL,NULL,'豪杰',1018,0,'active','2025-02-01',NULL,'T1',1,'浙江省','杭州市','西湖区','active',NULL,92,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M026','T001','900000026','成员26','成员26','member',NULL,NULL,'精英',155,0,'active','2025-02-02',NULL,'T2',0,'江苏省','南京市','鼓楼区','active',NULL,25,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M027','T001','900000027','成员27','成员27','member',NULL,NULL,'新锐',192,0,'active','2025-02-03',NULL,'T3',0,'湖北省','武汉市','洪山区','active',NULL,38,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M028','T001','900000028','成员28','成员28','member',NULL,NULL,'豪杰',229,0,'active','2025-02-04',NULL,'T4',0,'北京市','北京市','朝阳区','active',NULL,51,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M029','T001','900000029','成员29','成员29','member',NULL,NULL,'精英',266,0,'active','2025-02-05',NULL,'T5',0,'上海市','上海市','浦东新区','active',NULL,64,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M030','T001','900000030','成员30','成员30','member',NULL,NULL,'新锐',303,0,'active','2025-02-06',NULL,'T6',0,'广东省','深圳市','南山区','active',NULL,77,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M031','T001','900000031','成员31','成员31','member',NULL,NULL,'豪杰',325,0,'active','2025-02-07',NULL,'T1',1,'四川省','成都市','武侯区','active',NULL,90,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M032','T001','900000032','成员32','成员32','member',NULL,NULL,'精英',362,0,'active','2025-02-08',NULL,'T2',0,'浙江省','杭州市','西湖区','active',NULL,23,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M033','T001','900000033','成员33','成员33','member',NULL,NULL,'新锐',399,0,'active','2025-02-09',NULL,'T3',0,'江苏省','南京市','鼓楼区','active',NULL,36,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M034','T001','900000034','成员34','成员34','member',NULL,NULL,'豪杰',436,0,'active','2025-02-10',NULL,'T4',0,'湖北省','武汉市','洪山区','active',NULL,49,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M035','T001','900000035','成员35','成员35','member',NULL,NULL,'精英',473,0,'active','2025-02-11',NULL,'T5',0,'北京市','北京市','朝阳区','active',NULL,62,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M036','T001','900000036','成员36','成员36','member',NULL,NULL,'新锐',510,0,'active','2025-02-12',NULL,'T6',0,'上海市','上海市','浦东新区','active',NULL,75,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M037','T001','900000037','成员37','成员37','member',NULL,NULL,'豪杰',547,0,'active','2025-02-13',NULL,'T1',1,'广东省','深圳市','南山区','active',NULL,88,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M038','T001','900000038','成员38','成员38','member',NULL,NULL,'精英',584,0,'active','2025-02-14',NULL,'T2',0,'四川省','成都市','武侯区','active',NULL,21,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M039','T001','900000039','成员39','成员39','member',NULL,NULL,'新锐',621,0,'active','2025-02-15',NULL,'T3',0,'浙江省','杭州市','西湖区','active',NULL,34,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M040','T001','900000040','成员40','成员40','member',NULL,NULL,'豪杰',658,0,'active','2025-02-16',NULL,'T4',0,'江苏省','南京市','鼓楼区','active',NULL,47,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M041','T001','900000041','成员41','成员41','member',NULL,NULL,'精英',695,0,'active','2025-02-17',NULL,'T5',0,'湖北省','武汉市','洪山区','active',NULL,60,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M042','T001','900000042','成员42','成员42','member',NULL,NULL,'新锐',732,0,'active','2025-02-18',NULL,'T6',0,'北京市','北京市','朝阳区','active',NULL,73,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M043','T001','900000043','成员43','成员43','member',NULL,NULL,'豪杰',769,0,'active','2025-02-19',NULL,'T1',1,'上海市','上海市','浦东新区','active',NULL,86,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M044','T001','900000044','成员44','成员44','member',NULL,NULL,'精英',806,0,'active','2025-02-20',NULL,'T2',0,'广东省','深圳市','南山区','active',NULL,99,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M045','T001','900000045','成员45','成员45','member',NULL,NULL,'新锐',843,0,'active','2025-02-21',NULL,'T3',0,'四川省','成都市','武侯区','active',NULL,32,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M046','T001','900000046','成员46','成员46','member',NULL,NULL,'豪杰',880,0,'active','2025-02-22',NULL,'T4',0,'浙江省','杭州市','西湖区','active',NULL,45,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M047','T001','900000047','成员47','成员47','member',NULL,NULL,'精英',917,0,'active','2025-02-23',NULL,'T5',0,'江苏省','南京市','鼓楼区','active',NULL,58,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M048','T001','900000048','成员48','成员48','member',NULL,NULL,'新锐',954,0,'active','2025-02-24',NULL,'T6',0,'湖北省','武汉市','洪山区','active',NULL,71,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M049','T001','900000049','成员49','成员49','member',NULL,NULL,'豪杰',991,0,'active','2025-02-25',NULL,'T1',1,'北京市','北京市','朝阳区','active',NULL,84,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M050','T001','900000050','成员50','成员50','member',NULL,NULL,'精英',128,0,'active','2025-02-26',NULL,'T2',0,'上海市','上海市','浦东新区','active',NULL,97,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M051','T001','900000051','成员51','成员51','member',NULL,NULL,'新锐',165,0,'active','2025-02-27',NULL,'T3',0,'广东省','深圳市','南山区','active',NULL,30,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M052','T001','900000052','成员52','成员52','member',NULL,NULL,'豪杰',202,0,'active','2025-02-28',NULL,'T4',0,'四川省','成都市','武侯区','active',NULL,43,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M053','T001','900000053','成员53','成员53','member',NULL,NULL,'精英',239,0,'active','2025-03-01',NULL,'T5',0,'浙江省','杭州市','西湖区','active',NULL,56,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M054','T001','900000054','成员54','成员54','member',NULL,NULL,'新锐',276,0,'active','2025-03-02',NULL,'T6',0,'江苏省','南京市','鼓楼区','active',NULL,69,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M055','T001','900000055','成员55','成员55','member',NULL,NULL,'豪杰',313,0,'active','2025-03-03',NULL,'T1',1,'湖北省','武汉市','洪山区','active',NULL,82,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M056','T001','900000056','成员56','成员56','member',NULL,NULL,'精英',350,0,'active','2025-03-04',NULL,'T2',0,'北京市','北京市','朝阳区','active',NULL,95,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M057','T001','900000057','成员57','成员57','member',NULL,NULL,'新锐',387,0,'active','2025-03-05',NULL,'T3',0,'上海市','上海市','浦东新区','active',NULL,28,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M058','T001','900000058','成员58','成员58','member',NULL,NULL,'豪杰',424,0,'active','2025-03-06',NULL,'T4',0,'广东省','深圳市','南山区','active',NULL,41,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M059','T001','900000059','成员59','成员59','member',NULL,NULL,'精英',461,0,'active','2025-03-07',NULL,'T5',0,'四川省','成都市','武侯区','active',NULL,54,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M060','T001','900000060','成员60','成员60','member',NULL,NULL,'新锐',498,0,'active','2025-03-08',NULL,'T6',0,'浙江省','杭州市','西湖区','active',NULL,67,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M061','T001','900000061','成员61','成员61','member',NULL,NULL,'豪杰',530,0,'active','2025-03-09',NULL,'T1',1,'江苏省','南京市','鼓楼区','active',NULL,80,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M062','T001','900000062','成员62','成员62','member',NULL,NULL,'精英',567,0,'active','2025-03-10',NULL,'T2',0,'湖北省','武汉市','洪山区','active',NULL,93,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M063','T001','900000063','成员63','成员63','member',NULL,NULL,'新锐',604,0,'active','2025-03-11',NULL,'T3',0,'北京市','北京市','朝阳区','active',NULL,26,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M064','T001','900000064','成员64','成员64','member',NULL,NULL,'豪杰',641,0,'active','2025-03-12',NULL,'T4',0,'上海市','上海市','浦东新区','active',NULL,39,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M065','T001','900000065','成员65','成员65','member',NULL,NULL,'精英',678,0,'active','2025-03-13',NULL,'T5',0,'广东省','深圳市','南山区','active',NULL,52,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M066','T001','900000066','成员66','成员66','member',NULL,NULL,'新锐',715,0,'active','2025-03-14',NULL,'T6',0,'四川省','成都市','武侯区','active',NULL,65,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M067','T001','900000067','成员67','成员67','member',NULL,NULL,'豪杰',752,0,'active','2025-03-15',NULL,'T1',1,'浙江省','杭州市','西湖区','active',NULL,78,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M068','T001','900000068','成员68','成员68','member',NULL,NULL,'精英',789,0,'active','2025-03-16',NULL,'T2',0,'江苏省','南京市','鼓楼区','active',NULL,91,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M069','T001','900000069','成员69','成员69','member',NULL,NULL,'新锐',826,0,'active','2025-03-17',NULL,'T3',0,'湖北省','武汉市','洪山区','active',NULL,24,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M070','T001','900000070','成员70','成员70','member',NULL,NULL,'豪杰',863,0,'active','2025-03-18',NULL,'T4',0,'北京市','北京市','朝阳区','active',NULL,37,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M071','T001','900000071','成员71','成员71','member',NULL,NULL,'精英',900,0,'active','2025-03-19',NULL,'T5',0,'上海市','上海市','浦东新区','active',NULL,50,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M072','T001','900000072','成员72','成员72','member',NULL,NULL,'新锐',937,0,'active','2025-03-20',NULL,'T6',0,'广东省','深圳市','南山区','active',NULL,63,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M073','T001','900000073','成员73','成员73','member',NULL,NULL,'豪杰',974,0,'active','2025-03-21',NULL,'T1',1,'四川省','成都市','武侯区','active',NULL,76,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M074','T001','900000074','成员74','成员74','member',NULL,NULL,'精英',111,0,'active','2025-03-22',NULL,'T2',0,'浙江省','杭州市','西湖区','active',NULL,89,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M075','T001','900000075','成员75','成员75','member',NULL,NULL,'新锐',148,0,'active','2025-03-23',NULL,'T3',0,'江苏省','南京市','鼓楼区','active',NULL,22,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M076','T001','900000076','成员76','成员76','member',NULL,NULL,'豪杰',185,0,'active','2025-03-24',NULL,'T4',0,'湖北省','武汉市','洪山区','active',NULL,35,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M077','T001','900000077','成员77','成员77','member',NULL,NULL,'精英',222,0,'active','2025-03-25',NULL,'T5',0,'北京市','北京市','朝阳区','active',NULL,48,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M078','T001','900000078','成员78','成员78','member',NULL,NULL,'新锐',259,0,'active','2025-03-26',NULL,'T6',0,'上海市','上海市','浦东新区','active',NULL,61,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M079','T001','900000079','成员79','成员79','member',NULL,NULL,'豪杰',296,0,'active','2025-03-27',NULL,'T1',1,'广东省','深圳市','南山区','active',NULL,74,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M080','T001','900000080','成员80','成员80','member',NULL,NULL,'精英',333,0,'active','2025-03-28',NULL,'T2',0,'四川省','成都市','武侯区','active',NULL,87,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M081','T001','900000081','成员81','成员81','member',NULL,NULL,'新锐',370,0,'active','2025-03-29',NULL,'T3',0,'浙江省','杭州市','西湖区','active',NULL,20,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M082','T001','900000082','成员82','成员82','member',NULL,NULL,'豪杰',407,0,'active','2025-03-30',NULL,'T4',0,'江苏省','南京市','鼓楼区','active',NULL,33,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M083','T001','900000083','成员83','成员83','member',NULL,NULL,'精英',444,0,'active','2025-03-31',NULL,'T5',0,'湖北省','武汉市','洪山区','active',NULL,46,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M084','T001','900000084','成员84','成员84','member',NULL,NULL,'新锐',481,0,'active','2025-04-01',NULL,'T6',0,'北京市','北京市','朝阳区','active',NULL,59,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M085','T001','900000085','成员85','成员85','member',NULL,NULL,'豪杰',518,0,'active','2025-04-02',NULL,'T1',1,'上海市','上海市','浦东新区','active',NULL,72,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M086','T001','900000086','成员86','成员86','member',NULL,NULL,'精英',555,0,'active','2025-04-03',NULL,'T2',0,'广东省','深圳市','南山区','active',NULL,85,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M087','T001','900000087','成员87','成员87','member',NULL,NULL,'新锐',592,0,'active','2025-04-04',NULL,'T3',0,'四川省','成都市','武侯区','active',NULL,98,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M088','T001','900000088','成员88','成员88','member',NULL,NULL,'豪杰',629,0,'active','2025-04-05',NULL,'T4',0,'浙江省','杭州市','西湖区','active',NULL,31,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M089','T001','900000089','成员89','成员89','member',NULL,NULL,'精英',666,0,'active','2025-04-06',NULL,'T5',0,'江苏省','南京市','鼓楼区','active',NULL,44,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M090','T001','900000090','成员90','成员90','member',NULL,NULL,'新锐',703,0,'active','2025-04-07',NULL,'T6',0,'湖北省','武汉市','洪山区','active',NULL,57,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M091','T001','900000091','成员91','成员91','member',NULL,NULL,'豪杰',740,0,'active','2025-04-08',NULL,'T1',1,'北京市','北京市','朝阳区','active',NULL,70,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M092','T001','900000092','成员92','成员92','member',NULL,NULL,'精英',777,0,'active','2025-04-09',NULL,'T2',0,'上海市','上海市','浦东新区','active',NULL,83,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M093','T001','900000093','成员93','成员93','member',NULL,NULL,'新锐',804,0,'active','2025-04-10',NULL,'T3',0,'广东省','深圳市','南山区','active',NULL,96,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M094','T001','900000094','成员94','成员94','member',NULL,NULL,'豪杰',841,0,'active','2025-04-11',NULL,'T4',0,'四川省','成都市','武侯区','active',NULL,29,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M095','T001','900000095','成员95','成员95','member',NULL,NULL,'精英',878,0,'active','2025-04-12',NULL,'T5',0,'浙江省','杭州市','西湖区','active',NULL,42,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M096','T001','900000096','成员96','成员96','member',NULL,NULL,'新锐',915,0,'active','2025-04-13',NULL,'T6',0,'江苏省','南京市','鼓楼区','active',NULL,55,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M097','T001','900000097','成员97','成员97','member',NULL,NULL,'豪杰',952,0,'active','2025-04-14',NULL,'T1',1,'湖北省','武汉市','洪山区','active',NULL,68,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M098','T001','900000098','成员98','成员98','member',NULL,NULL,'精英',989,0,'active','2025-04-15',NULL,'T2',0,'北京市','北京市','朝阳区','active',NULL,81,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M099','T001','900000099','成员99','成员99','member',NULL,NULL,'新锐',126,0,'active','2025-04-16',NULL,'T3',0,'上海市','上海市','浦东新区','active',NULL,94,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M100','T001','900000100','成员100','成员100','member',NULL,NULL,'豪杰',163,0,'active','2025-04-17',NULL,'T4',0,'广东省','深圳市','南山区','active',NULL,27,'{\"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"excel\"}'),('M63594','T615432','900000001','新成员·星野','新成员·星野','member',NULL,NULL,'新锐',0,0,'active','2026-11-24',NULL,NULL,0,NULL,NULL,NULL,'active',NULL,0,'{\"join\": \"synthetic\", \"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"synthetic\"}'),('M63596','T615432','900000002','新成员·流光','新成员·流光','member',NULL,NULL,'新锐',0,0,'active','2026-11-24',NULL,NULL,0,NULL,NULL,NULL,'active',NULL,0,'{\"join\": \"synthetic\", \"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"synthetic\"}'),('M63599','T615432','900000003','新成员·星野','新成员·星野','member',NULL,NULL,'新锐',0,0,'active','2026-11-24',NULL,NULL,0,NULL,NULL,NULL,'active',NULL,0,'{\"join\": \"synthetic\", \"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"synthetic\"}'),('M63601','T615432','900000004','新成员·流光','新成员·流光','member',NULL,NULL,'新锐',0,0,'active','2026-11-24',NULL,NULL,0,NULL,NULL,NULL,'active',NULL,0,'{\"join\": \"synthetic\", \"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"synthetic\"}'),('M63604','T615432','900000005','新成员·星野','新成员·星野','member',NULL,NULL,'新锐',0,0,'active','2026-11-24',NULL,NULL,0,NULL,NULL,NULL,'active',NULL,0,'{\"join\": \"synthetic\", \"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"synthetic\"}'),('M63606','T615432','900000006','新成员·流光','新成员·流光','member',NULL,NULL,'新锐',0,0,'active','2026-11-24',NULL,NULL,0,NULL,NULL,NULL,'active',NULL,0,'{\"join\": \"synthetic\", \"name\": \"excel\", \"role\": \"synthetic\", \"account\": \"synthetic\"}');
/*!40000 ALTER TABLE `t_member` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_moment`
--

DROP TABLE IF EXISTS `t_moment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_moment` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `member_id` varchar(64) DEFAULT NULL,
  `content` text,
  `images_json` json DEFAULT NULL,
  `time` datetime DEFAULT NULL,
  `likes` int DEFAULT '0',
  `comments_json` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_mom_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='瀹舵棌鍔ㄦ?';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_moment`
--

LOCK TABLES `t_moment` WRITE;
/*!40000 ALTER TABLE `t_moment` DISABLE KEYS */;
INSERT INTO `t_moment` VALUES ('P0001','T001','200116265','本周深渊打得很开心，感谢大家！','[]','2026-11-21 20:30:00',12,'[{\"name\": \"烟火\", \"text\": \"继续保持！\"}]');
/*!40000 ALTER TABLE `t_moment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_point_ledger`
--

DROP TABLE IF EXISTS `t_point_ledger`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_point_ledger` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `member_id` varchar(64) DEFAULT NULL,
  `time` datetime DEFAULT NULL,
  `amount` int DEFAULT NULL,
  `type` varchar(16) DEFAULT NULL,
  `reason` varchar(255) DEFAULT NULL,
  `operator` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_ledger_tenant_time` (`tenant_id`,`time`),
  KEY `idx_ledger_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='绉?垎娴佹按';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_point_ledger`
--

LOCK TABLES `t_point_ledger` WRITE;
/*!40000 ALTER TABLE `t_point_ledger` DISABLE KEYS */;
INSERT INTO `t_point_ledger` VALUES ('L41610','T001','M002','2026-11-24 15:08:24',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41611','T001','M003','2026-11-24 15:08:24',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41612','T001','M004','2026-11-24 15:08:24',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41613','T001','M005','2026-11-24 15:08:24',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41614','T001','M006','2026-11-24 15:08:24',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41615','T001','M007','2026-11-24 15:08:25',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41616','T001','M008','2026-11-24 15:08:25',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41617','T001','M001','2026-11-24 15:08:25',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41618','T001','M009','2026-11-24 15:08:25',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41619','T001','M010','2026-11-24 15:08:25',50,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41620','T001','M011','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41621','T001','M012','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41622','T001','M013','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41623','T001','M014','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41624','T001','M015','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41625','T001','M016','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41626','T001','M017','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41627','T001','M018','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41628','T001','M019','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41629','T001','M020','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41630','T001','M021','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41631','T001','M022','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41632','T001','M023','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41633','T001','M024','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41634','T001','M025','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41635','T001','M026','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41636','T001','M027','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41637','T001','M028','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41638','T001','M029','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41639','T001','M030','2026-11-24 15:08:25',30,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41640','T001','M031','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41641','T001','M032','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41642','T001','M033','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41643','T001','M034','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41644','T001','M035','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41645','T001','M036','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41646','T001','M037','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41647','T001','M038','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41648','T001','M039','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41649','T001','M040','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41650','T001','M041','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41651','T001','M042','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41652','T001','M043','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41653','T001','M044','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41654','T001','M045','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41655','T001','M046','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41656','T001','M047','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41657','T001','M048','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41658','T001','M049','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41659','T001','M050','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41660','T001','M051','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41661','T001','M052','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41662','T001','M053','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41663','T001','M054','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41664','T001','M055','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41665','T001','M056','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41666','T001','M057','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41667','T001','M058','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41668','T001','M059','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41669','T001','M060','2026-11-24 15:08:25',15,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41670','T001','M061','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41671','T001','M062','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41672','T001','M063','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41673','T001','M064','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41674','T001','M065','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41675','T001','M066','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41676','T001','M067','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41677','T001','M068','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41678','T001','M069','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41679','T001','M070','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41680','T001','M071','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41681','T001','M072','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41682','T001','M073','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41683','T001','M074','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41684','T001','M075','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41685','T001','M076','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41686','T001','M077','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41687','T001','M078','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41688','T001','M079','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41689','T001','M080','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41690','T001','M081','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41691','T001','M082','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41692','T001','M083','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41693','T001','M084','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41694','T001','M085','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41695','T001','M086','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41696','T001','M087','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41697','T001','M088','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41698','T001','M089','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41699','T001','M090','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41700','T001','M091','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火'),('L41701','T001','M092','2026-11-24 15:08:25',10,'rule','深渊结算 2026-W46（排名积分）','烟火');
/*!40000 ALTER TABLE `t_point_ledger` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_point_rule`
--

DROP TABLE IF EXISTS `t_point_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_point_rule` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `name` varchar(128) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `type` varchar(16) DEFAULT NULL,
  `cond` varchar(255) DEFAULT NULL,
  `formula` varchar(255) DEFAULT NULL,
  `points` int DEFAULT NULL,
  `cap` int DEFAULT NULL,
  `priority` int DEFAULT NULL,
  `enabled` tinyint DEFAULT NULL,
  `threshold` int DEFAULT NULL,
  `tiers_json` json DEFAULT NULL,
  `over_json` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_rule_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='绉?垎瑙勫垯';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_point_rule`
--

LOCK TABLES `t_point_rule` WRITE;
/*!40000 ALTER TABLE `t_point_rule` DISABLE KEYS */;
INSERT INTO `t_point_rule` VALUES ('R1','T001','排名积分','按战报名次发放积分','rank',NULL,NULL,NULL,NULL,10,1,NULL,'[{\"to\": 10, \"from\": 1, \"points\": 50}, {\"to\": 30, \"from\": 11, \"points\": 30}, {\"to\": 60, \"from\": 31, \"points\": 15}, {\"to\": 92, \"from\": 61, \"points\": 5}]','{\"rank\": 60, \"points\": 10, \"minChallenges\": 10}');
/*!40000 ALTER TABLE `t_point_rule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_redemption`
--

DROP TABLE IF EXISTS `t_redemption`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_redemption` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `member_id` varchar(64) DEFAULT NULL,
  `item_id` varchar(32) DEFAULT NULL,
  `item_name` varchar(128) DEFAULT NULL,
  `cost` int DEFAULT NULL,
  `status` varchar(16) DEFAULT NULL,
  `applied` datetime DEFAULT NULL,
  `contact` varchar(128) DEFAULT NULL,
  `note` varchar(255) DEFAULT NULL,
  `reviewer` varchar(64) DEFAULT NULL,
  `timeline_json` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_red_tenant_status` (`tenant_id`,`status`),
  KEY `idx_red_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鍏戞崲鍗';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_redemption`
--

LOCK TABLES `t_redemption` WRITE;
/*!40000 ALTER TABLE `t_redemption` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_redemption` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_reward_item`
--

DROP TABLE IF EXISTS `t_reward_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_reward_item` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `name` varchar(128) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `cost` int DEFAULT NULL,
  `stock` int DEFAULT NULL,
  `limit_count` int DEFAULT NULL,
  `status` varchar(8) DEFAULT NULL,
  `glyph` varchar(16) DEFAULT NULL,
  `g1` varchar(64) DEFAULT NULL,
  `g2` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_item_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鍏戞崲鍟嗗搧';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_reward_item`
--

LOCK TABLES `t_reward_item` WRITE;
/*!40000 ALTER TABLE `t_reward_item` DISABLE KEYS */;
INSERT INTO `t_reward_item` VALUES ('I001','T001','星渊头像框','限定头像框',500,20,1,'on','新',NULL,NULL),('I002','T001','豪杰称号','稀有称号',1200,10,1,'on','新',NULL,NULL),('I003','T001','月卡·星辉','30 天月卡',800,50,2,'on','新',NULL,NULL),('I004','T001','资源礼包','游戏资源礼包',300,100,5,'on','新',NULL,NULL);
/*!40000 ALTER TABLE `t_reward_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_settled_week`
--

DROP TABLE IF EXISTS `t_settled_week`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_settled_week` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `week` varchar(32) NOT NULL,
  `settled_at` datetime DEFAULT NULL,
  `operator` varchar(64) DEFAULT NULL,
  `granted_count` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_settled` (`tenant_id`,`week`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鎴樻姤缁撶畻骞傜瓑';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_settled_week`
--

LOCK TABLES `t_settled_week` WRITE;
/*!40000 ALTER TABLE `t_settled_week` DISABLE KEYS */;
INSERT INTO `t_settled_week` VALUES ('SW41702','T001','2026-W46','2026-11-24 15:08:25','烟火',92);
/*!40000 ALTER TABLE `t_settled_week` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_tenant`
--

DROP TABLE IF EXISTS `t_tenant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_tenant` (
  `id` varchar(64) NOT NULL,
  `name` varchar(128) DEFAULT NULL,
  `short_name` varchar(64) DEFAULT NULL,
  `server` varchar(64) DEFAULT NULL,
  `level` int DEFAULT NULL,
  `leader` varchar(64) DEFAULT NULL,
  `cap` int DEFAULT NULL,
  `registration_region` varchar(64) DEFAULT NULL,
  `founded` date DEFAULT NULL,
  `motto` varchar(255) DEFAULT NULL,
  `created_at` datetime DEFAULT NULL,
  `plan` varchar(32) DEFAULT NULL,
  `seats` int DEFAULT NULL,
  `expire_at` date DEFAULT NULL,
  `status` varchar(16) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='瀹舵棌锛堢?鎴凤級鍩虹?淇℃伅';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_tenant`
--

LOCK TABLES `t_tenant` WRITE;
/*!40000 ALTER TABLE `t_tenant` DISABLE KEYS */;
INSERT INTO `t_tenant` VALUES ('T001','箱庭·潇湘雨轩','潇湘雨轩','星渊一区',6,'烟火',100,'上海市','2021-10-11','以家族为舟，共赴星渊','2025-01-08 10:00:00','旗舰版',100,'2027-01-08','active'),('T615432','测试','测试管理员',NULL,NULL,'测试管理员',100,NULL,NULL,NULL,'2026-11-24 17:28:02','旗舰版',100,'2027-05-24','active');
/*!40000 ALTER TABLE `t_tenant` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_tenant_config`
--

DROP TABLE IF EXISTS `t_tenant_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_tenant_config` (
  `id` varchar(64) NOT NULL,
  `tenant_id` varchar(64) NOT NULL,
  `titles_json` json DEFAULT NULL,
  `teams_json` json DEFAULT NULL,
  `point_roles_json` json DEFAULT NULL,
  `distributed_accounts_json` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_cfg_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='瀹舵棌绾ч厤缃?紙绉板彿/闃熶紞/鏉冮檺锛';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_tenant_config`
--

LOCK TABLES `t_tenant_config` WRITE;
/*!40000 ALTER TABLE `t_tenant_config` DISABLE KEYS */;
INSERT INTO `t_tenant_config` VALUES ('T001','T001','[{\"id\": \"TT1\", \"name\": \"豪杰\", \"color\": \"var(--brand-purple)\", \"description\": \"家族核心贡献者\"}, {\"id\": \"TT2\", \"name\": \"精英\", \"color\": \"var(--color-info)\", \"description\": \"活跃贡献成员\"}, {\"id\": \"TT3\", \"name\": \"新锐\", \"color\": \"var(--brand-coral)\", \"description\": \"新晋成员\"}]','[{\"id\": \"T1\", \"name\": \"一队·星渊\", \"note\": \"队伍1\"}, {\"id\": \"T2\", \"name\": \"二队·逐月\", \"note\": \"队伍2\"}, {\"id\": \"T3\", \"name\": \"三队·破晓\", \"note\": \"队伍3\"}, {\"id\": \"T4\", \"name\": \"四队·流光\", \"note\": \"队伍4\"}, {\"id\": \"T5\", \"name\": \"五队·长风\", \"note\": \"队伍5\"}, {\"id\": \"T6\", \"name\": \"六队·归途\", \"note\": \"队伍6\"}]','[\"leader\", \"vice\", \"elder\"]','[\"dev@xingyuan\", \"429108139\"]');
/*!40000 ALTER TABLE `t_tenant_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'ninja3_family'
--

--
-- Current Database: `dream_gatherer_service_platform`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `dream_gatherer_service_platform` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `dream_gatherer_service_platform`;

--
-- Table structure for table `login_audit`
--

DROP TABLE IF EXISTS `login_audit`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `login_audit` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `account` varchar(64) NOT NULL,
  `login_time` datetime NOT NULL,
  `ip` varchar(64) NOT NULL,
  `device` varchar(150) NOT NULL DEFAULT '',
  `result` varchar(16) NOT NULL COMMENT 'success/fail',
  `risk` varchar(16) NOT NULL DEFAULT 'low',
  `entry` varchar(32) NOT NULL DEFAULT '控制台' COMMENT '控制台/开放接口',
  PRIMARY KEY (`id`),
  KEY `idx_la_account_time` (`account`,`login_time`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录审计：谁进来了';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `login_audit`
--

LOCK TABLES `login_audit` WRITE;
/*!40000 ALTER TABLE `login_audit` DISABLE KEYS */;
INSERT INTO `login_audit` VALUES (1,'dev@xingyuan','2026-11-20 09:12:00','192.168.1.20','Chrome/Windows','success','low','控制台'),(2,'sales@xingyuan','2026-11-20 09:05:00','192.168.1.31','Edge/Windows','fail','medium','控制台'),(3,'dev@xingyuan','2026-11-20 16:24:59','0:0:0:0:0:0:0:1','curl/8.22.0','success','low','控制台'),(4,'dev@xingyuan','2026-11-20 16:25:20','0:0:0:0:0:0:0:1','curl/8.22.0','success','low','控制台'),(5,'dev@xingyuan','2026-11-20 16:27:18','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36','success','low','控制台'),(6,'dev@xingyuan','2026-11-20 16:28:02','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36','success','low','控制台'),(12,'dev@xingyuan','2026-11-20 16:33:37','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36','success','low','控制台'),(17,'admin@jumengzhe','2026-11-20 16:51:28','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36','success','low','控制台'),(20,'admin@jumengzhe','2026-11-24 17:12:43','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36','success','low','控制台'),(21,'admin@jumengzhe','2026-11-24 17:13:14','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36','success','low','控制台');
/*!40000 ALTER TABLE `login_audit` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `operation_log`
--

DROP TABLE IF EXISTS `operation_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operation_log` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `event_time` datetime NOT NULL,
  `actor` varchar(64) NOT NULL,
  `actor_role` varchar(16) NOT NULL,
  `action` varchar(64) NOT NULL,
  `target` varchar(100) NOT NULL,
  `detail` varchar(500) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  KEY `idx_ol_time` (`event_time`),
  KEY `idx_ol_actor` (`actor`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台操作日志：谁改了什么';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `operation_log`
--

LOCK TABLES `operation_log` WRITE;
/*!40000 ALTER TABLE `operation_log` DISABLE KEYS */;
INSERT INTO `operation_log` VALUES (1,'2026-11-19 14:05:00','ops@xingyuan','senior','审批租户成交价','流光· Until Dawn','三年长约按 5,600 元/年成交，标准价不变'),(2,'2026-11-18 16:40:00','sales@xingyuan','basic','新增租户','流光· Until Dawn','开通并下发管理员账号'),(3,'2026-11-20 16:27:51','dev@xingyuan','super','修改本人密码','dev@xingyuan','初始管理员'),(4,'2026-11-20 16:30:20','dev@xingyuan','super','新增租户','测试家庭','下发管理员账号 admin2@xingyuan'),(5,'2026-11-20 16:33:24','dev@xingyuan','super','重置平台账号密码','dev@xingyuan','初始管理员'),(6,'2026-11-20 16:52:22','admin@jumengzhe','super','重置平台账号密码','admin@jumengzhe','聚梦者001'),(7,'2026-11-20 16:52:48','admin@jumengzhe','super','修改本人密码','admin@jumengzhe','聚梦者001'),(8,'2026-11-20 17:13:37','admin@jumengzhe','super','新增租户','测试新增租户','下发管理员账号 admin2@xingyuan'),(9,'2026-11-20 17:28:17','admin@jumengzhe','super','重置密码','admin2@xingyuan','租户：测试新增租户'),(10,'2026-11-24 17:13:36','admin@jumengzhe','super','新增租户','测试租户','下发管理员账号 admin1@jumengzhe'),(11,'2026-11-24 17:14:57','admin@jumengzhe','super','重置密码','admin1@jumengzhe','租户：测试租户'),(12,'2026-11-24 17:30:23','admin@jumengzhe','super','重置密码','admin1@jumengzhe','租户：测试租户');
/*!40000 ALTER TABLE `operation_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `platform_plan`
--

DROP TABLE IF EXISTS `platform_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `platform_plan` (
  `id` tinyint unsigned NOT NULL,
  `name` varchar(50) NOT NULL,
  `standard_price` int unsigned NOT NULL COMMENT '全平台唯一标准价，元/年，无修改接口',
  `updated_by` varchar(64) NOT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  CONSTRAINT `chk_plan_price` CHECK ((`standard_price` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='唯一套餐（固定一行 id=1）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `platform_plan`
--

LOCK TABLES `platform_plan` WRITE;
/*!40000 ALTER TABLE `platform_plan` DISABLE KEYS */;
INSERT INTO `platform_plan` VALUES (1,'聚梦者标准版',6800,'dev@xingyuan','2026-01-08 10:00:00');
/*!40000 ALTER TABLE `platform_plan` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `platform_user`
--

DROP TABLE IF EXISTS `platform_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `platform_user` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `account` varchar(64) NOT NULL COMMENT '登录账号',
  `name` varchar(50) NOT NULL,
  `password_hash` varchar(120) NOT NULL COMMENT 'DelegatingPasswordEncoder 值：{noop}xxx 演示 / {bcrypt}xxx 生产',
  `role` varchar(16) NOT NULL COMMENT 'super/senior/basic',
  `status` varchar(16) NOT NULL DEFAULT 'active',
  `created_by` varchar(64) NOT NULL DEFAULT '系统',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `last_login` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pu_account` (`account`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台维护人员账号';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `platform_user`
--

LOCK TABLES `platform_user` WRITE;
/*!40000 ALTER TABLE `platform_user` DISABLE KEYS */;
INSERT INTO `platform_user` VALUES (4,'admin@jumengzhe','聚梦者001','{bcrypt}$2a$10$S7DdPcsoXBbty41x6XdfhOduuG.hUWjoSZ0tpsh2w/yocHw8j8wl2','super','active','系统','2025-01-08 10:00:00','2026-11-20 16:50:39','2026-11-24 17:13:14');
/*!40000 ALTER TABLE `platform_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `price_request`
--

DROP TABLE IF EXISTS `price_request`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `price_request` (
  `id` varchar(32) NOT NULL COMMENT 'PR0001',
  `tenant_id` varchar(32) NOT NULL,
  `tenant_name` varchar(100) NOT NULL COMMENT '改名不影响历史快照',
  `applicant` varchar(64) NOT NULL,
  `applicant_name` varchar(50) NOT NULL,
  `months` smallint unsigned NOT NULL,
  `current_price` int unsigned NOT NULL,
  `requested_price` int unsigned NOT NULL,
  `reason` varchar(300) NOT NULL DEFAULT '',
  `status` varchar(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/approved/rejected',
  `submitted_at` datetime NOT NULL,
  `reviewer` varchar(64) DEFAULT NULL,
  `reviewed_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_pr_status` (`status`),
  KEY `idx_pr_tenant` (`tenant_id`),
  CONSTRAINT `fk_pr_tenant` FOREIGN KEY (`tenant_id`) REFERENCES `tenant` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租户成交价申请';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `price_request`
--

LOCK TABLES `price_request` WRITE;
/*!40000 ALTER TABLE `price_request` DISABLE KEYS */;
/*!40000 ALTER TABLE `price_request` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `renewal_record`
--

DROP TABLE IF EXISTS `renewal_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `renewal_record` (
  `id` varchar(32) NOT NULL,
  `tenant_id` varchar(32) NOT NULL,
  `tenant_name` varchar(100) NOT NULL,
  `months` smallint unsigned NOT NULL,
  `amount` int unsigned NOT NULL COMMENT '成交年费×月数/12',
  `payment_date` date NOT NULL,
  `expire_at` date NOT NULL,
  `method` varchar(32) NOT NULL DEFAULT '对公转账',
  `operator` varchar(64) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_rr_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='续费记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `renewal_record`
--

LOCK TABLES `renewal_record` WRITE;
/*!40000 ALTER TABLE `renewal_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `renewal_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tenant`
--

DROP TABLE IF EXISTS `tenant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tenant` (
  `id` varchar(32) NOT NULL COMMENT '业务号 T001',
  `name` varchar(100) NOT NULL,
  `short_name` varchar(50) NOT NULL,
  `avatar` varchar(32) NOT NULL DEFAULT 'league' COMMENT '头像预设ID，对应前端 /avatars/*.jpg',
  `level` smallint NOT NULL DEFAULT '1',
  `leader` varchar(50) NOT NULL DEFAULT '—',
  `cap` int NOT NULL DEFAULT '0',
  `founded` date DEFAULT NULL,
  `created_at` datetime NOT NULL,
  `expire_at` date NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'active' COMMENT 'active/expiring/expired/locked',
  `deal_price` int unsigned NOT NULL COMMENT '该租户成交年费，一单一价',
  `term_months` smallint unsigned NOT NULL COMMENT '订购月数 6/12/24/36',
  `price_note` varchar(200) NOT NULL DEFAULT '',
  `price_updated_at` datetime DEFAULT NULL,
  `price_updated_by` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_t_status` (`status`),
  KEY `idx_t_expire` (`expire_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租户（分发主体）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tenant`
--

LOCK TABLES `tenant` WRITE;
/*!40000 ALTER TABLE `tenant` DISABLE KEYS */;
INSERT INTO `tenant` VALUES ('T001','箱庭·潇湘雨轩','潇湘雨轩','league',6,'烟火',100,'2021-10-11','2025-01-08 10:00:00','2027-01-08','active',6800,12,'标准价','2025-01-08 10:00:00','dev@xingyuan'),('T002','聚梦者·长夜未央','长夜未央','runner-up',6,'南國战神',100,'2021-10-11','2025-01-08 10:00:00','2026-12-10','expiring',6800,12,'标准价','2025-01-08 10:00:00','dev@xingyuan'),('T003','流光· Until Dawn','Until Dawn','champion',6,'浅蓝',100,'2021-10-11','2025-01-08 10:00:00','2029-12-31','active',5600,36,'三年长约优惠（销售谈判）','2026-06-11 11:20:00','ops@xingyuan'),('T016944','测试新增租户','测试','top8',1,'—',100,'2026-11-20','2026-11-20 17:13:37','2027-05-20','active',68,6,'销售约定成交价','2026-11-20 17:13:37','admin@jumengzhe'),('T615432','测试租户','测试','wheel-runner-up',1,'—',100,'2026-11-24','2026-11-24 17:13:35','2027-05-24','active',58,6,'销售约定成交价','2026-11-24 17:13:35','admin@jumengzhe');
/*!40000 ALTER TABLE `tenant` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tenant_admin`
--

DROP TABLE IF EXISTS `tenant_admin`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tenant_admin` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `tenant_id` varchar(32) NOT NULL,
  `account` varchar(64) NOT NULL,
  `name` varchar(50) NOT NULL,
  `password_hash` varchar(120) NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'active',
  `issuer` varchar(64) NOT NULL DEFAULT '星渊服务平台',
  `created_at` datetime NOT NULL,
  `last_login` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ta_account` (`account`),
  UNIQUE KEY `uk_ta_tenant` (`tenant_id`),
  CONSTRAINT `fk_ta_tenant` FOREIGN KEY (`tenant_id`) REFERENCES `tenant` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租户管理员账号（1:1）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tenant_admin`
--

LOCK TABLES `tenant_admin` WRITE;
/*!40000 ALTER TABLE `tenant_admin` DISABLE KEYS */;
INSERT INTO `tenant_admin` VALUES (1,'T001','admin1@xingyuan','潇湘雨轩管理员','{noop}Xy@2026#t001','active','聚梦者服务平台','2025-01-08 10:00:00',NULL),(2,'T002','admin_longnight','长夜管理员','{noop}Xy@2026#t002','active','聚梦者服务平台','2025-01-08 10:00:00',NULL),(3,'T003','admin_untildawn','流光管理员','{noop}Xy@2026#t003','active','聚梦者服务平台','2025-01-08 10:00:00',NULL),(5,'T016944','admin2@xingyuan','测试管理员','{bcrypt}$2a$10$QPvpgZ2/jGmHQkpzJq9TRuc.F0kd9ukD9XQiweewOqMwPeADo4x1i','active','星渊服务平台','2026-11-20 17:13:37',NULL),(6,'T615432','admin1@jumengzhe','测试管理员','{bcrypt}$2a$10$wLfsD/vatlDiN.xrJgGe8.PTHL.0LcwYaQ/Tx2IAYI4SYQTQL4MCm','active','聚梦者服务平台','2026-11-24 17:13:36',NULL);
/*!40000 ALTER TABLE `tenant_admin` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'dream_gatherer_service_platform'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-24 17:44:07
