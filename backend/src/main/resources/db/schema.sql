-- Word翻译系统数据库初始化脚本
-- 设置字符集，防止中文乱码
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- 注意：Docker环境下，数据库由MYSQL_DATABASE环境变量自动创建
-- 本地开发时可手动执行以下两行：
-- CREATE DATABASE IF NOT EXISTS word_translation DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- USE word_translation;

-- 用户表
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码（加密存储）',
    `nickname` VARCHAR(100) DEFAULT NULL COMMENT '昵称',
    `api_key` VARCHAR(255) DEFAULT NULL COMMENT 'Deepseek API密钥（加密存储）',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记：0-未删除，1-已删除',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 术语库表
DROP TABLE IF EXISTS `glossary`;
CREATE TABLE `glossary` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '术语ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `chinese_term` VARCHAR(500) NOT NULL COMMENT '中文术语',
    `english_term` VARCHAR(500) NOT NULL COMMENT '英文术语',
    `category` VARCHAR(100) DEFAULT NULL COMMENT '分类',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_chinese_term` (`chinese_term`(255)),
    KEY `idx_user_chinese` (`user_id`, `chinese_term`(255))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='术语库表';

-- 翻译任务表
DROP TABLE IF EXISTS `translation_task`;
CREATE TABLE `translation_task` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '任务ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `task_no` VARCHAR(50) NOT NULL COMMENT '任务编号',
    `original_filename` VARCHAR(255) NOT NULL COMMENT '原始文件名',
    `original_file_path` VARCHAR(500) NOT NULL COMMENT '原始文件存储路径',
    `translated_file_path` VARCHAR(500) DEFAULT NULL COMMENT '翻译后文件路径',
    `glossary_file_path` VARCHAR(500) DEFAULT NULL COMMENT '生成的术语文件路径',
    `status` TINYINT DEFAULT 0 COMMENT '状态：0-待处理，1-处理中，2-已完成，3-失败',
    `total_paragraphs` INT DEFAULT 0 COMMENT '总段落数',
    `translated_paragraphs` INT DEFAULT 0 COMMENT '已翻译段落数',
    `api_translated_count` INT DEFAULT 0 COMMENT 'API翻译数量',
    `glossary_matched_count` INT DEFAULT 0 COMMENT '术语库匹配数量',
    `error_message` VARCHAR(1000) DEFAULT NULL COMMENT '错误信息',
    `estimated_completion` DATETIME DEFAULT NULL COMMENT '预计完成时间',
    `started_at` DATETIME DEFAULT NULL COMMENT '开始时间',
    `completed_at` DATETIME DEFAULT NULL COMMENT '完成时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_task_no` (`task_no`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='翻译任务表';

-- 翻译历史记录表
DROP TABLE IF EXISTS `translation_history`;
CREATE TABLE `translation_history` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `original_text` TEXT NOT NULL COMMENT '原文',
    `translated_text` TEXT NOT NULL COMMENT '译文',
    `translation_source` TINYINT DEFAULT 0 COMMENT '翻译来源：0-术语库匹配，1-API翻译',
    `paragraph_index` INT DEFAULT 0 COMMENT '段落索引',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='翻译历史记录表';

-- 生成的术语表
DROP TABLE IF EXISTS `generated_glossary`;
CREATE TABLE `generated_glossary` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `chinese_term` VARCHAR(500) NOT NULL COMMENT '中文术语',
    `english_term` VARCHAR(500) NOT NULL COMMENT '英文术语',
    `source_type` TINYINT DEFAULT 0 COMMENT '来源类型：0-术语库匹配，1-API翻译',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_id` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生成的术语表';

-- 操作日志表
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    `user_id` BIGINT DEFAULT NULL COMMENT '用户ID',
    `username` VARCHAR(50) DEFAULT NULL COMMENT '用户名',
    `module` VARCHAR(50) DEFAULT NULL COMMENT '操作模块',
    `operation` VARCHAR(50) DEFAULT NULL COMMENT '操作类型',
    `method` VARCHAR(200) DEFAULT NULL COMMENT '请求方法',
    `request_url` VARCHAR(500) DEFAULT NULL COMMENT '请求URL',
    `request_params` TEXT DEFAULT NULL COMMENT '请求参数',
    `response_result` TEXT DEFAULT NULL COMMENT '响应结果',
    `ip_address` VARCHAR(50) DEFAULT NULL COMMENT 'IP地址',
    `execution_time` BIGINT DEFAULT NULL COMMENT '执行时长(ms)',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-失败，1-成功',
    `error_msg` TEXT DEFAULT NULL COMMENT '错误信息',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

-- 初始化测试用户（密码：123456）
INSERT INTO `sys_user` (`username`, `password`, `nickname`, `status`) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iKUBpvChR6cH/W7.qwJxRgqSqfGG', '管理员', 1),
('test', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iKUBpvChR6cH/W7.qwJxRgqSqfGG', '测试用户', 1);
