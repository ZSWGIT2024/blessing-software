-- ============================================
-- 用户统计相关数据库表
-- StatisticsPanel 和 Dashboard 数据源依赖
-- ============================================

-- 1. 用户事件统计表（记录用户行为事件：注册、登录、VIP购买等）
CREATE TABLE IF NOT EXISTS `user_event_statistics` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` INT NOT NULL COMMENT '用户ID',
    `event_type` VARCHAR(50) NOT NULL COMMENT '事件类型（register/login/vip_purchase/vip_renew/ban/unban）',
    `event_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '事件发生时间',
    `event_data` JSON DEFAULT NULL COMMENT '事件附加数据（JSON格式）',
    `ip_address` VARCHAR(50) DEFAULT NULL COMMENT '客户端IP',
    `location` VARCHAR(100) DEFAULT '未知' COMMENT 'IP归属地',
    `device_info` VARCHAR(500) DEFAULT NULL COMMENT '设备信息（User-Agent）',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_event_type` (`event_type`),
    INDEX `idx_event_time` (`event_time`),
    INDEX `idx_user_event_time` (`user_id`, `event_time`),
    INDEX `idx_type_time` (`event_type`, `event_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户事件统计表';

-- 2. 每日用户统计快照表（定时任务每天凌晨2点生成前一天的快照）
CREATE TABLE IF NOT EXISTS `daily_user_statistics` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `stat_date` DATE NOT NULL COMMENT '统计日期',
    `total_users` INT NOT NULL DEFAULT 0 COMMENT '截止当日总用户数',
    `new_users` INT NOT NULL DEFAULT 0 COMMENT '当日新增用户数',
    `active_users` INT NOT NULL DEFAULT 0 COMMENT '当日活跃用户数',
    `vip_users` INT NOT NULL DEFAULT 0 COMMENT '截止当日VIP用户数',
    `banned_users` INT NOT NULL DEFAULT 0 COMMENT '截止当日封禁用户数',
    `total_logins` INT NOT NULL DEFAULT 0 COMMENT '当日总登录次数',
    `unique_logins` INT NOT NULL DEFAULT 0 COMMENT '当日独立登录用户数',
    `vip_purchases` INT NOT NULL DEFAULT 0 COMMENT '当日VIP购买次数',
    `vip_renews` INT NOT NULL DEFAULT 0 COMMENT '当日VIP续费次数',
    `vip_expires` INT NOT NULL DEFAULT 0 COMMENT '当日VIP过期数',
    `avg_level` DOUBLE NOT NULL DEFAULT 0 COMMENT '当日平均等级',
    `avg_coins` DOUBLE NOT NULL DEFAULT 0 COMMENT '当日平均电力',
    `user_retention_rate` DOUBLE NOT NULL DEFAULT 0 COMMENT '7日留存率（%）',
    `vip_conversion_rate` DOUBLE NOT NULL DEFAULT 0 COMMENT 'VIP转化率（%）',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_stat_date` (`stat_date`),
    INDEX `idx_stat_date` (`stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日用户统计快照表';
