-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS `aiagent`
DEFAULT CHARACTER SET utf8mb4 
DEFAULT COLLATE utf8mb4_unicode_ci;

USE `aiagent`;

-- 修复字符集问题（支持 emoji 等特殊字符）
ALTER TABLE `qa_history` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `qa_history` MODIFY `question` TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `qa_history` MODIFY `answer` TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
ALTER TABLE `qa_history` MODIFY `error_message` TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 用户表
CREATE TABLE IF NOT EXISTS `users` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `username` VARCHAR(50) NOT NULL UNIQUE,
  `password` VARCHAR(100) NOT NULL,
  `email` VARCHAR(50),
  `phone` VARCHAR(20),
  `role` VARCHAR(20) DEFAULT 'USER',
  `status` VARCHAR(10) DEFAULT 'ACTIVE',
  `created_at` DATETIME NOT NULL,
  `updated_at` DATETIME,
  `last_login_at` DATETIME,
  `last_login_ip` VARCHAR(50),
  INDEX idx_username (`username`),
  INDEX idx_email (`email`),
  INDEX idx_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 审计日志表
CREATE TABLE IF NOT EXISTS `audit_log` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `user_id` VARCHAR(50) NOT NULL,
  `action` VARCHAR(100) NOT NULL,
  `method` VARCHAR(20) NOT NULL,
  `url` VARCHAR(500) NOT NULL,
  `ip_address` VARCHAR(50),
  `user_agent` VARCHAR(500),
  `request_body` TEXT,
  `response_body` TEXT,
  `processing_time_ms` BIGINT,
  `status_code` INT,
  `status` VARCHAR(10),
  `error_message` TEXT,
  `created_at` DATETIME NOT NULL,
  INDEX idx_user_id (`user_id`),
  INDEX idx_action (`action`),
  INDEX idx_created_at (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 问答历史表会在应用启动时自动创建（JPA ddl-auto=update）
-- 如需手动创建，取消以下注释：
/*
CREATE TABLE IF NOT EXISTS `qa_history` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `session_id` VARCHAR(255) NOT NULL,
  `question` TEXT NOT NULL,
  `answer` TEXT,
  `ai_model` VARCHAR(50),
  `processing_time_ms` BIGINT,
  `is_success` BIT DEFAULT 1,
  `error_message` TEXT,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ip_address` VARCHAR(50),
  INDEX idx_session_id (`session_id`),
  INDEX idx_created_at (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
*/
