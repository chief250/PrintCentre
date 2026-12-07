-- Campus Print Centre Management System
-- MySQL / MariaDB schema. Create accounts with private passwords after import.
-- Note: Select your target database (e.g. via phpMyAdmin or `USE print_centre;`) before importing.
-- Hard deletes and cascading deletes are prohibited: foreign key uses ON DELETE RESTRICT.

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
SET time_zone = "+00:00";

/*!40101 SET NAMES utf8mb4 */;

DROP TABLE IF EXISTS `PrintRequests`;
DROP TABLE IF EXISTS `Users`;

-- --------------------------------------------------------
-- Table structure for `Users`
-- --------------------------------------------------------
CREATE TABLE `Users` (
    `user_id` INT NOT NULL AUTO_INCREMENT,
    `full_name` VARCHAR(100) NOT NULL,
    `username` VARCHAR(50) NOT NULL,
    `password_hash` VARCHAR(255) NOT NULL,
    `role` ENUM('staff_requester', 'print_operator') NOT NULL,
    PRIMARY KEY (`user_id`),
    UNIQUE KEY `uk_users_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------
-- Table structure for `PrintRequests`
-- --------------------------------------------------------
CREATE TABLE `PrintRequests` (
    `request_id` INT NOT NULL AUTO_INCREMENT,
    `requester_id` INT NOT NULL,
    `document_title` VARCHAR(255) NOT NULL,
    `page_count` INT NOT NULL,
    `copies` INT NOT NULL,
    `print_mode` ENUM('black_and_white', 'colour') NOT NULL,
    `file_path` VARCHAR(255) NOT NULL,
    `status` ENUM('pending', 'in_progress', 'ready') NOT NULL DEFAULT 'pending',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `deleted_at` DATETIME NULL DEFAULT NULL,
    PRIMARY KEY (`request_id`),
    KEY `idx_print_requests_requester_id` (`requester_id`),
    KEY `idx_print_requests_status` (`status`),
    KEY `idx_print_requests_deleted_at` (`deleted_at`),
    CONSTRAINT `fk_print_requests_requester`
        FOREIGN KEY (`requester_id`)
        REFERENCES `Users` (`user_id`)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
